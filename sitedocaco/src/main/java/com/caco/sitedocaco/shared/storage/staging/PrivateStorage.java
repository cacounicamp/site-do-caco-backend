package com.caco.sitedocaco.shared.storage.staging;

import org.springframework.core.io.Resource;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * Área de arquivos que <b>não</b> são públicos, para o que ainda espera moderação. Ao ser aprovado, o arquivo é
 * copiado para o armazenamento público com {@link #publish}. Todos os métodos lançam
 * {@link com.caco.sitedocaco.shared.storage.StorageException} se o armazenamento falhar.
 */
public interface PrivateStorage {

    void put(String key, Path file, String contentType);

    void downloadTo(String key, Path target);

    /** Tamanho do arquivo, ou vazio se ele não existe. */
    OptionalLong size(String key);

    /** Conteúdo do arquivo, para servir uma prévia. */
    Resource resource(String key);

    /** Apagar uma chave que não existe não é erro. */
    void delete(String key);

    /**
     * Copia o arquivo para o armazenamento público. O original continua aqui até ser apagado.
     *
     * @return a URL pública, que {@link com.caco.sitedocaco.shared.storage.FileStorage#delete} sabe apagar
     */
    String publish(String key, String publicKey, String contentType);

    /**
     * Endereço temporário para o navegador enviar o arquivo direto, por {@code PUT}. Vazio se o envio direto
     * não está configurado.
     */
    Optional<UploadTarget> directUpload(String key, String contentType, long sizeBytes, Duration validFor);
}
