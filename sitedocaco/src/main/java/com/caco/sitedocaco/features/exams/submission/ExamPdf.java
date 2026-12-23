package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.image.ImageNormalizer;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.util.*;
import java.util.concurrent.Semaphore;

/**
 * Transforma o que a pessoa enviou num PDF sem nada que o identifique nos metadados. Não enxerga o que está
 * <i>escrito</i> nas páginas (nome, RA): isso fica para a moderação.
 */
final class ExamPdf {

    static final int MAX_PHOTOS = 10;
    private static final int MAX_PAGES = 60;
    private static final int PHOTO_SIDE = 2400; // lê bem impresso em A4 sem virar um arquivo enorme

    /** Cada PDF aberto ocupa bastante memória. */
    private static final Semaphore SLOTS = new Semaphore(2);

    private static final List<COSName> PERSONAL_KEYS = List.of(
            COSName.METADATA, COSName.getPDFName("PieceInfo"), COSName.getPDFName("LastModified"));
    private static final List<COSName> CATALOG_KEYS = List.of(
            COSName.getPDFName("Names"), COSName.getPDFName("OpenAction"), COSName.getPDFName("AA"),
            COSName.getPDFName("AcroForm"), COSName.getPDFName("Outlines"));
    private static final List<COSName> ANNOTATION_KEYS = List.of(
            COSName.T, COSName.getPDFName("CreationDate"), COSName.M, COSName.getPDFName("NM"),
            COSName.getPDFName("Popup"), COSName.A, COSName.getPDFName("AA"));
    private static final Set<String> DROPPED_ANNOTATIONS = Set.of("FileAttachment", "Popup", "Widget");

    private ExamPdf() {
    }

    static byte[] from(List<MultipartFile> files) throws IOException {
        if (files == null || files.isEmpty() || files.stream().allMatch(MultipartFile::isEmpty)) {
            throw new BusinessRuleException("Envie o PDF da prova ou as fotos das páginas.");
        }
        SLOTS.acquireUninterruptibly();
        try {
            byte[] first = files.getFirst().getBytes();
            if (isPdf(first)) {
                if (files.size() > 1) throw new BusinessRuleException("Envie um único PDF, ou só fotos.");
                return clean(first);
            }
            if (files.size() > MAX_PHOTOS) {
                throw new BusinessRuleException("Envie no máximo " + MAX_PHOTOS + " fotos; para mais páginas, envie um PDF.");
            }
            return fromPhotos(files);
        } finally {
            SLOTS.release();
        }
    }

    private static boolean isPdf(byte[] content) {
        return content.length > 5 && content[0] == '%' && content[1] == 'P' && content[2] == 'D' && content[3] == 'F'
                && content[4] == '-';
    }

    private static byte[] fromPhotos(List<MultipartFile> files) throws IOException {
        try (PDDocument document = new PDDocument()) {
            for (MultipartFile file : files) {
                // sanitize aplica a rotação do celular e descarta o EXIF; a redução sempre reencoda.
                UploadRequest photo = ImageNormalizer.sanitize(ImageKind.GALLERY_ITEM, UploadRequest.of(file, ImageKind.GALLERY_ITEM));
                UploadRequest page = ImageNormalizer.thumbnail(photo, PHOTO_SIDE);
                // Só passe ao JPEGFactory imagem já reprocessada: com EXIF, o PDFBox muda o ImageIO.useCache global,
                // e a partir daí o Thumbnailator deixa de girar as fotos de celular no servidor inteiro.
                PDImageXObject image = "image/jpeg".equals(page.contentType())
                        ? JPEGFactory.createFromByteArray(document, page.content())
                        : PDImageXObject.createFromByteArray(document, page.content(), "pagina");

                float width = PDRectangle.A4.getWidth();
                float height = width * image.getHeight() / image.getWidth();
                PDPage pdfPage = new PDPage(new PDRectangle(width, height));
                document.addPage(pdfPage);
                try (PDPageContentStream content = new PDPageContentStream(document, pdfPage)) {
                    content.drawImage(image, 0, 0, width, height);
                }
            }
            return save(document);
        }
    }

