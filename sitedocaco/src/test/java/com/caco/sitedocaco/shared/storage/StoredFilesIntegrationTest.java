package com.caco.sitedocaco.shared.storage;

import com.caco.sitedocaco.features.events.dto.request.UpdateEventDTO;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.service.EventService;
import com.caco.sitedocaco.features.home.dto.request.CreateBannerDTO;
import com.caco.sitedocaco.features.home.dto.request.UpdateBannerDTO;
import com.caco.sitedocaco.features.home.service.BannerService;
import com.caco.sitedocaco.features.users.dto.request.UpdateProfileDTO;
import com.caco.sitedocaco.features.users.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** O arquivo antigo só some depois do commit, e o novo não sobra se a transação for desfeita. */
@SpringBootTest
@ActiveProfiles("local")
class StoredFilesIntegrationTest {

    private static final String PUBLIC = "/public/files/";

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("files.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired BannerService banners;
    @Autowired UserService users;
    @Autowired EventService events;
    @Autowired EventRepository eventRepository;
    @Autowired TransactionTemplate transaction;

    @Test
    void trocarEExcluirBannerApagaAImagem() throws IOException {
        var banner = banners.createBanner(new CreateBannerDTO("b", image(320, 180), "https://caco.ic.unicamp.br", true));
        String first = banner.getImageUrl();

        String second = banners.updateBanner(banner.getId(), new UpdateBannerDTO(null, image(320, 180), null, null)).getImageUrl();
        assertThat(file(first)).doesNotExist();
        assertThat(file(second)).exists();

        banners.deleteBanner(banner.getId());
        assertThat(file(second)).doesNotExist();
    }

    @Test
    void rollbackMantemOAntigoEApagaONovo() throws IOException {
        var banner = banners.createBanner(new CreateBannerDTO("b", image(320, 180), "https://caco.ic.unicamp.br", true));

        String discarded = transaction.execute(tx -> {
            tx.setRollbackOnly();
            try {
                return banners.updateBanner(banner.getId(), new UpdateBannerDTO(null, image(320, 180), null, null)).getImageUrl();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });

        assertThat(file(discarded)).doesNotExist();
        assertThat(file(banner.getImageUrl())).exists();
    }

    @Test
    void imagemRecusadaNaoApagaAAtual() throws IOException {
        var banner = banners.createBanner(new CreateBannerDTO("b", image(320, 180), "https://caco.ic.unicamp.br", true));
        MultipartFile notImage = new MockMultipartFile("imageFile", "x.png", "image/png", "texto".getBytes());

        assertThatThrownBy(() -> banners.updateBanner(banner.getId(), new UpdateBannerDTO(null, notImage, null, null)));
        assertThat(file(banner.getImageUrl())).exists();
    }

    @Test
    @WithMockUser(username = "estudante@dac.unicamp.br")
    void trocarAFotoDePerfilApagaAAnterior() throws IOException {
        String first = users.updateProfile(new UpdateProfileDTO(null, image(64, 64))).avatarUrl();
        String second = users.updateProfile(new UpdateProfileDTO(null, image(64, 64))).avatarUrl();

        assertThat(file(first)).doesNotExist();
        assertThat(file(second)).exists();
    }

    @Test
    void removerACapaDoEventoApagaAImagem() throws IOException {
        UUID id = eventRepository.findAll().getFirst().getId();
        String cover = events.updateEvent(id, cover(image(320, 180), null)).getCoverImage();
        assertThat(file(cover)).exists();

        assertThat(events.updateEvent(id, cover(null, true)).getCoverImage()).isNull();
        assertThat(file(cover)).doesNotExist();
    }

    private static UpdateEventDTO cover(MultipartFile image, Boolean remove) {
        return new UpdateEventDTO(null, null, null, null, null, null, null, image, remove, null);
    }

    private static Path file(String url) {
        return dir.resolve("uploads").resolve(url.substring(url.indexOf(PUBLIC) + PUBLIC.length()));
    }

    private static MultipartFile image(int width, int height) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", out);
        return new MockMultipartFile("image", "x.png", "image/png", out.toByteArray());
    }
}
