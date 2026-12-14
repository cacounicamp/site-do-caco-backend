package com.caco.sitedocaco.shared.config.local.media;

import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.kind.DocumentKind;
import com.caco.sitedocaco.shared.storage.kind.FileKind;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;

/** Imagens (os {@code *Art} deste pacote) e PDFs de exemplo, gerados na hora e guardados no armazenamento. */
@Component
@Profile("local")
@RequiredArgsConstructor
public class SampleFiles {

    private final FileStorage fileStorage;

    /** Gera vários arquivos usando todos os núcleos. {@code generate} não pode mexer no banco. */
    public <T> List<String> inParallel(List<T> items, Function<T, String> generate) {
        return items.parallelStream().map(generate).toList();
    }

    public String cover(ImageKind kind, int width, int height, String title, String subtitle, long seed) {
        return jpeg(kind, CoverArt.draw(width, height, title, subtitle, seed));
    }

    public String photo(ImageKind kind, int width, int height, long seed) {
        return jpeg(kind, SceneArt.photo(width, height, seed));
    }

    public String sticker(String label, long seed) {
        return png(ImageKind.STICKER, StickerArt.draw(600, label, seed));
    }

    public String avatar(String initials, long seed) {
        return png(ImageKind.PROFILE_AVATAR, AvatarArt.draw(256, initials, seed));
    }

    /** PDF de uma página: a primeira linha vira o título. */
    public String pdf(DocumentKind kind, List<String> lines) {
        return store(kind, pdfBytes(lines), "exemplo.pdf", "application/pdf");
    }

    private String png(ImageKind kind, BufferedImage image) {
        return image(kind, image, "png");
    }

    private String jpeg(ImageKind kind, BufferedImage image) {
        return image(kind, image, "jpg");
    }

    private String image(ImageKind kind, BufferedImage image, String format) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, format, bytes);
            String type = format.equals("jpg") ? "image/jpeg" : "image/png";
            return store(kind, bytes.toByteArray(), "exemplo." + format, type);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String store(FileKind kind, byte[] content, String filename, String contentType) {
        return fileStorage.store(new UploadRequest(kind, content, filename, contentType)).url();
    }

    /** Montado à mão para não depender de biblioteca. Latin-1: um byte por caractere, como o xref exige. */
    private static byte[] pdfBytes(List<String> lines) {
        StringBuilder text = new StringBuilder("BT /F1 20 Tf 72 760 Td (" + escape(lines.getFirst()) + ") Tj /F1 12 Tf");
        for (int i = 1; i < lines.size(); i++) {
            text.append(" 0 -").append(i == 1 ? 36 : 22).append(" Td (").append(escape(lines.get(i))).append(") Tj");
        }
        text.append(" ET");

        String[] objects = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R"
                        + " /Resources << /Font << /F1 5 0 R >> >> >>",
                "<< /Length " + text.length() + " >>\nstream\n" + text + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"
        };
        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        StringBuilder xref = new StringBuilder("xref\n0 " + (objects.length + 1) + "\n0000000000 65535 f \n");
        for (int i = 0; i < objects.length; i++) {
            xref.append(String.format("%010d 00000 n \n", pdf.length()));
            pdf.append(i + 1).append(" 0 obj\n").append(objects[i]).append("\nendobj\n");
        }
        int start = pdf.length();
        pdf.append(xref)
                .append("trailer\n<< /Size ").append(objects.length + 1).append(" /Root 1 0 R >>\n")
                .append("startxref\n").append(start).append("\n%%EOF\n");
        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static String escape(String line) {
        return line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }
}