    private static byte[] clean(byte[] content) {
        try (PDDocument document = Loader.loadPDF(content)) {
            if (document.getNumberOfPages() == 0 || document.getNumberOfPages() > MAX_PAGES) {
                throw new BusinessRuleException("O PDF precisa ter entre 1 e " + MAX_PAGES + " páginas.");
            }
            if (document.isEncrypted()) document.setAllSecurityToBeRemoved(true);

            document.setDocumentInformation(new PDDocumentInformation());
            COSDictionary catalog = document.getDocumentCatalog().getCOSObject();
            CATALOG_KEYS.forEach(catalog::removeItem);
            for (PDPage page : document.getPages()) {
                cleanAnnotations(page.getCOSObject());
            }
            scrub(catalog);
            document.getDocument().getTrailer().removeItem(COSName.ID);
            return save(document);
        } catch (InvalidPasswordException e) {
            throw new BusinessRuleException("O PDF é protegido por senha. Envie uma cópia sem senha.");
        } catch (IOException e) {
            throw new BusinessRuleException("Não foi possível ler o PDF. Ele pode estar corrompido.");
        }
    }

    /** Comentários e marcações continuam, mas sem autor, datas nem ações; anexos e campos de formulário saem. */
    private static void cleanAnnotations(COSDictionary page) {
        if (!(page.getDictionaryObject(COSName.ANNOTS) instanceof COSArray annotations)) return;
        for (int i = annotations.size() - 1; i >= 0; i--) {
            if (!(annotations.getObject(i) instanceof COSDictionary annotation)
                    || DROPPED_ANNOTATIONS.contains(annotation.getNameAsString(COSName.SUBTYPE))) {
                annotations.remove(i);
            } else {
                ANNOTATION_KEYS.forEach(annotation::removeItem);
            }
        }
    }

    /** Percorre tudo o que o documento alcança, tirando metadados, inclusive o EXIF de fotos embutidas. */
    private static void scrub(COSBase root) throws IOException {
        Deque<COSBase> pending = new ArrayDeque<>(List.of(root));
        Set<COSBase> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        while (!pending.isEmpty()) {
            COSBase current = pending.pop();
            if (current instanceof COSObject reference) current = reference.getObject();
            if (current == null || !seen.add(current)) continue;

            if (current instanceof COSDictionary dictionary) {
                PERSONAL_KEYS.forEach(dictionary::removeItem);
                if (current instanceof COSStream stream && COSName.DCT_DECODE.equals(stream.getDictionaryObject(COSName.FILTER))) {
                    stripJpegMetadata(stream);
                }
                dictionary.getValues().forEach(value -> { if (value != null) pending.push(value); });
            } else if (current instanceof COSArray array) {
                array.forEach(value -> { if (value != null) pending.push(value); });
            }
        }
    }

    private static void stripJpegMetadata(COSStream stream) throws IOException {
        byte[] jpeg;
        try (InputStream raw = stream.createRawInputStream()) {
            jpeg = raw.readAllBytes();
        }
        byte[] stripped = withoutMetadataSegments(jpeg);
        if (stripped.length == jpeg.length) return;
        try (OutputStream raw = stream.createRawOutputStream()) {
            raw.write(stripped);
        }
    }

    /** Remove os segmentos APP1 (EXIF, XMP), APP13 (IPTC) e COM de um JPEG, sem recomprimir. */
    static byte[] withoutMetadataSegments(byte[] jpeg) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(jpeg.length);
        if (jpeg.length < 4 || (jpeg[0] & 0xFF) != 0xFF || (jpeg[1] & 0xFF) != 0xD8) return jpeg;
        out.write(jpeg, 0, 2);
        int at = 2;
        while (at + 4 <= jpeg.length && (jpeg[at] & 0xFF) == 0xFF) {
            int marker = jpeg[at + 1] & 0xFF;
            if (marker == 0xDA) break; // começam os dados da imagem
            int end = at + 2 + ((jpeg[at + 2] & 0xFF) << 8 | (jpeg[at + 3] & 0xFF));
            if (end > jpeg.length) break;
            if (marker != 0xE1 && marker != 0xED && marker != 0xFE) out.write(jpeg, at, end - at);
            at = end;
        }
        out.write(jpeg, at, jpeg.length - at);
        return out.toByteArray();
    }

    private static byte[] save(PDDocument document) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        document.save(out); // reescreve o arquivo inteiro: versões antigas guardadas dentro do PDF não sobrevivem
        return out.toByteArray();
    }
}
