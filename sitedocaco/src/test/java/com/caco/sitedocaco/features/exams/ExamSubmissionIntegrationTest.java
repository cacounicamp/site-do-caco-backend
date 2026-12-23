package com.caco.sitedocaco.features.exams;

import com.caco.sitedocaco.features.exams.repository.ExamSubmissionQuotaRepository;
import com.caco.sitedocaco.features.exams.repository.ExamSubmissionRepository;
import com.jayway.jsonpath.JsonPath;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.exams.submissions.max-per-day=3")
@ActiveProfiles("local")
@AutoConfigureMockMvc
class ExamSubmissionIntegrationTest {

    private static final RequestPostProcessor STUDENT = user("estudante@dac.unicamp.br").roles("STUDENT");
    private static final RequestPostProcessor ADMIN = user("admin@dac.unicamp.br").roles("ADMIN");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("submissions.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;
    @Autowired ExamSubmissionRepository submissions;
    @Autowired ExamSubmissionQuotaRepository quotas;

    @AfterEach
    void clean() {
        submissions.findAll().forEach(s -> mvcDelete(s.getId().toString())); // apaga os arquivos também
        quotas.deleteAll();
    }

    @Test
    void sugestaoSoViraProvaDepoisDeAprovada() throws Exception {
        long professorsBefore = professorCount();
        submit(pdfWithAuthor(), Map.of("subjectCode", "mc102", "newProfessorName", "Prof. Fulana de  Tal",
                "newTypeName", "Projeto")).andExpect(status().isCreated()).andExpect(content().string(""));

        assertThat(professorCount()).isEqualTo(professorsBefore); // nada criado antes da aprovação

        String queue = queue();
        String id = JsonPath.read(queue, "$.content[0].id");
        assertThat(JsonPath.<String>read(queue, "$.content[0].professor.name")).isEqualTo("Prof. Fulana de Tal");
        assertThat(queue).doesNotContain("estudante");

        byte[] stored = download(JsonPath.read(queue, "$.content[0].fileUrl"));
        assertThat(new String(stored, StandardCharsets.ISO_8859_1)).doesNotContain("Joao RA123456");

        String exam = approve(id, "{\"subjectCode\":\"MC102\",\"newProfessorName\":\"Fulana de Tal\",\"newTypeName\":\"Projeto\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.professor.name").value("Fulana de Tal"))
                .andExpect(jsonPath("$.type.name").value("Projeto"))
                .andExpect(jsonPath("$.fileHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(Object.class.cast(JsonPath.read(exam, "$.year"))).isNull();
        String fileUrl = JsonPath.read(exam, "$.fileUrl");
        assertThat(dir.resolve("uploads").resolve(fileUrl.substring(fileUrl.indexOf("exam-pdf/")))).exists();
        assertThat(privateFiles()).isZero();
        approve(id, "{}").andExpect(status().isNotFound());

        // O mesmo arquivo de novo é apontado como duplicata, e "Fulana Tal" como parecido.
        submit(pdfWithAuthor(), Map.of("subjectCode", "MC102", "newProfessorName", "F. Tal",
                "newTypeName", "projeto")).andExpect(status().isCreated());
        String second = queue();
        assertThat(JsonPath.<List<String>>read(second, "$.content[0].duplicates.identicalExamIds")).hasSize(1);
        assertThat(JsonPath.<List<String>>read(second, "$.content[0].professor.similar[*].name")).contains("Fulana de Tal");

        // Recriar o que já existe é recusado, e a recusa da aprovação não perde o envio nem cria nada.
        String secondId = JsonPath.read(second, "$.content[0].id");
        approve(secondId, "{\"newSubject\":{\"subjectCode\":\"ZZ999\",\"name\":\"Nova\"},\"newTypeName\":\"PROJETO\"}")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/public/exams/subjects/search").param("q", "ZZ999")).andExpect(jsonPath("$.length()").value(0));
        assertThat(submissions.count()).isEqualTo(1);
        assertThat(privateFiles()).isEqualTo(1);

        mvc.perform(delete("/admin/exam-submissions/" + secondId).with(ADMIN)).andExpect(status().isNoContent());
        assertThat(privateFiles()).isZero();
    }

    @Test
    void fotosViramUmPdfEArquivoPodeSerTrocado() throws Exception {
        var request = multipart("/private/user/exam-submissions");
        request.file(new MockMultipartFile("files", "a.jpg", "image/jpeg", jpeg(600, 800)));
        request.file(new MockMultipartFile("files", "b.jpg", "image/jpeg", jpeg(800, 600)));
        request.param("newSubjectCode", "xx001").param("newSubjectName", "Disciplina Nova").param("newTypeName", "Quiz");
        mvc.perform(request.with(STUDENT)).andExpect(status().isCreated());

        String queue = queue();
        String id = JsonPath.read(queue, "$.content[0].id");
        try (PDDocument document = Loader.loadPDF(download(JsonPath.read(queue, "$.content[0].fileUrl")))) {
            assertThat(document.getNumberOfPages()).isEqualTo(2);
        }

        var replace = (MockMultipartHttpServletRequestBuilder) multipart(HttpMethod.PUT, "/admin/exam-submissions/" + id + "/file")
                .with(ADMIN);
        replace.file(new MockMultipartFile("files", "tarjada.jpg", "image/jpeg", jpeg(500, 500)));
        String replaced = mvc.perform(replace).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        try (PDDocument document = Loader.loadPDF(download(JsonPath.read(replaced, "$.fileUrl")))) {
            assertThat(document.getNumberOfPages()).isEqualTo(1);
        }
        assertThat(privateFiles()).isEqualTo(1);
        mvc.perform(delete("/admin/exam-submissions/" + id).with(ADMIN)).andExpect(status().isNoContent());
    }

    @Test
    void exifDeFotoEmbutidaNoPdfSai() throws Exception {
        byte[] jpeg = jpeg(100, 100);
        byte[] secret = "Exif\0\0GPS-SECRETO".getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream tagged = new ByteArrayOutputStream();
        tagged.write(jpeg, 0, 2);
        tagged.write(new byte[]{(byte) 0xFF, (byte) 0xE1, 0, (byte) (secret.length + 2)});
        tagged.write(secret);
        tagged.write(jpeg, 2, jpeg.length - 2);

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            // Com EXIF, o PDFBox deixa ImageIO.useCache = false, o que afeta os outros testes: restaura.
            boolean useCache = ImageIO.getUseCache();
            PDImageXObject image = JPEGFactory.createFromByteArray(document, tagged.toByteArray());
            ImageIO.setUseCache(useCache);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.drawImage(image, 0, 0);
            }
            document.save(pdf);
        }
        assertThat(pdf.toString(StandardCharsets.ISO_8859_1)).contains("GPS-SECRETO");

        submit(pdf.toByteArray(), Map.of("subjectCode", "MC102", "newTypeName", "Quiz")).andExpect(status().isCreated());

        byte[] stored = download(JsonPath.read(queue(), "$.content[0].fileUrl"));
        assertThat(new String(stored, StandardCharsets.ISO_8859_1)).doesNotContain("GPS-SECRETO");
    }

