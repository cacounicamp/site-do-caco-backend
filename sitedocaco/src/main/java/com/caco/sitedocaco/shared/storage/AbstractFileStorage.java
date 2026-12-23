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
        return upload(prepared, FileType.of(prepared.content(), prepared.originalFilename()));
    }

    /**
     * Grava um arquivo já adaptado e validado.
     *
     * @param type o tipo verdadeiro do arquivo. Use este, e não o nome nem o tipo informados na requisição
     */
    protected abstract StoredFile upload(UploadRequest request, FileType type) throws StorageException;
}
