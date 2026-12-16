package com.caco.sitedocaco.shared.storage.kind;

import com.caco.sitedocaco.shared.storage.UploadRequest;

public sealed interface FileKind permits ImageKind, DocumentKind {

    String code();

    Category category();

    void validate(UploadRequest request);

    /**
     * Adapta o arquivo recebido para caber nas regras do tipo, antes de {@link #validate}. Por padrão não
     * altera nada; devolve a própria requisição quando não há o que ajustar.
     */
    default UploadRequest prepare(UploadRequest request) {
        return request;
    }

    enum Category {
        IMAGE,
        DOCUMENT,
        VIDEO,
        AUDIO,
        OTHER
    }
}
