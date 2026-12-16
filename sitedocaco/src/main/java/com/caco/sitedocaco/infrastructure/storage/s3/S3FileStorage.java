package com.caco.sitedocaco.infrastructure.storage.s3;

import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.StorageException;
import com.caco.sitedocaco.shared.storage.StoredFile;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.Locale;
import java.util.UUID;

/**
 * Guarda os arquivos no S3 do CACo. Selecionado por {@code app.storage.provider=s3}.
 * A chave do objeto é {@code <tipo>/<uuid>.<extensão>}; a URL devolvida é {@code app.storage.s3.public-url}
 * seguida da chave, e é por ela que o {@link #delete(String)} descobre o objeto.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3FileStorage implements FileStorage {

    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";
    /** Os nomes são UUIDs e nunca são reescritos; navegadores e CDN podem guardar para sempre. */
    private static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

    private final S3Client s3;
    private final String bucket;
    private final String publicPrefix;

    public S3FileStorage(S3Client s3, S3Properties properties) {
        this.s3 = s3;
        this.bucket = properties.bucket();
        this.publicPrefix = stripTrailingSlashes(properties.publicUrl()) + "/";
    }

    @Override
    public StoredFile store(UploadRequest request) throws StorageException {
        request.kind().validate(request);

        // O nome original não é usado na chave; só a extensão, e apenas se for simples.
        String key = request.kind().code() + "/" + UUID.randomUUID() + extensionOf(request.originalFilename());
        String contentType = request.contentType() == null || request.contentType().isBlank()
                ? DEFAULT_CONTENT_TYPE : request.contentType();
        try {
            s3.putObject(PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(contentType)
                            .cacheControl(CACHE_CONTROL)
                            .build(),
                    RequestBody.fromBytes(request.content()));
        } catch (SdkException e) {
            throw new StorageException("Falha ao enviar o arquivo para o S3.", e);
        }
        return new StoredFile(publicPrefix + key, request.kind(), request.sizeBytes());
    }

    @Override
    public void delete(String url) throws StorageException {
        // Arquivos antigos (imgBB, por exemplo) têm outra URL e não são nossos para apagar.
        if (url == null || !url.startsWith(publicPrefix)) {
            return;
        }
        String key = url.substring(publicPrefix.length());
        if (key.isBlank()) {
            return;
        }
        try {
            // Apagar um objeto que não existe também dá sucesso no S3.
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (SdkException e) {
            throw new StorageException("Falha ao remover o arquivo do S3.", e);
        }
    }

    private static String stripTrailingSlashes(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') end--;
        return value.substring(0, end);
    }

    private static String extensionOf(String filename) {
        if (filename == null) return "";
        String extension = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return filename.contains(".") && extension.matches("[a-z0-9]{1,5}") ? "." + extension : "";
    }
}
