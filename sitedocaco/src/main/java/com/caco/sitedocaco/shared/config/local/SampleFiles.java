package com.caco.sitedocaco.shared.config.local;

import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.kind.FileKind;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;

/** Imagens e PDF de exemplo, gerados na hora e guardados no armazenamento. */
@Component
@Profile("local")
@RequiredArgsConstructor
public class SampleFiles {

    private final FileStorage fileStorage;

    public String image(ImageKind kind, int width, int height, Color color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(color);
        graphics.fillRect(0, 0, width, height);
        graphics.setColor(color.brighter());
        graphics.fillOval(width / 2 - height / 4, height / 4, height / 2, height / 2);
        graphics.dispose();

        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            return store(kind, bytes.toByteArray(), "exemplo.png", "image/png");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String pdf(FileKind kind) {
        return store(kind, pdfBytes(), "exemplo.pdf", "application/pdf");
    }

    private String store(FileKind kind, byte[] content, String filename, String contentType) {
        return fileStorage.store(new UploadRequest(kind, content, filename, contentType)).url();
    }

    /** Um PDF de uma página, montado à mão para não depender de biblioteca. */
    private static byte[] pdfBytes() {
        String text = "BT /F1 24 Tf 72 720 Td (Prova de exemplo) Tj ET";
        String[] objects = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R"
                        + " /Resources << /Font << /F1 5 0 R >> >> >>",
                "<< /Length " + text.length() + " >>\nstream\n" + text + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"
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
        return pdf.toString().getBytes(StandardCharsets.US_ASCII);
    }
}
