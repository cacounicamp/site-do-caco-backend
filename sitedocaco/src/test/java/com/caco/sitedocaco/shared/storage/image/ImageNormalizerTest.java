package com.caco.sitedocaco.shared.storage.image;

import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ImageNormalizerTest {

    private static final ImageKind AVATAR = ImageKind.PROFILE_AVATAR; // 1:1, até 1024x1024 e 2MB

    @Test
    void imagemQueJaCabeNaoEhTocada() {
        UploadRequest original = request(AVATAR, photo(800, 800), "png", "foto.png");

        assertThat(AVATAR.prepare(original)).isSameAs(original);
    }

    /** 28000x28000 ocupariam 784 MB decodificados. */
    @Test
    void gifMinusculoComDimensoesEnormesEhRecusadoSemDecodificar() {
        byte[] bomb = {
                'G', 'I', 'F', '8', '9', 'a', 0x60, 0x6D, 0x60, 0x6D, (byte) 0x80, 0, 0, // 28000x28000, paleta de 2 cores
                0, 0, 0, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF,
                0x2C, 0, 0, 0, 0, 0x60, 0x6D, 0x60, 0x6D, 0, 2, 2, 0x4C, 0x01, 0, 0x3B};

        for (ImageKind kind : ImageKind.values()) {
            assertThatThrownBy(() -> kind.prepare(new UploadRequest(kind, bomb, "foto.gif", "image/gif")))
                    .isInstanceOf(BusinessRuleException.class).hasMessageContaining("28000x28000");
        }
    }

    @Test
    void fotoGrandeDemaisViraJpegQueCabe() {
        UploadRequest original = request(AVATAR, photo(3000, 3000), "jpg", "Minha Foto.JPG");

        UploadRequest prepared = AVATAR.prepare(original);

        BufferedImage result = decode(prepared);
        assertThat(result.getWidth()).isLessThanOrEqualTo(1024);
        assertThat(result.getHeight()).isLessThanOrEqualTo(1024);
        assertThat(result.getWidth()).isEqualTo(result.getHeight());
        assertThat(prepared.contentType()).isEqualTo("image/jpeg");
        assertThat(prepared.originalFilename()).isEqualTo("Minha Foto.jpg");
        assertThat(prepared.sizeBytes()).isLessThanOrEqualTo(AVATAR.maxSizeBytes());
        AVATAR.validate(prepared); // o que sai da normalização é sempre válido para o tipo
    }

    @Test
    void imagemComTransparenciaContinuaPngSemPerderOCanalAlfa() {
        BufferedImage image = new BufferedImage(2000, 2000, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(200, 30, 30));
        g.fillOval(300, 300, 1400, 1400); // o resto fica transparente
        g.dispose();

        UploadRequest prepared = AVATAR.prepare(request(AVATAR, image, "png", "adesivo.png"));

        BufferedImage result = decode(prepared);
        assertThat(prepared.contentType()).isEqualTo("image/png");
        assertThat(prepared.originalFilename()).isEqualTo("adesivo.png");
        assertThat(result.getWidth()).isEqualTo(1024);
        assertThat(result.getRGB(2, 2) >>> 24).as("canto continua transparente").isZero();
        assertThat(result.getRGB(512, 512) >>> 24).as("centro continua opaco").isEqualTo(255);
    }

    @Test
    void pngOpacoQueNaoCabeComoPngViraJpeg() {
        UploadRequest prepared = AVATAR.prepare(request(AVATAR, noise(1500, 1500), "png", "captura.png"));

        assertThat(prepared.contentType()).isEqualTo("image/jpeg");
        assertThat(prepared.originalFilename()).isEqualTo("captura.jpg");
        assertThat(prepared.sizeBytes()).isLessThanOrEqualTo(AVATAR.maxSizeBytes());
    }

    @Test
    void proporcaoErradaContinuaSendoRecusada() {
        UploadRequest wide = request(AVATAR, photo(3000, 1000), "jpg", "larga.jpg");

        assertThatThrownBy(() -> AVATAR.prepare(wide))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("proporção 1:1");
    }

    @Test
    void rotacaoExifEhAplicadaAntesDeConferirAProporcao() {
        // Foto de celular em pé (2160x3840), com um bloco vermelho no canto superior esquerdo,
        // marcada como "girar 90° no sentido horário" (EXIF 6): vira uma foto 16:9 deitada.
        BufferedImage portrait = photo(2160, 3840);
        Graphics2D g = portrait.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, 600, 600);
        g.dispose();
        byte[] jpeg = withExifOrientation(encode(portrait, "jpg"), 6);

        UploadRequest prepared = ImageKind.EVENT_COVER.prepare(
                new UploadRequest(ImageKind.EVENT_COVER, jpeg, "celular.jpg", "image/jpeg"));

        BufferedImage result = decode(prepared);
        assertThat(result.getWidth()).isEqualTo(1920);
        assertThat(result.getHeight()).isEqualTo(1080);
        Color topRight = new Color(result.getRGB(result.getWidth() - 40, 40));
        assertThat(topRight.getRed()).as("o bloco vermelho foi para o canto superior direito").isGreaterThan(180);
        assertThat(topRight.getGreen()).isLessThan(90);
    }

    @Test
    void gifNaoEhTocado() throws IOException {
        UploadRequest gif = new UploadRequest(AVATAR, encode(photo(500, 500), "gif"), "animado.gif", "image/gif");

        assertThat(AVATAR.prepare(gif)).isSameAs(gif);
    }

    @Test
    void resolucaoAbusivaEhRecusadaSemDecodificar() {
        BufferedImage huge = new BufferedImage(8000, 8000, BufferedImage.TYPE_BYTE_BINARY); // ~64 milhões de pixels, poucos KB em PNG

        assertThatThrownBy(() -> ImageKind.FREE.prepare(request(ImageKind.FREE, huge, "png", "enorme.png")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("resolução alta demais");
    }

    @Test
    void arquivoQueNaoEhImagemSegueParaAValidacaoNormal() {
        UploadRequest lixo = new UploadRequest(AVATAR, new byte[]{1, 2, 3}, "x.png", "image/png");

        assertThat(AVATAR.prepare(lixo)).isSameAs(lixo);
        assertThatThrownBy(() -> AVATAR.validate(lixo)).isInstanceOf(BusinessRuleException.class);
    }

    // ---- imagens de teste ----

    /** Gradiente com um pouco de ruído: comprime como uma foto de verdade, sem ser trivial. */
    public static BufferedImage photo(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Random random = new Random(7);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int r = Math.min(255, 255 * x / width + random.nextInt(16));
                int g = Math.min(255, 255 * y / height + random.nextInt(16));
                int b = Math.min(255, 128 + random.nextInt(32));
                image.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
        return image;
    }

    /** Ruído puro: o pior caso para qualquer compressão sem perdas. */
    private static BufferedImage noise(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Random random = new Random(3);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, random.nextInt(0x1000000));
            }
        }
        return image;
    }

    private static UploadRequest request(ImageKind kind, BufferedImage image, String format, String filename) {
        String type = format.equals("jpg") ? "image/jpeg" : "image/" + format;
        return new UploadRequest(kind, encode(image, format), filename, type);
    }

    private static byte[] encode(BufferedImage image, String format) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, format, out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BufferedImage decode(UploadRequest request) {
        try {
            return ImageIO.read(new ByteArrayInputStream(request.content()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Insere, logo após o início do JPEG, um bloco EXIF que só diz a orientação. */
    private static byte[] withExifOrientation(byte[] jpeg, int orientation) {
        byte[] exif = {
                (byte) 0xFF, (byte) 0xE1, 0x00, 0x22,                  // APP1, 34 bytes
                'E', 'x', 'i', 'f', 0, 0,
                'M', 'M', 0x00, 0x2A, 0x00, 0x00, 0x00, 0x08,          // cabeçalho TIFF (big-endian)
                0x00, 0x01,                                            // uma entrada
                0x01, 0x12, 0x00, 0x03, 0x00, 0x00, 0x00, 0x01,        // tag 0x0112 (orientação), SHORT, 1 valor
                0x00, (byte) orientation, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x00                                 // sem próxima IFD
        };
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2); // SOI
        out.write(exif, 0, exif.length);
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }
}
