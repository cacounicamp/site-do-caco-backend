package com.caco.sitedocaco.shared.storage;

import com.caco.sitedocaco.shared.storage.kind.FileKind;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Mantém os arquivos de acordo com o banco: o que deixou de ser usado só é apagado depois do commit, e o que foi
 * enviado durante uma transação desfeita não fica para trás. Fora de uma transação, apaga na hora.
 *
 * <p>Falhar ao apagar nunca derruba a requisição: sobra um arquivo sem uso, e a falha vai para o log.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoredFiles {

    private final FileStorage fileStorage;
    private final ObjectProvider<PrivateStorage> privateStorage;

    /** Envia o arquivo e devolve a URL pública. Se a transação atual for desfeita, ele é apagado. */
    public String store(MultipartFile file, FileKind kind) throws IOException {
        String url = fileStorage.store(UploadRequest.of(file, kind)).url();
        deletePublicOnRollback(url);
        return url;
    }

    /** Envia o arquivo que toma o lugar de outro. O antigo só é apagado depois do commit, e só se o envio deu certo. */
    public String replace(@Nullable String oldUrl, MultipartFile file, FileKind kind) throws IOException {
        String url = store(file, kind);
        deletePublicAfterCommit(oldUrl);
        return url;
    }

    /** URLs que não são do nosso armazenamento (YouTube, foto do Google) são ignoradas. */
    public void deletePublicAfterCommit(@Nullable String url) {
        if (url != null) afterCommit(() -> deletePublicNow(url));
    }

    public void deletePrivateAfterCommit(@Nullable String key) {
        if (key != null) afterCommit(() -> deletePrivateNow(key));
    }

    /** Se a transação atual for desfeita, apaga o arquivo que acabou de ser publicado. */
    public void deletePublicOnRollback(String url) {
        onRollback(() -> deletePublicNow(url));
    }

    public void deletePrivateOnRollback(String key) {
        onRollback(() -> deletePrivateNow(key));
    }

    public void deletePrivateNow(@Nullable String key) {
        if (key == null) return;
        try {
            privateStorage.ifAvailable(storage -> storage.delete(key));
        } catch (RuntimeException e) {
            log.warn("Não foi possível apagar o arquivo privado {}", key, e);
        }
    }

    private void deletePublicNow(String url) {
        try {
            fileStorage.delete(url);
        } catch (RuntimeException e) {
            log.warn("Não foi possível apagar o arquivo público {}", url, e);
        }
    }

    private static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    private static void onRollback(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) action.run();
            }
        });
    }
}
