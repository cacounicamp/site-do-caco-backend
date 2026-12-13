package com.caco.sitedocaco.infrastructure.storage.local;

import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.StorageException;
import com.caco.sitedocaco.shared.storage.StoredFile;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

/** Guarda os arquivos em disco. Selecionado por {@code app.storage.provider=local}; são servidos em {@code /public/files/**}. */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local")
public class LocalFileStorage implements FileStorage {

    private final Path root;
    private final String publicUrl;

    public LocalFileStorage(@Value("${app.storage.local.dir}") String dir,
                            @Value("${app.base-url}") String baseUrl) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.publicUrl = baseUrl + "/public/files/";
    }

    @Override
    public StoredFile store(UploadRequest request) throws StorageException {
        request.kind().validate(request);

        // O nome original não é usado no caminho; só a extensão, e apenas se for simples.
        String name = request.kind().code() + "/" + UUID.randomUUID() + extensionOf(request.originalFilename());
        try {
            Path target = root.resolve(name);
            Files.createDirectories(target.getParent());
            Files.write(target, request.content());
        } catch (IOException e) {
            throw new StorageException("Falha ao salvar o arquivo em disco.", e);
        }
        return new StoredFile(publicUrl + name, request.kind(), request.sizeBytes());
    }

    @Override
    public void delete(String url) throws StorageException {
        if (url == null || !url.startsWith(publicUrl)) {
            return;
        }
        Path target = root.resolve(url.substring(publicUrl.length())).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            throw new StorageException("Falha ao remover o arquivo do disco.", e);
        }
    }

    private static String extensionOf(String filename) {
        if (filename == null) return "";
        String extension = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return filename.contains(".") && extension.matches("[a-z0-9]{1,5}") ? "." + extension : "";
    }
}
