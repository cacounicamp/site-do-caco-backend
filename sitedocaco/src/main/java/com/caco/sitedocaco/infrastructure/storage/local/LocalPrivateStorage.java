package com.caco.sitedocaco.infrastructure.storage.local;

import com.caco.sitedocaco.shared.storage.StorageException;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import com.caco.sitedocaco.shared.storage.staging.SignedTokens;
import com.caco.sitedocaco.shared.storage.staging.UploadTarget;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * Área privada em disco, numa pasta irmã da dos arquivos públicos (que são servidos em {@code /public/files/**}).
 * O "envio direto" é um endpoint da própria aplicação ({@link LocalDirectUploadController}).
 */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local")
public class LocalPrivateStorage implements PrivateStorage {

    static final String UPLOAD_PURPOSE = "local-upload";

    private final Path root;
    private final Path publicRoot;
    private final String baseUrl;
    private final SignedTokens tokens;

    public LocalPrivateStorage(@Value("${app.storage.local.dir}") String publicDir,
                               @Value("${app.base-url}") String baseUrl,
                               SignedTokens tokens) {
        this.publicRoot = Path.of(publicDir).toAbsolutePath().normalize();
        this.root = publicRoot.resolveSibling(publicRoot.getFileName() + "-private");
        this.baseUrl = baseUrl;
        this.tokens = tokens;
    }

    @Override
    public void put(String key, Path file, String contentType) {
        copy(file, resolve(root, key));
    }

    @Override
    public void downloadTo(String key, Path target) {
        copy(resolve(root, key), target);
    }

    @Override
    public OptionalLong size(String key) {
        try {
            Path file = resolve(root, key);
            return Files.exists(file) ? OptionalLong.of(Files.size(file)) : OptionalLong.empty();
        } catch (IOException e) {
            throw new StorageException("Falha ao consultar o arquivo em disco.", e);
        }
    }

    @Override
    public Resource resource(String key) {
        return new FileSystemResource(resolve(root, key));
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(root, key));
        } catch (IOException e) {
            throw new StorageException("Falha ao remover o arquivo do disco.", e);
        }
    }

    @Override
    public String publish(String key, String publicKey, String contentType) {
        copy(resolve(root, key), resolve(publicRoot, publicKey));
        return baseUrl + "/public/files/" + publicKey;
    }

    @Override
    public Optional<UploadTarget> directUpload(String key, String contentType, long sizeBytes, Duration validFor) {
        String token = tokens.create(UPLOAD_PURPOSE, sizeBytes + " " + key, validFor);
        return Optional.of(new UploadTarget(baseUrl + "/public/direct-uploads/" + token, "PUT", Map.of("Content-Type", contentType)));
    }

    /** Grava o corpo de um envio direto, recusando qualquer tamanho diferente do autorizado. */
    void receive(String key, long expectedSize, InputStream body) throws IOException {
        Path target = resolve(root, key);
        Files.createDirectories(target.getParent());
        Path partial = Files.createTempFile(target.getParent(), "envio-", ".parcial");
        try {
            long written = 0;
            try (OutputStream out = Files.newOutputStream(partial)) {
                byte[] buffer = new byte[64 * 1024];
                for (int n; (n = body.read(buffer)) != -1; ) {
                    written += n;
                    if (written > expectedSize) break;
                    out.write(buffer, 0, n);
                }
            }
            if (written != expectedSize) {
                throw new IllegalArgumentException("O arquivo enviado não tem o tamanho informado.");
            }
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(partial);
        }
    }

    private static Path resolve(Path base, String key) {
        Path path = base.resolve(key).normalize();
        if (!path.startsWith(base)) {
            throw new StorageException("Chave de arquivo inválida.");
        }
        return path;
    }

    private static void copy(Path from, Path to) {
        try {
            Files.createDirectories(to.toAbsolutePath().getParent());
            Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("Falha ao copiar o arquivo em disco.", e);
        }
    }
}