    @Test
    void recusaEntradasInvalidasSemGastarOLimiteDoDia() throws Exception {
        Map<String, String> ok = Map.of("subjectCode", "MC102", "newTypeName", "Quiz");
        submit("isto nao e um pdf".getBytes(), ok).andExpect(status().isBadRequest());
        submit("%PDF-1.4 lixo".getBytes(), ok).andExpect(status().isBadRequest());
        submit(pdfWithAuthor(), Map.of("newTypeName", "Quiz")).andExpect(status().isBadRequest());
        submit(pdfWithAuthor(), Map.of("subjectCode", "MC102")).andExpect(status().isBadRequest());
        submit(pdfWithAuthor(), Map.of("subjectCode", "MC102", "newTypeName", "Quiz", "year", "1800"))
                .andExpect(status().isBadRequest());
        assertThat(submissions.count()).isZero();
        assertThat(privateFiles()).isZero();

        for (int i = 0; i < 3; i++) {
            submit(pdfWithAuthor(), ok).andExpect(status().isCreated());
        }
        submit(pdfWithAuthor(), ok).andExpect(status().isBadRequest());
        assertThat(submissions.count()).isEqualTo(3);
    }

    @Test
    void soEstudanteComLoginEnviaESoAdminModera() throws Exception {
        var anonymous = multipart("/private/user/exam-submissions");
        anonymous.file(new MockMultipartFile("files", "p.pdf", "application/pdf", pdfWithAuthor()));
        int status = mvc.perform(anonymous).andReturn().getResponse().getStatus();
        assertThat(status).isIn(302, 401, 403);
        mvc.perform(get("/admin/exam-submissions").with(STUDENT)).andExpect(status().isForbidden());
        mvc.perform(get("/public/exam-submission-files/token-falso/prova.pdf")).andExpect(status().isNotFound());
    }

    private void mvcDelete(String id) {
        try {
            mvc.perform(delete("/admin/exam-submissions/" + id).with(ADMIN)).andExpect(status().isNoContent());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private ResultActions submit(byte[] file, Map<String, String> fields) throws Exception {
        var request = multipart("/private/user/exam-submissions");
        request.file(new MockMultipartFile("files", "prova_joao.pdf", "application/pdf", file));
        fields.forEach(request::param);
        return mvc.perform(request.with(STUDENT));
    }

    private ResultActions approve(String id, String body) throws Exception {
        return mvc.perform(post("/admin/exam-submissions/" + id + "/approve").with(ADMIN)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String queue() throws Exception {
        return mvc.perform(get("/admin/exam-submissions").with(ADMIN)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private byte[] download(String url) throws Exception {
        String path = URI.create(url).getPath();
        return mvc.perform(get(path.substring(path.indexOf("/public/")))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
    }

    private long professorCount() throws Exception {
        String page = mvc.perform(get("/public/exams/professors")).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(page, "$.totalElements")).longValue();
    }

    private long privateFiles() throws IOException {
        Path folder = dir.resolve("uploads-private").resolve("exam-submissions");
        if (!Files.exists(folder)) return 0;
        try (Stream<Path> files = Files.list(folder)) {
            return files.count();
        }
    }

    private static byte[] pdfWithAuthor() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            PDDocumentInformation info = new PDDocumentInformation();
            info.setAuthor("Joao RA123456");
            document.setDocumentInformation(info);
            document.getDocument().getTrailer().removeItem(org.apache.pdfbox.cos.COSName.ID);
            document.setDocumentId(1L); // bytes iguais a cada chamada, para o teste de duplicata
            document.save(out);
        }
        return out.toByteArray();
    }

    private static byte[] jpeg(int width, int height) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", out);
        return out.toByteArray();
    }
}
