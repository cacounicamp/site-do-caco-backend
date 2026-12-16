package com.caco.sitedocaco.infrastructure.storage.s3;

import com.caco.sitedocaco.shared.storage.StorageException;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import com.caco.sitedocaco.shared.storage.staging.UploadTarget;
import jakarta.annotation.PreDestroy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.AbstractResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * Área privada num bucket separado ({@code app.storage.s3.private-bucket}). O envio direto usa uma URL pré-assinada
 * apontando para {@code app.storage.s3.public-endpoint}, que é o endereço da API S3 visto pelo navegador.
 */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3PrivateStorage implements PrivateStorage {

    private final S3Client s3;
    private final S3Properties properties;
    private final S3Presigner presigner; // null = envio direto não configurado

    public S3PrivateStorage(S3Client s3, S3Properties properties) {
        this.s3 = s3;
        this.properties = properties;
        String endpoint = properties.publicEndpoint();
        this.presigner = endpoint == null || endpoint.isBlank() ? null : S3Presigner.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(properties.region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.accessKey(), properties.secretKey())))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }

    @PreDestroy
    void close() {
        if (presigner != null) presigner.close();
    }

    @Override
    public void put(String key, Path file, String contentType) {
        try {
            s3.putObject(PutObjectRequest.builder().bucket(bucket()).key(key).contentType(contentType).build(),
                    RequestBody.fromFile(file));
        } catch (SdkException e) {
            throw new StorageException("Falha ao enviar o arquivo para o S3.", e);
        }
    }

    @Override
    public void downloadTo(String key, Path target) {
        try (InputStream in = s3.getObject(get(key))) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (SdkException | IOException e) {
            throw new StorageException("Falha ao baixar o arquivo do S3.", e);
        }
    }

    @Override
    public OptionalLong size(String key) {
        try {
            return OptionalLong.of(s3.headObject(HeadObjectRequest.builder().bucket(bucket()).key(key).build()).contentLength());
        } catch (NoSuchKeyException e) {
            return OptionalLong.empty();
        } catch (SdkException e) {
            throw new StorageException("Falha ao consultar o arquivo no S3.", e);
        }
    }

    @Override
    public Resource resource(String key) {
        long length = size(key).orElseThrow(() -> new StorageException("Arquivo não encontrado no S3."));
        return new AbstractResource() {
            @Override
            public String getDescription() {
                return "s3://" + bucket() + "/" + key;
            }

            @Override
            public boolean exists() {
                return true;
            }

            @Override
            public long contentLength() {
                return length;
            }

            @Override
            public String getFilename() {
                return key.substring(key.lastIndexOf('/') + 1);
            }

            @Override
            public InputStream getInputStream() {
                return s3.getObject(get(key));
            }
        };
    }

    @Override
    public void delete(String key) {
        try {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket()).key(key).build());
        } catch (SdkException e) {
            throw new StorageException("Falha ao remover o arquivo do S3.", e);
        }
    }

    @Override
    public String publish(String key, String publicKey, String contentType) {
        try {
            s3.copyObject(CopyObjectRequest.builder()
                    .sourceBucket(bucket()).sourceKey(key)
                    .destinationBucket(properties.bucket()).destinationKey(publicKey)
                    .metadataDirective(MetadataDirective.REPLACE)
                    .contentType(contentType)
                    .cacheControl(S3FileStorage.CACHE_CONTROL)
                    .build());
        } catch (SdkException e) {
            throw new StorageException("Falha ao publicar o arquivo no S3.", e);
        }
        return properties.publicUrl().replaceAll("/+$", "") + "/" + publicKey;
    }

    @Override
    public Optional<UploadTarget> directUpload(String key, String contentType, long sizeBytes, Duration validFor) {
        if (presigner == null) {
            return Optional.empty();
        }
        // Tipo e tamanho entram na assinatura: o S3 recusa um envio diferente do autorizado.
        String url = presigner.presignPutObject(PutObjectPresignRequest.builder()
                .signatureDuration(validFor)
                .putObjectRequest(PutObjectRequest.builder()
                        .bucket(bucket()).key(key).contentType(contentType).contentLength(sizeBytes).build())
                .build()).url().toString();
        return Optional.of(new UploadTarget(url, "PUT", Map.of("Content-Type", contentType)));
    }

    private String bucket() {
        return properties.privateBucket();
    }

    private GetObjectRequest get(String key) {
        return GetObjectRequest.builder().bucket(bucket()).key(key).build();
    }
}
