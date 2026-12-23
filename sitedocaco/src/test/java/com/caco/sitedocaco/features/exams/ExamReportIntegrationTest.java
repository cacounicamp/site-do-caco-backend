package com.caco.sitedocaco.features.exams;

import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.repository.BlockedFileRepository;
import com.caco.sitedocaco.features.exams.repository.ExamReportRepository;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.repository.ExamTypeRepository;
import com.caco.sitedocaco.features.exams.repository.SubjectRepository;
import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.kind.DocumentKind;
import com.jayway.jsonpath.JsonPath;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.exams.reports.max-per-day=3")
@ActiveProfiles("local")
@AutoConfigureMockMvc
class ExamReportIntegrationTest {

    private static final RequestPostProcessor STUDENT = user("estudante@dac.unicamp.br").roles("STUDENT");
    private static final RequestPostProcessor OTHER = user("editor@dac.unicamp.br").roles("STUDENT");
    private static final RequestPostProcessor ADMIN = user("admin@dac.unicamp.br").roles("ADMIN");

    private static final String LONG_TEXT = "A pessoa indicada como professorie não é quem aplicou esta prova.";

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("reports.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;
    @Autowired ExamRepository exams;
    @Autowired SubjectRepository subjects;
    @Autowired ExamTypeRepository types;
    @Autowired ExamReportRepository reports;
    @Autowired BlockedFileRepository blockedFiles;
    @Autowired FileStorage fileStorage;

    private final List<Exam> created = new ArrayList<>();

    @AfterEach
    void clean() {
        reports.deleteAll();
        blockedFiles.deleteAll();
        exams.deleteAll(created.stream().filter(exam -> exams.existsById(exam.getId())).toList());
        created.clear();
    }

    @Test
    void recusaDenunciasInvalidas() throws Exception {
        Exam exam = newExam(null);
        String id = exam.getId().toString();

        report(STUDENT, "{\"examId\":\"" + id + "\",\"kind\":\"REMOVAL\",\"reason\":\"COPYRIGHT\",\"explanation\":\"curto\"}")
                .andExpect(status().isBadRequest());
        report(STUDENT, removal(id, null)).andExpect(status().isBadRequest());                      // sem motivo
        report(STUDENT, "{\"examId\":\"" + id + "\",\"kind\":\"REMOVAL\",\"reason\":\"OTHER\",\"newTypeName\":\"X\",\"explanation\":\""
                + LONG_TEXT + "\"}").andExpect(status().isBadRequest());                             // remoção com sugestão
        report(STUDENT, correction(id, "")).andExpect(status().isBadRequest());                       // correção sem sugestão
        report(STUDENT, correction(id, "\"reason\":\"OTHER\",\"newTypeName\":\"Quiz\""))
                .andExpect(status().isBadRequest());                                                  // correção com motivo
        report(STUDENT, correction(id, "\"year\":1800")).andExpect(status().isBadRequest());
        report(STUDENT, correction(id, "\"year\":2020,\"noYear\":true")).andExpect(status().isBadRequest());
        report(STUDENT, correction(id, "\"newProfessorName\":\"Fulano\",\"noProfessor\":true")).andExpect(status().isBadRequest());
        report(STUDENT, correction(id, "\"subjectCode\":\"NAOEXISTE\"")).andExpect(status().isNotFound());
        report(STUDENT, removal(UUID.randomUUID().toString(), "COPYRIGHT")).andExpect(status().isNotFound());
        assertThat(reports.count()).isZero();

        int unauthenticated = mvc.perform(post("/private/user/exam-reports").contentType(MediaType.APPLICATION_JSON)
                .content(removal(id, "COPYRIGHT"))).andReturn().getResponse().getStatus();
        assertThat(unauthenticated).isIn(302, 401, 403);
        mvc.perform(get("/admin/exam-reports").with(STUDENT)).andExpect(status().isForbidden());
    }

    @Test
    void correcaoVaiParaOAdminEEhAplicada() throws Exception {
        Exam exam = newExam(null);
        String id = exam.getId().toString();

        String mine = report(STUDENT, correction(id, "\"newProfessorName\":\"Prof. Maria  da Silva\",\"noYear\":true"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.reporter").doesNotExist())
                .andExpect(jsonPath("$.proposed.professor.name").value("Prof. Maria da Silva"))
                .andReturn().getResponse().getContentAsString();
        String reportId = JsonPath.read(mine, "$.id");
        report(STUDENT, correction(id, "\"noYear\":true")).andExpect(status().isBadRequest()); // já tem uma aberta
        report(OTHER, removal(id, "WRONG_FILE")).andExpect(status().isCreated());

        String queue = mvc.perform(get("/admin/exam-reports").with(ADMIN)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<Integer>read(queue, "$.content.length()")).isEqualTo(1); // agrupadas por prova
        assertThat(JsonPath.<String>read(queue, "$.content[0].exam.id")).isEqualTo(id);
        assertThat(JsonPath.<List<String>>read(queue, "$.content[0].reports[*].reporter.email"))
                .containsExactlyInAnyOrder("estudante@dac.unicamp.br", "editor@dac.unicamp.br");
        assertThat(JsonPath.<List<Boolean>>read(queue, "$.content[0].reports[?(@.kind == 'CORRECTION')].proposed.professor.suggested")
                .getFirst()).isTrue();

        String professorsBefore = professorTotal();
        mvc.perform(post("/admin/exam-reports/exams/" + id + "/apply-correction").with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classification\":{\"subjectCode\":\"" + exam.getSubject().getSubjectCode()
                                + "\",\"typeId\":\"" + exam.getType().getId() + "\",\"newProfessorName\":\"Maria da Silva\"},"
                                + "\"response\":\"Corrigido, agradecemos o aviso!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.professor.name").value("Maria da Silva"))
                .andExpect(jsonPath("$.year").doesNotExist());
        assertThat(professorTotal()).isNotEqualTo(professorsBefore);

        // A correção foi dada por resolvida, a remoção de outra pessoa continua aberta.
        mvc.perform(get("/private/user/exam-reports/mine").with(STUDENT))
                .andExpect(jsonPath("$[0].id").value(reportId))
                .andExpect(jsonPath("$[0].status").value("RESOLVED"))
                .andExpect(jsonPath("$[0].response").value("Corrigido, agradecemos o aviso!"));
        mvc.perform(get("/private/user/exam-reports/mine").with(OTHER)).andExpect(jsonPath("$[0].status").value("OPEN"));
        mvc.perform(get("/admin/exam-reports").with(ADMIN)).andExpect(jsonPath("$.content[0].reports.length()").value(1));
    }

    @Test
    void remocaoApagaProvaEArquivoEBloqueiaOReenvio() throws Exception {
        byte[] pdf = pdf();
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(pdf));
        Exam exam = newExam(hash);
        String id = exam.getId().toString();
        Path file = dir.resolve("uploads").resolve(exam.getFileUrl().substring(exam.getFileUrl().indexOf("exam-pdf/")));
        assertThat(file).exists();

        report(STUDENT, removal(id, "PERSONAL_DATA")).andExpect(status().isCreated());
        report(OTHER, correction(id, "\"noYear\":true")).andExpect(status().isCreated());

        mvc.perform(post("/admin/exam-reports/exams/" + id + "/remove").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blockFile\":true,\"response\":\"Removida: tinha nome e RA.\"}"))
                .andExpect(status().isNoContent());

        assertThat(file).doesNotExist();
        mvc.perform(get("/admin/exams/" + id).with(ADMIN)).andExpect(status().isNotFound());
        mvc.perform(get("/private/user/exam-reports/mine").with(STUDENT))
                .andExpect(jsonPath("$[0].status").value("RESOLVED"))
                .andExpect(jsonPath("$[0].response").value("Removida: tinha nome e RA."))
                .andExpect(jsonPath("$[0].examTitle").isNotEmpty());
        mvc.perform(get("/private/user/exam-reports/mine").with(OTHER)).andExpect(jsonPath("$[0].status").value("RESOLVED"));
        mvc.perform(get("/admin/exam-reports").with(ADMIN)).andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(post("/admin/exam-reports/exams/" + id + "/remove").with(ADMIN)).andExpect(status().isNotFound());

        // O mesmo arquivo não volta.
        mvc.perform(multipart("/private/user/exam-submissions")
                        .file(new MockMultipartFile("files", "p.pdf", "application/pdf", pdf))
                        .param("subjectCode", "MC102").param("newTypeName", "Quiz").with(STUDENT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("não pode ser enviado de novo")));
    }

