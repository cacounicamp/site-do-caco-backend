package com.caco.sitedocaco.infrastructure.storage.local;

import com.caco.sitedocaco.shared.storage.AbstractFileStorage;
import com.caco.sitedocaco.shared.storage.FileType;
import com.caco.sitedocaco.shared.storage.StorageException;
import com.caco.sitedocaco.shared.storage.StoredFile;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Guarda os arquivos em disco. Selecionado por {@code app.storage.provider=local}; são servidos em {@code /public/files/**}. */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local")
public class LocalFileStorage extends AbstractFileStorage {

    private final Path root;
    private final String publicUrl;

    public LocalFileStorage(@Value("${app.storage.local.dir}") String dir,
                            @Value("${app.base-url}") String baseUrl) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.publicUrl = baseUrl + "/public/files/";
    }

    @Override
    protected StoredFile upload(UploadRequest request, FileType type) throws StorageException {

        // O nome original não é usado no caminho; a extensão vem do conteúdo.
        String name = request.kind().code() + "/" + UUID.randomUUID() + type.extension();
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
}
