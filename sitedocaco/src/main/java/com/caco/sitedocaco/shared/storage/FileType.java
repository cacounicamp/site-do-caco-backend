package com.caco.sitedocaco.shared.storage;

import java.util.Locale;
import java.util.Set;

/**
 * Tipo de um arquivo, decidido pelos primeiros bytes. O nome e o {@code Content-Type} que o cliente informa não são
 * confiáveis: um arquivo aceito como PDF ou imagem poderia ser servido como página HTML no domínio do site.
 *
 * @param extension   com o ponto, ou vazia
 * @param contentType {@code application/octet-stream} (que o navegador baixa em vez de abrir) quando não é reconhecido
 */
public record FileType(String extension, String contentType) {

    private static final String UNKNOWN = "application/octet-stream";
    /** Documentos que os navegadores não abrem; mantêm a extensão para quem baixar. */
    private static final Set<String> DOWNLOADS = Set.of("doc", "docx");

    public static FileType of(byte[] content, String filename) {
        if (startsWith(content, 0x89, 'P', 'N', 'G')) return new FileType(".png", "image/png");
        if (startsWith(content, 0xFF, 0xD8, 0xFF)) return new FileType(".jpg", "image/jpeg");
        if (startsWith(content, 'G', 'I', 'F', '8')) return new FileType(".gif", "image/gif");
        if (startsWith(content, 'B', 'M')) return new FileType(".bmp", "image/bmp");
        if (startsWith(content, 'I', 'I', 0x2A, 0) || startsWith(content, 'M', 'M', 0, 0x2A)) {
            return new FileType(".tiff", "image/tiff");
        }
        if (startsWith(content, '%', 'P', 'D', 'F', '-')) return new FileType(".pdf", "application/pdf");

        String extension = filename == null ? "" : filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return new FileType(DOWNLOADS.contains(extension) ? "." + extension : "", UNKNOWN);
    }

    private static boolean startsWith(byte[] content, int... prefix) {
        if (content.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if ((content[i] & 0xFF) != prefix[i]) return false;
        }
        return true;
    }
}