    @Test
    void recusaExigeRespostaERetiradaSoDeQuemFez() throws Exception {
        Exam exam = newExam(null);
        String reportId = JsonPath.read(report(STUDENT, removal(exam.getId().toString(), "OTHER"))
                .andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(delete("/private/user/exam-reports/" + reportId).with(OTHER)).andExpect(status().isNotFound());
        mvc.perform(post("/admin/exam-reports/" + reportId + "/dismiss").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"response\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/admin/exam-reports/" + reportId + "/dismiss").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"response\":\"A prova está certa.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISMISSED"));
        mvc.perform(post("/admin/exam-reports/" + reportId + "/dismiss").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"response\":\"De novo\"}")).andExpect(status().isBadRequest());
        mvc.perform(delete("/private/user/exam-reports/" + reportId).with(STUDENT)).andExpect(status().isBadRequest()); // já analisada

        String second = JsonPath.read(report(STUDENT, removal(exam.getId().toString(), "OTHER"))
                .andReturn().getResponse().getContentAsString(), "$.id"); // pode denunciar de novo depois de analisada
        mvc.perform(delete("/private/user/exam-reports/" + second).with(STUDENT)).andExpect(status().isNoContent());
        assertThat(reports.findById(UUID.fromString(second))).isEmpty();
    }

    @Test
    void limiteDiarioDeDenuncias() throws Exception {
        for (int i = 0; i < 3; i++) {
            report(STUDENT, removal(newExam(null).getId().toString(), "OTHER")).andExpect(status().isCreated());
        }
        report(STUDENT, removal(newExam(null).getId().toString(), "OTHER")).andExpect(status().isBadRequest());
        report(OTHER, removal(created.getLast().getId().toString(), "OTHER")).andExpect(status().isCreated());
    }

    @Test
    void apagarDisciplinaApagaOsArquivosEFechaAsDenuncias() throws Exception {
        mvc.perform(post("/admin/exams/subjects").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"subjectCode\":\"ZZ100\",\"name\":\"Descartável\"}")).andExpect(status().isCreated());
        String url = fileStorage.store(new UploadRequest(DocumentKind.EXAM_PDF, pdf(), "p.pdf", "application/pdf")).url();
        Exam exam = new Exam();
        exam.setSubject(subjects.findBySubjectCode("ZZ100").orElseThrow());
        exam.setType(types.findAll().getFirst());
        exam.setFileUrl(url);
        exams.save(exam);
        report(STUDENT, removal(exam.getId().toString(), "OTHER")).andExpect(status().isCreated());

        mvc.perform(delete("/admin/exams/subjects/ZZ100").with(ADMIN)).andExpect(status().isNoContent());

        assertThat(dir.resolve("uploads").resolve(url.substring(url.indexOf("exam-pdf/")))).doesNotExist();
        mvc.perform(get("/private/user/exam-reports/mine").with(STUDENT)).andExpect(jsonPath("$[0].status").value("RESOLVED"));
    }

    private ResultActions report(RequestPostProcessor as, String body) throws Exception {
        return mvc.perform(post("/private/user/exam-reports").with(as).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String removal(String examId, String reason) {
        return "{\"examId\":\"" + examId + "\",\"kind\":\"REMOVAL\","
                + (reason == null ? "" : "\"reason\":\"" + reason + "\",") + "\"explanation\":\"" + LONG_TEXT + "\"}";
    }

    private static String correction(String examId, String fields) {
        return "{\"examId\":\"" + examId + "\",\"kind\":\"CORRECTION\"," + (fields.isEmpty() ? "" : fields + ",")
                + "\"explanation\":\"" + LONG_TEXT + "\"}";
    }

    /** Uma prova com arquivo de verdade no armazenamento, de MC102, tipo P1, ano 2020, sem professorie. */
    private Exam newExam(String hash) throws Exception {
        String url = fileStorage.store(new UploadRequest(DocumentKind.EXAM_PDF, pdf(), "prova.pdf", "application/pdf")).url();
        Exam exam = new Exam();
        exam.setSubject(subjects.findBySubjectCode("MC102").orElseThrow());
        exam.setType(types.findAll().getFirst());
        exam.setYear(2020);
        exam.setFileUrl(url);
        exam.setFileHash(hash);
        created.add(exams.save(exam));
        return exam;
    }

    private String professorTotal() throws Exception {
        return mvc.perform(get("/public/exams/professors")).andReturn().getResponse().getContentAsString();
    }

    private static byte[] pdf() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.setDocumentId(7L); // sempre os mesmos bytes
            document.save(out);
        }
        return out.toByteArray();
    }
}
