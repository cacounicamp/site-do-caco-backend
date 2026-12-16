package com.caco.sitedocaco.shared.storage.staging;

import java.util.Map;

/**
 * Para onde e como o navegador deve enviar um arquivo.
 *
 * @param headers cabeçalhos que a requisição precisa levar (o {@code Content-Length} o navegador põe sozinho)
 */
public record UploadTarget(String url, String method, Map<String, String> headers) {
}
