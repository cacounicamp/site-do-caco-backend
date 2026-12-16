package com.caco.sitedocaco.shared.storage;

/**
 * Passos comuns a todo provider: primeiro o tipo do arquivo o adapta (por exemplo, comprime uma imagem grande
 * demais), depois valida; só então o provider grava. O {@link StoredFile} devolvido descreve o arquivo final.
 */
public abstract class AbstractFileStorage implements FileStorage {

    @Override
    public final StoredFile store(UploadRequest request) throws StorageException {
        UploadRequest prepared = request.kind().prepare(request);
        prepared.kind().validate(prepared);
        return upload(prepared);
    }

    /** Grava um arquivo já adaptado e validado. */
    protected abstract StoredFile upload(UploadRequest request) throws StorageException;
}
