package com.caco.sitedocaco.shared.storage.image;

import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Aceita imagens maiores do que o {@link ImageKind} permite e as reduz até caberem, com a menor perda possível.
 *
 * <ul>
 *   <li>Imagem que já cabe (tamanho, dimensões e proporção) passa intacta: não é recomprimida.</li>
 *   <li>Proporção errada continua sendo recusada: cortar é decisão de quem envia, não do servidor.</li>
 *   <li>Fotos e imagens opacas viram JPEG com qualidade de {@value #MIN_JPEG_QUALITY_PERCENT}% a 90%; imagens
 *       com transparência continuam PNG e só perdem resolução; PNG opaco tenta ficar PNG antes de virar JPEG.</li>
 *   <li>Se, mesmo na menor qualidade e reduzindo até {@value #MIN_SCALE_PERCENT}% do limite de dimensões, não couber,
 *       a imagem é recusada.</li>
 *   <li>A rotação EXIF das fotos de celular é aplicada, e os metadados (como a localização GPS) saem do arquivo novo.</li>
 *   <li>GIF não é tocado (recodificar perderia a animação) e segue as regras normais do tipo.</li>
 * </ul>
 */
@Slf4j
public final class ImageNormalizer {

    /** Maior arquivo de imagem aceito para tentar a compressão (alinhado a {@code spring.servlet.multipart.max-file-size}). */
    public static final long MAX_INPUT_BYTES = 30L * 1024 * 1024;

    /** Decodificada, uma imagem ocupa ~4 bytes por pixel: acima disso o servidor corre risco de ficar sem memória. */
    static final long MAX_PIXELS = 60_000_000L;

    static final int MIN_JPEG_QUALITY_PERCENT = 80;
    static final int MIN_SCALE_PERCENT = 50;

    private static final double[] JPEG_QUALITIES = {0.90, 0.85, MIN_JPEG_QUALITY_PERCENT / 100.0};
    private static final double SCALE_STEP = 0.9;
    private static final Set<String> LOSSLESS_FORMATS = Set.of("png", "bmp", "tiff");

    /** Compressões simultâneas: cada uma segura a imagem decodificada na memória. */
    private static final Semaphore SLOTS = new Semaphore(2);
    private static final long WAIT_FOR_SLOT_SECONDS = 30;

    private ImageNormalizer() {
    }

    public static UploadRequest prepare(ImageKind kind, UploadRequest request) {
        return prepare(kind, request, false);
    }

    /**
     * Como {@link #prepare}, mas recodifica sempre, mesmo que a imagem já caiba: o resultado não carrega nenhum
     * metadado do arquivo original (localização GPS, modelo do celular...). Só aceita JPEG e PNG.
     */
    public static UploadRequest sanitize(ImageKind kind, UploadRequest request) {
        Header header = readHeader(request.content());
        if (header == null || !Set.of("jpeg", "png").contains(header.format())
                || request.contentType() == null || !request.contentType().startsWith("image/")) {
            throw new BusinessRuleException("Envie uma foto em JPEG ou PNG.");
        }
        return prepare(kind, request, true);
    }

    /** Versão pequena de uma imagem já tratada, para listagens. JPEG, ou PNG se houver transparência. */
    public static UploadRequest thumbnail(UploadRequest image, int maxSide) {
        acquireSlot();
        try {
            BufferedImage decoded = decode(image.content());
            boolean transparent = hasTransparency(decoded);
            double scale = Math.min(1.0, (double) maxSide / Math.max(decoded.getWidth(), decoded.getHeight()));
            String format = transparent ? "png" : "jpg";
            return new UploadRequest(image.kind(), encode(decoded, scale, format, transparent ? 0 : 0.8),
                    "miniatura." + format, transparent ? "image/png" : "image/jpeg");
        } finally {
            SLOTS.release();
        }
    }

    private static UploadRequest prepare(ImageKind kind, UploadRequest request, boolean alwaysReencode) {
        String contentType = request.contentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return request; // quem valida devolve o erro apropriado
        }
        if (request.sizeBytes() > MAX_INPUT_BYTES) {
            throw new BusinessRuleException(String.format(
                    "Imagem '%s' excede o tamanho máximo de envio de %dMB.", kind.code(), MAX_INPUT_BYTES / (1024 * 1024)));
        }

        Header header = readHeader(request.content());
        if (header == null) {
            return request;
        }
        if (header.format().equals("gif")) {
            // Antes de decodificar: poucos bytes de GIF podem declarar dimensões que esgotam a memória.
            kind.checkDimensions(header.width(), header.height());
            return request;
        }
        if ((long) header.width() * header.height() > MAX_PIXELS) {
            throw new BusinessRuleException(String.format(
                    "Imagem '%s' tem resolução alta demais (%dx%d); reduza antes de enviar.",
                    kind.code(), header.width(), header.height()));
        }

        acquireSlot();
        try {
            return normalize(kind, request, header, alwaysReencode);
        } finally {
            SLOTS.release();
        }
    }

    private static UploadRequest normalize(ImageKind kind, UploadRequest request, Header header, boolean alwaysReencode) {
        BufferedImage image = decode(request.content());
        int width = image.getWidth();
        int height = image.getHeight();

        // Já com a rotação EXIF aplicada: é o que as pessoas vão ver.
        kind.checkAspectRatio(width, height);

        boolean fits = request.sizeBytes() <= kind.maxSizeBytes() && width <= kind.maxWidth() && height <= kind.maxHeight();
        if (fits && !alwaysReencode) {
            return request;
        }

        boolean transparent = hasTransparency(image);
        boolean tryLosslessFirst = LOSSLESS_FORMATS.contains(header.format());
        double fullScale = Math.min(1.0, Math.min((double) kind.maxWidth() / width, (double) kind.maxHeight() / height));
        double minScale = fullScale * MIN_SCALE_PERCENT / 100.0;

        for (double scale = fullScale; scale >= minScale - 1e-9; scale *= SCALE_STEP) {
            if (transparent || (tryLosslessFirst && scale == fullScale)) {
                byte[] png = encode(image, scale, "png", 0);
                if (png.length <= kind.maxSizeBytes()) {
                    return result(kind, request, png, "png", "image/png", width, height, scale);
                }
            }
            if (!transparent) {
                for (double quality : JPEG_QUALITIES) {
                    byte[] jpeg = encode(image, scale, "jpg", quality);
                    if (jpeg.length <= kind.maxSizeBytes()) {
                        return result(kind, request, jpeg, "jpg", "image/jpeg", width, height, scale);
                    }
                }
            }
        }
        throw new BusinessRuleException(String.format(
                "Não foi possível reduzir a imagem '%s' para caber em %dMB (%dx%d) sem prejudicar a qualidade. "
                        + "Envie uma imagem menor.",
                kind.code(), kind.maxSizeBytes() / (1024 * 1024), kind.maxWidth(), kind.maxHeight()));
    }

    private static UploadRequest result(ImageKind kind, UploadRequest original, byte[] bytes, String extension,
                                        String contentType, int width, int height, double scale) {
        log.info("Imagem '{}' reduzida: {}KB {}x{} -> {}KB {}x{} ({})", kind.code(), original.sizeBytes() / 1024, width, height,
                bytes.length / 1024, Math.round(width * scale), Math.round(height * scale), extension);
        return new UploadRequest(kind, bytes, baseName(original.originalFilename()) + "." + extension, contentType);
    }

    private static byte[] encode(BufferedImage image, double scale, String format, double quality) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            var builder = Thumbnails.of(image).scale(scale).outputFormat(format);
            if (quality > 0) {
                builder.outputQuality(quality);
            }
            builder.toOutputStream(out);
            return out.toByteArray();
        } catch (IOException | RuntimeException e) {
            throw unreadable(e);
        }
    }

    /** Lê a imagem aplicando a rotação EXIF. */
    private static BufferedImage decode(byte[] content) {
        try {
            return Thumbnails.of(new ByteArrayInputStream(content)).scale(1.0).asBufferedImage();
        } catch (IOException | RuntimeException e) {
            throw unreadable(e);
        }
    }

    private static BusinessRuleException unreadable(Exception cause) {
        log.warn("Falha ao processar imagem enviada", cause);
        return new BusinessRuleException("Não foi possível interpretar a imagem como formato válido.");
    }

    /** Só há transparência de fato se algum pixel não for opaco; PNG com canal alfa todo opaco conta como opaco. */
    static boolean hasTransparency(BufferedImage image) {
        if (!image.getColorModel().hasAlpha()) {
            return false;
        }
        int width = image.getWidth();
        int[] row = new int[width];
        for (int y = 0; y < image.getHeight(); y++) {
            image.getRGB(0, y, width, 1, row, 0, width);
            for (int argb : row) {
                if ((argb >>> 24) != 0xFF) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Formato e dimensões lidos só do cabeçalho, sem decodificar a imagem. */
    private static Header readHeader(byte[] content) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                return new Header(reader.getFormatName().toLowerCase(Locale.ROOT), reader.getWidth(0), reader.getHeight(0));
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static void acquireSlot() {
        try {
            if (!SLOTS.tryAcquire(WAIT_FOR_SLOT_SECONDS, TimeUnit.SECONDS)) {
                throw busy();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw busy();
        }
    }

    private static BusinessRuleException busy() {
        return new BusinessRuleException("O servidor está processando muitas imagens agora. Tente novamente em instantes.");
    }

    private static String baseName(String filename) {
        if (filename == null || filename.isBlank()) return "imagem";
        int dot = filename.lastIndexOf('.');
        String base = dot > 0 ? filename.substring(0, dot) : filename;
        return base.isBlank() ? "imagem" : base;
    }

    private record Header(String format, int width, int height) {
    }
}
