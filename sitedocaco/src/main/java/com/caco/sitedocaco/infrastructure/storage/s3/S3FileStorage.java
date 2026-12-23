package com.caco.sitedocaco.infrastructure.storage.s3;

import com.caco.sitedocaco.shared.storage.AbstractFileStorage;
import com.caco.sitedocaco.shared.storage.FileType;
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

import java.util.UUID;

/**
 * Guarda os arquivos no S3 do CACo. Selecionado por {@code app.storage.provider=s3}.
 * A chave do objeto é {@code <tipo>/<uuid>.<extensão>}; a URL devolvida é {@code app.storage.s3.public-url}
 * seguida da chave, e é por ela que o {@link #delete(String)} descobre o objeto.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3FileStorage extends AbstractFileStorage {

    /** Os nomes são UUIDs e nunca são reescritos; navegadores e CDN podem guardar para sempre. */
    static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

    private final S3Client s3;
    private final String bucket;
    private final String publicPrefix;

    public S3FileStorage(S3Client s3, S3Properties properties) {
        this.s3 = s3;
        this.bucket = properties.bucket();
        this.publicPrefix = stripTrailingSlashes(properties.publicUrl()) + "/";
    }

    @Override
    protected StoredFile upload(UploadRequest request, FileType type) throws StorageException {

        // O nome original não é usado na chave; a extensão vem do conteúdo.
        String key = request.kind().code() + "/" + UUID.randomUUID() + type.extension();
        try {
            s3.putObject(PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(type.contentType())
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
}
