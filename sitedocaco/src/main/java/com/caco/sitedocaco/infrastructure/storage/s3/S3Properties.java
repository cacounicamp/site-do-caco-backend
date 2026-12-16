package com.caco.sitedocaco.infrastructure.storage.s3;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

/**
 * Configuração {@code app.storage.s3.*}. Fora o {@code public-endpoint}, todos os campos são obrigatórios: com
 * {@code app.storage.provider=s3} a aplicação nem sobe se algum faltar (por exemplo, chaves vazias).
 *
 * @param endpoint  endereço da API S3, como visto pela aplicação (ex.: {@code http://garage:3900})
 * @param region    região configurada no servidor (no Garage, {@code garage})
 * @param bucket    bucket onde os arquivos são gravados
 * @param accessKey chave de acesso
 * @param secretKey chave secreta
 * @param publicUrl endereço público do bucket, usado nas URLs devolvidas ao site (ex.: {@code https://caco.ic.unicamp.br/arquivos})
 * @param privateBucket  bucket sem acesso público, para envios que esperam moderação
 * @param publicEndpoint endereço da API S3 visto pelo navegador, para o envio direto de vídeos. Opcional: sem ele,
 *                       o envio de vídeos fica desligado
 */
@Validated
@ConfigurationProperties("app.storage.s3")
public record S3Properties(
        @NotBlank String endpoint,
        @NotBlank String region,
        @NotBlank String bucket,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        @NotBlank String publicUrl,
        @NotBlank String privateBucket,
        String publicEndpoint
) {

    @Configuration
    @ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
    @EnableConfigurationProperties(S3Properties.class)
    static class Registration {
    }
}
