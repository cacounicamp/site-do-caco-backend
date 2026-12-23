package com.caco.sitedocaco.infrastructure.storage.s3;

import com.caco.sitedocaco.shared.storage.StoredFile;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.kind.DocumentKind;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class S3FileStorageTest {

    private static final String PUBLIC_URL = "https://caco.exemplo/arquivos";

    private S3Client s3;
    private S3FileStorage storage;

    @BeforeEach
    void setUp() {
        s3 = mock(S3Client.class);
        // A barra final do endereço público é ignorada
        storage = new S3FileStorage(s3, new S3Properties("http://garage:3900", "garage", "publico", "k", "s", PUBLIC_URL + "/", "uploads", null));
    }

    private static UploadRequest png(String filename) {
        return new UploadRequest(ImageKind.FREE, pngBytes(), filename, "image/png");
    }

    private static byte[] bigPhotoBytes() {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(com.caco.sitedocaco.shared.storage.image.ImageNormalizerTest.photo(3000, 3000), "jpg", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] pngBytes() {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void enviaParaOBucketEDevolveAUrlPublica() {
        StoredFile stored = storage.store(png("Foto Bonita.PNG"));

        ArgumentCaptor<PutObjectRequest> put = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(put.capture(), any(RequestBody.class));
        assertThat(put.getValue().bucket()).isEqualTo("publico");
        assertThat(put.getValue().contentType()).isEqualTo("image/png");
        assertThat(put.getValue().cacheControl()).contains("immutable");
        assertThat(put.getValue().key()).matches(ImageKind.FREE.code() + "/[0-9a-f-]{36}\\.png");
        assertThat(stored.url()).isEqualTo(PUBLIC_URL + "/" + put.getValue().key());
        assertThat(stored.sizeBytes()).isEqualTo(pngBytes().length);
    }

    @Test
    void imagemGrandeDemaisEhComprimidaAntesDeIrParaOS3() {
        UploadRequest big = new UploadRequest(ImageKind.PROFILE_AVATAR, bigPhotoBytes(), "foto.jpg", "image/jpeg");

        StoredFile stored = storage.store(big);

        ArgumentCaptor<PutObjectRequest> put = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> body = ArgumentCaptor.forClass(RequestBody.class);
        verify(s3).putObject(put.capture(), body.capture());
        assertThat(put.getValue().key()).endsWith(".jpg");
        assertThat(put.getValue().contentType()).isEqualTo("image/jpeg");
        assertThat(put.getValue().key()).startsWith(ImageKind.PROFILE_AVATAR.code() + "/");
        assertThat(stored.sizeBytes()).isLessThanOrEqualTo(ImageKind.PROFILE_AVATAR.maxSizeBytes());
        assertThat(stored.sizeBytes()).isLessThan(big.sizeBytes());
    }

    @Test
    void naoUsaONomeOriginalNaChave() {
        storage.store(png("../../etc/passwd.png"));

        ArgumentCaptor<PutObjectRequest> put = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(put.capture(), any(RequestBody.class));
        assertThat(put.getValue().key()).doesNotContain("passwd").doesNotContain("..");
    }

    /** Um PDF pode carregar HTML no meio; servido como text/html, rodaria scripts no domínio do site. */
    @Test
    void tipoVemDoConteudoENaoDoQueOClienteInforma() {
        byte[] content = "%PDF-1.4 <script>alert(1)</script>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        storage.store(new UploadRequest(DocumentKind.EXAM_PDF, content, "prova.pdf", "text/html"));
        storage.store(new UploadRequest(ImageKind.FREE, pngBytes(), "foto.html", "image/svg+xml"));

        ArgumentCaptor<PutObjectRequest> put = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3, times(2)).putObject(put.capture(), any(RequestBody.class));
        assertThat(put.getAllValues()).extracting(PutObjectRequest::contentType).containsExactly("application/pdf", "image/png");
        assertThat(put.getAllValues().get(0).key()).endsWith(".pdf");
        assertThat(put.getAllValues().get(1).key()).endsWith(".png");
    }

    @Test
    void falhaDoS3ViraStorageException() {
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(SdkClientException.create("sem conexão"));

        assertThatThrownBy(() -> storage.store(png("a.png")))
                .hasMessageContaining("S3");
    }

    @Test
    void apagaPelaChaveDaUrlPublica() {
        storage.delete(PUBLIC_URL + "/" + ImageKind.FREE.code() + "/abc.png");

        ArgumentCaptor<DeleteObjectRequest> delete = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3).deleteObject(delete.capture());
        assertThat(delete.getValue().bucket()).isEqualTo("publico");
        assertThat(delete.getValue().key()).isEqualTo(ImageKind.FREE.code() + "/abc.png");
    }

    @Test
    void ignoraUrlsQueNaoSaoDoS3() {
        storage.delete("https://i.ibb.co/abc/foto.png");
        storage.delete(PUBLIC_URL + "/");
        storage.delete(null);

        verify(s3, never()).deleteObject(any(DeleteObjectRequest.class));
    }
}
