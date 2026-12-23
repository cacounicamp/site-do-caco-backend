package com.caco.sitedocaco.features.events;

import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.gallery.VideoProcessingJob;
import com.caco.sitedocaco.features.events.gallery.VideoTranscoder;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.repository.GalleryReportRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Envio de fotos, links e vídeos por estudantes, da submissão à remoção, sobre o armazenamento local. */
@SpringBootTest(properties = {
        "app.gallery.max-open-submissions-per-event=3",
        "app.gallery.video.initial-delay-ms=3600000" // o teste chama o processamento na mão
})
@ActiveProfiles("local")
@AutoConfigureMockMvc
class GalleryIntegrationTest {

    // Contas do seed, com perfil preenchido. A segunda conta de estudante reaproveita a conta do editor.
    private static final RequestPostProcessor STUDENT = user("estudante@dac.unicamp.br").roles("STUDENT");
    private static final RequestPostProcessor OTHER = user("editor@dac.unicamp.br").roles("STUDENT");
    private static final RequestPostProcessor ADMIN = user("admin@dac.unicamp.br").roles("ADMIN");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("gallery.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;
    @Autowired EventRepository events;
    @Autowired EventGalleryItemRepository items;
    @Autowired GalleryReportRepository reports;
    @Autowired VideoProcessingJob videoJob;
    @Autowired VideoTranscoder transcoder;
    @Autowired JdbcTemplate jdbc;

    private Event event;

    @BeforeEach
    void createEvent() {
        event = newEvent("galeria-teste", LocalDateTime.now().minusDays(1));
    }

    @AfterEach
    void cleanUp() throws Exception {
        if (events.existsById(event.getId())) {
            mvc.perform(delete("/admin/events/" + event.getId()).with(ADMIN)).andExpect(status().isNoContent());
        }
    }

    @Test
    void fotoSoApareceDepoisDeAprovada() throws Exception {
        String id = id(submitPhoto(STUDENT, event, false).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING")));

        publicGallery().andExpect(jsonPath("$.gallery.length()").value(0));
        mvc.perform(get("/admin/gallery/pending").with(ADMIN))
                .andExpect(jsonPath("$.content[?(@.submission.id == '" + id + "')].uploaderEmail").value("estudante@dac.unicamp.br"));

        review("APPROVE", id).andExpect(jsonPath("$[0].success").value(true));

        String body = publicGallery()
                .andExpect(jsonPath("$.gallery.length()").value(1))
                .andExpect(jsonPath("$.gallery[0].type").value("IMAGE"))
                .andExpect(jsonPath("$.gallery[0].authorName").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        assertThat(publicFile(JsonPath.read(body, "$.gallery[0].mediaUrl"))).exists();
        assertThat(publicFile(JsonPath.read(body, "$.gallery[0].thumbnailUrl"))).exists();
        assertThat(privateFiles()).isEmpty();
    }

    @Test
    void localizacaoNaoSobreviveMesmoEmFotoPequena() throws Exception {
        byte[] original = jpegWithExif();
        assertThat(new String(original, StandardCharsets.ISO_8859_1)).contains("Exif");

        String id = id(submitPhoto(STUDENT, event, false, original));
        review("APPROVE", id);

        String body = publicGallery().andReturn().getResponse().getContentAsString();
        byte[] published = Files.readAllBytes(publicFile(JsonPath.read(body, "$.gallery[0].mediaUrl")));
        assertThat(new String(published, StandardCharsets.ISO_8859_1)).doesNotContain("Exif");
        assertThat(ImageIO.read(new ByteArrayInputStream(published))).isNotNull();
    }

    @Test
    void arquivoPendenteFicaForaDaPastaPublicaESoAbreComUrlAssinada() throws Exception {
        List<Path> publishedBefore = filesIn(dir.resolve("uploads")); // fotos do seed
        String body = submitPhoto(STUDENT, event, false).andReturn().getResponse().getContentAsString();
        String previewUrl = JsonPath.read(body, "$.mediaUrl");

        assertThat(filesIn(dir.resolve("uploads"))).containsExactlyInAnyOrderElementsOf(publishedBefore);
        assertThat(privateFiles()).hasSize(2); // foto e miniatura

        mvc.perform(get(path(previewUrl))).andExpect(status().isOk());
        String forged = path(previewUrl).replaceFirst("\\.[^./]+/", ".assinaturafalsa/");
        mvc.perform(get(forged)).andExpect(status().isNotFound());
    }

    @Test
    void anonimoEscondeONomeDoPublicoMasNaoDoAdmin() throws Exception {
        String id = id(submitPhoto(STUDENT, event, true));
        mvc.perform(get("/admin/gallery/pending").with(ADMIN))
                .andExpect(jsonPath("$.content[?(@.submission.id == '" + id + "')].uploaderName").isNotEmpty());

        review("APPROVE", id);
        publicGallery().andExpect(jsonPath("$.gallery[0].authorName").doesNotExist());
    }

    @Test
    void recusarApagaOArquivoEAvisaQuemEnviou() throws Exception {
        String id = id(submitPhoto(STUDENT, event, false));

        review("REJECT", id).andExpect(jsonPath("$[0].success").value(true));

        assertThat(privateFiles()).isEmpty();
        publicGallery().andExpect(jsonPath("$.gallery.length()").value(0));
        mine(STUDENT).andExpect(jsonPath("$[0].status").value("REJECTED"));
        review("APPROVE", id).andExpect(jsonPath("$[0].success").value(false));
    }

    @Test
    void semConsentimentoNaoEnvia() throws Exception {
        mvc.perform(multipart("/private/user/events/" + event.getId() + "/gallery")
                        .file(new MockMultipartFile("image", "f.jpg", "image/jpeg", jpegWithExif()))
                        .param("consent", "false").with(STUDENT))
                .andExpect(status().isBadRequest());
        assertThat(privateFiles()).isEmpty();
    }

    @Test
    void anonimoEhOpcional() throws Exception {
        mvc.perform(multipart("/private/user/events/" + event.getId() + "/gallery")
                        .file(new MockMultipartFile("image", "f.jpg", "image/jpeg", jpegWithExif()))
                        .param("consent", "true").with(STUDENT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.anonymous").value(false));
    }

    @Test
    void naoAceitaArquivoQueNaoEhFoto() throws Exception {
        submitPhoto(STUDENT, event, false, "não sou uma foto".getBytes()).andExpect(status().isBadRequest());
    }

    @Test
    void galeriaSoAbreQuandoOEventoComeca() throws Exception {
        Event future = newEvent("galeria-futura", LocalDateTime.now().plusDays(3));
        try {
            submitPhoto(STUDENT, future, false).andExpect(status().isBadRequest());
        } finally {
            events.delete(future);
        }
    }

    @Test
    void limiteDeEnviosPendentesPorPessoa() throws Exception {
        for (int i = 0; i < 3; i++) link(STUDENT, "https://youtu.be/dQw4w9WgXcQ").andExpect(status().isCreated());
        link(STUDENT, "https://youtu.be/dQw4w9WgXcQ").andExpect(status().isBadRequest());
        link(OTHER, "https://youtu.be/dQw4w9WgXcQ").andExpect(status().isCreated());
    }

    @Test
    void linkPrecisaSerDeYoutubeOuVimeo() throws Exception {
        link(STUDENT, "https://site-qualquer.example/watch?v=abcdefgh").andExpect(status().isBadRequest());
        link(STUDENT, "javascript:alert(1)").andExpect(status().isBadRequest());
        String id = id(link(STUDENT, "https://www.youtube.com/watch?v=dQw4w9WgXcQ").andExpect(status().isCreated()));

        review("APPROVE", id);
        publicGallery().andExpect(jsonPath("$.gallery[0].mediaUrl").value("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
                .andExpect(jsonPath("$.gallery[0].type").value("VIDEO"));
    }

    @Test
    void soQuemEnviouPodeRetirar() throws Exception {
        String id = id(submitPhoto(STUDENT, event, false));
        review("APPROVE", id);
        String body = publicGallery().andReturn().getResponse().getContentAsString();
        Path published = publicFile(JsonPath.read(body, "$.gallery[0].mediaUrl"));

        mvc.perform(delete("/private/user/gallery/" + id).with(OTHER)).andExpect(status().isNotFound());
        assertThat(published).exists();

        mvc.perform(delete("/private/user/gallery/" + id).with(STUDENT)).andExpect(status().isNoContent());
        assertThat(published).doesNotExist();
        publicGallery().andExpect(jsonPath("$.gallery.length()").value(0));
    }

    @Test
    void adminApagarItemApagaArquivosEDenuncias() throws Exception {
        String id = id(submitPhoto(STUDENT, event, false));
        review("APPROVE", id);
        String body = publicGallery().andReturn().getResponse().getContentAsString();
        Path published = publicFile(JsonPath.read(body, "$.gallery[0].mediaUrl"));
        Path thumbnail = publicFile(JsonPath.read(body, "$.gallery[0].thumbnailUrl"));
        report(OTHER, id).andExpect(status().isNoContent());

        mvc.perform(delete("/admin/events/" + event.getId() + "/gallery/" + id).with(ADMIN)).andExpect(status().isNoContent());

        assertThat(published).doesNotExist();
        assertThat(thumbnail).doesNotExist();
        assertThat(reports.count()).isZero();
    }

    @Test
    void apagarEventoApagaOsArquivosDaGaleria() throws Exception {
        String approved = id(submitPhoto(STUDENT, event, false));
        review("APPROVE", approved);
        String body = publicGallery().andReturn().getResponse().getContentAsString();
        Path published = publicFile(JsonPath.read(body, "$.gallery[0].mediaUrl"));
        submitPhoto(STUDENT, event, false);
        assertThat(privateFiles()).hasSize(2);

        mvc.perform(delete("/admin/events/" + event.getId()).with(ADMIN)).andExpect(status().isNoContent());

        assertThat(published).doesNotExist();
        assertThat(privateFiles()).isEmpty();
        assertThat(items.findByEventId(event.getId())).isEmpty();
    }

    @Test
    void denunciaChegaUmaVezAoAdmin() throws Exception {
        String id = id(submitPhoto(STUDENT, event, false));
        report(OTHER, id).andExpect(status().isNotFound()); // ainda não é público

        review("APPROVE", id);
        report(OTHER, id).andExpect(status().isNoContent());
        report(OTHER, id).andExpect(status().isNoContent());

        String body = mvc.perform(get("/admin/gallery/reports").with(ADMIN))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].item.id").value(id))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(delete("/admin/gallery/reports/" + JsonPath.read(body, "$.content[0].id")).with(ADMIN))
                .andExpect(status().isNoContent());
        assertThat(reports.count()).isZero();
    }

    @Test
    void estudanteNaoModera() throws Exception {
        mvc.perform(get("/admin/gallery/pending").with(STUDENT)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/gallery/reports").with(STUDENT)).andExpect(status().isForbidden());
    }

    @Test
    void videoEhConvertidoSemLocalizacaoEPublicado() throws Exception {
        assumeTrue(transcoder.isAvailable(), "precisa do ffmpeg instalado");
        Path source = dir.resolve("celular.mov");
        run("ffmpeg", "-y", "-v", "error", "-f", "lavfi", "-i", "testsrc=duration=1:size=320x240:rate=10",
                "-c:v", "mpeg4", "-metadata", "location=+22.8137-047.0639/", source.toString());
        assertThat(run("ffprobe", "-v", "error", "-show_entries", "format_tags", source.toString())).contains("+22.8137");

        String id = uploadVideo(Files.readAllBytes(source), "video/quicktime");
        mine(STUDENT).andExpect(jsonPath("$[0].status").value("PROCESSING"));

        videoJob.processPending();

        mine(STUDENT).andExpect(jsonPath("$[0].status").value("PENDING"));
        assertThat(privateFiles()).extracting(p -> p.getFileName().toString())
                .containsExactlyInAnyOrder("media.mp4", "thumbnail.jpg");
        review("APPROVE", id).andExpect(jsonPath("$[0].success").value(true));

        String body = publicGallery().andReturn().getResponse().getContentAsString();
        Path published = publicFile(JsonPath.read(body, "$.gallery[0].mediaUrl"));
        assertThat(published.toString()).endsWith(".mp4");
        assertThat(run("ffprobe", "-v", "error", "-show_entries", "stream=codec_name", "-of", "csv=p=0", published.toString())).contains("h264");
        assertThat(run("ffprobe", "-v", "error", "-show_entries", "format_tags", published.toString())).doesNotContain("22.8137");
    }

    @Test
    void videoQueJaEhH264NaoEhReconvertido() throws Exception {
        assumeTrue(transcoder.isAvailable(), "precisa do ffmpeg instalado");
        Path source = h264("640x480");

        Path result = transcoder.transcode(source, Files.createDirectory(dir.resolve("copia"))).video();

        assertThat(videoStreamHash(result)).as("os mesmos bytes de vídeo, sem recodificar").isEqualTo(videoStreamHash(source));
        assertThat(run("ffprobe", "-v", "error", "-show_entries", "format_tags", result.toString())).doesNotContain("22.8137");
    }

    @Test
    void videoH264GrandeDemaisEhReduzido() throws Exception {
        assumeTrue(transcoder.isAvailable(), "precisa do ffmpeg instalado");
        Path source = h264("2560x1440");

        Path result = transcoder.transcode(source, Files.createDirectory(dir.resolve("reducao"))).video();

        assertThat(run("ffprobe", "-v", "error", "-select_streams", "v:0", "-show_entries", "stream=width,height", "-of", "csv=p=0", result.toString()).trim())
                .isEqualTo("1280,720");
    }

    @Test
    void videoDeSeteMinutosEhAceitoEMaisLongoEhRecusado() throws Exception {
        assumeTrue(transcoder.isAvailable(), "precisa do ffmpeg instalado");

        Path result = transcoder.transcode(longVideo(420), Files.createDirectory(dir.resolve("sete-minutos"))).video();
        String duration = run("ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", result.toString());
        assertThat(Double.parseDouble(duration.trim())).as("não é cortado").isBetween(419.0, 421.0);

        Path tooLong = longVideo(430);
        Path workDir = Files.createDirectory(dir.resolve("longo-demais"));
        assertThatThrownBy(() -> transcoder.transcode(tooLong, workDir)).hasMessageContaining("o máximo é 7 minutos");
    }

    /** Um quadro por segundo e imagem minúscula, para o teste ser rápido. */
    private Path longVideo(int seconds) throws Exception {
        Path file = dir.resolve("longo-" + seconds + ".mp4");
        run("ffmpeg", "-y", "-v", "error", "-f", "lavfi", "-i", "testsrc=duration=" + seconds + ":size=64x64:rate=1",
                "-c:v", "libx264", "-pix_fmt", "yuv420p", file.toString());
        return file;
    }

    private Path h264(String size) throws Exception {
        Path file = dir.resolve("h264-" + size + ".mp4");
        run("ffmpeg", "-y", "-v", "error", "-f", "lavfi", "-i", "testsrc=duration=1:size=" + size + ":rate=10",
                "-f", "lavfi", "-i", "sine=duration=1", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-c:a", "aac", "-shortest",
                "-metadata", "location=+22.8137-047.0639/", file.toString());
        return file;
    }

    private static String videoStreamHash(Path file) throws Exception {
        return run("ffmpeg", "-v", "error", "-i", file.toString(), "-map", "0:v:0", "-c", "copy", "-f", "md5", "-");
    }

    @Test
    void arquivoQueNaoEhVideoFalhaENaoDeixaNadaParaTras() throws Exception {
        assumeTrue(transcoder.isAvailable(), "precisa do ffmpeg instalado");
        uploadVideo("#EXTM3U\nhttp://169.254.169.254/segredo\n".getBytes(), "video/mp4");

        videoJob.processPending();

        mine(STUDENT).andExpect(jsonPath("$[0].status").value("FAILED"))
                .andExpect(jsonPath("$[0].failureReason").isNotEmpty());
        assertThat(privateFiles()).isEmpty();
    }

    @Test
    void naoConcluiVideoQueNaoFoiRecebidoNemAceitaTamanhoDiferente() throws Exception {
        assumeTrue(transcoder.isAvailable(), "precisa do ffmpeg instalado");
        String body = startVideo(100, "video/mp4").andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(post("/private/user/gallery/" + id + "/complete").with(STUDENT)).andExpect(status().isBadRequest());
        mvc.perform(put(path(JsonPath.read(body, "$.upload.url"))).contentType("video/mp4").content(new byte[500]))
                .andExpect(status().isBadRequest());
        assertThat(privateFiles()).isEmpty();
    }

    @Test
    void envioAbandonadoHaMaisDeUmDiaEhApagadoComOArquivo() throws Exception {
        assumeTrue(transcoder.isAvailable(), "precisa do ffmpeg instalado");
        // O arquivo chega, mas o navegador fecha antes de chamar /complete.
        byte[] content = new byte[100];
        String body = startVideo(content.length, "video/mp4").andReturn().getResponse().getContentAsString();
        mvc.perform(put(path(JsonPath.read(body, "$.upload.url"))).contentType("video/mp4").content(content))
                .andExpect(status().isOk());
        String pending = id(submitPhoto(STUDENT, event, false));

        videoJob.removeAbandonedUploads();
        assertThat(items.findByEventId(event.getId())).as("ainda é recente").hasSize(2);
        assertThat(privateFiles()).hasSize(3);

        jdbc.update("UPDATE event_gallery_item SET created_at = ?", Timestamp.valueOf(LocalDateTime.now().minusHours(25)));
        videoJob.removeAbandonedUploads();

        assertThat(items.findByEventId(event.getId())).as("só o que estava em UPLOADING sai")
                .extracting(item -> item.getId().toString()).containsExactly(pending);
        assertThat(privateFiles()).extracting(p -> p.getFileName().toString())
                .containsExactlyInAnyOrder("media.jpg", "thumbnail.jpg");
    }

    @Test
    void videoDeUmGigabyteEhAceito() throws Exception {
        assumeTrue(transcoder.isAvailable(), "precisa do ffmpeg instalado");
        startVideo(1024L * 1024 * 1024, "video/mp4").andExpect(status().isCreated());
    }

    @Test
    void videoGrandeDemaisOuDeFormatoEstranhoEhRecusadoAntesDoEnvio() throws Exception {
        startVideo(1024L * 1024 * 1024 + 1, "video/mp4").andExpect(status().isBadRequest());
        startVideo(100, "application/x-msdownload").andExpect(status().isBadRequest());
    }

    // ---- apoio ----

    private Event newEvent(String slug, LocalDateTime start) {
        Event e = new Event();
        e.setTitle(slug);
        e.setSlug(slug);
        e.setDescription("teste");
        e.setStartDate(start);
        e.setEndDate(start.plusHours(2));
        e.setImportance(Event.EventImportance.MINOR);
        return events.save(e);
    }

    private ResultActions submitPhoto(RequestPostProcessor who, Event target, boolean anonymous) throws Exception {
        return submitPhoto(who, target, anonymous, jpegWithExif());
    }

    private ResultActions submitPhoto(RequestPostProcessor who, Event target, boolean anonymous, byte[] content) throws Exception {
        return mvc.perform(multipart("/private/user/events/" + target.getId() + "/gallery")
                .file(new MockMultipartFile("image", "foto.jpg", "image/jpeg", content))
                .param("consent", "true").param("anonymous", String.valueOf(anonymous)).with(who));
    }

    private ResultActions link(RequestPostProcessor who, String url) throws Exception {
        return mvc.perform(post("/private/user/events/" + event.getId() + "/gallery/links").with(who)
                .contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"" + url + "\",\"consent\":true}"));
    }

    private ResultActions startVideo(long size, String contentType) throws Exception {
        return mvc.perform(post("/private/user/events/" + event.getId() + "/gallery/videos").with(STUDENT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"contentType\":\"" + contentType + "\",\"sizeBytes\":" + size + ",\"consent\":true}"));
    }

    private String uploadVideo(byte[] content, String contentType) throws Exception {
        String body = startVideo(content.length, contentType).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        mvc.perform(put(path(JsonPath.read(body, "$.upload.url"))).contentType(contentType).content(content))
                .andExpect(status().isOk());
        String id = JsonPath.read(body, "$.id");
        mvc.perform(post("/private/user/gallery/" + id + "/complete").with(STUDENT)).andExpect(status().isOk());
        return id;
    }

    private ResultActions review(String decision, String id) throws Exception {
        return mvc.perform(post("/admin/gallery/review").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"" + decision + "\",\"ids\":[\"" + id + "\"]}")).andExpect(status().isOk());
    }

    private ResultActions report(RequestPostProcessor who, String id) throws Exception {
        return mvc.perform(post("/private/user/gallery/" + id + "/reports").with(who)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"apareço na foto\"}"));
    }

    private ResultActions mine(RequestPostProcessor who) throws Exception {
        return mvc.perform(get("/private/user/events/" + event.getId() + "/gallery/mine").with(who));
    }

    private ResultActions publicGallery() throws Exception {
        return mvc.perform(get("/public/events/slug/" + event.getSlug())).andExpect(status().isOk());
    }

    private static String id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    /** O caminho da URL sem o context path, que o MockMvc não usa. */
    private static String path(String url) {
        return URI.create(url).getPath().replaceFirst("^/api", "");
    }

    private Path publicFile(String url) {
        return dir.resolve("uploads").resolve(url.substring(url.indexOf("/public/files/") + "/public/files/".length()));
    }

    private List<Path> privateFiles() throws IOException {
        return filesIn(dir.resolve("uploads-private"));
    }

    private static List<Path> filesIn(Path folder) throws IOException {
        if (!Files.exists(folder)) return List.of();
        try (Stream<Path> paths = Files.walk(folder)) {
            return paths.filter(Files::isRegularFile).toList();
        }
    }

    private static String run(String... command) throws Exception {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(process.waitFor()).as(output).isZero();
        return output;
    }

    private static byte[] jpegWithExif() throws IOException {
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(640, 480, BufferedImage.TYPE_INT_RGB), "jpg", jpeg);
        byte[] exif = {
                (byte) 0xFF, (byte) 0xE1, 0x00, 0x22, 'E', 'x', 'i', 'f', 0, 0,
                'M', 'M', 0x00, 0x2A, 0x00, 0x00, 0x00, 0x08, 0x00, 0x01,
                0x01, 0x12, 0x00, 0x03, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x00
        };
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg.toByteArray(), 0, 2);
        out.write(exif);
        out.write(jpeg.toByteArray(), 2, jpeg.size() - 2);
        return out.toByteArray();
    }
}
