package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.features.exams.dto.request.SubmitExamDTO;
import com.caco.sitedocaco.features.exams.entity.ExamSubmission;
import com.caco.sitedocaco.features.exams.entity.ExamSubmissionQuota;
import com.caco.sitedocaco.features.exams.repository.BlockedFileRepository;
import com.caco.sitedocaco.features.exams.repository.ExamSubmissionQuotaRepository;
import com.caco.sitedocaco.features.exams.repository.ExamSubmissionRepository;
import com.caco.sitedocaco.features.exams.service.ExamTypeService;
import com.caco.sitedocaco.features.exams.service.ProfessorService;
import com.caco.sitedocaco.features.exams.service.SubjectService;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.storage.staging.PrivateStorage;
import com.caco.sitedocaco.shared.storage.StoredFiles;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/** O lado de estudantes. Recebe quem enviou só para contar o limite diário; o envio não guarda essa informação. */
@Service
@RequiredArgsConstructor
public class ExamSubmissionService {

    private static final int MIN_YEAR = 1970;

    private final ExamSubmissionRepository submissions;
    private final ExamSubmissionQuotaRepository quotas;
    private final BlockedFileRepository blockedFiles;
    private final SubjectService subjects;
    private final ProfessorService professors;
    private final ExamTypeService types;
    private final ExamSubmissionFiles files;
    private final StoredFiles storedFiles;
    private final TransactionTemplate transaction;

    @Value("${app.exams.submissions.max-per-day:5}")
    private int maxPerDay;

    @Value("${app.exams.submissions.max-pending:200}")
    private int maxPending;

    // Sem @Transactional: tratar o arquivo é demorado e não deve segurar uma conexão do banco.
    public void submit(UUID userId, SubmitExamDTO dto) throws IOException {
        ExamSubmission submission = describe(dto);
        PrivateStorage storage = files.storage();
        if (submissions.count() >= maxPending) {
            throw new BusinessRuleException("A fila de moderação está cheia. Tente novamente daqui a alguns dias.");
        }
        String quota = reserve(userId);
        String key = null;
        try {
            byte[] pdf = ExamPdf.from(dto.files());
            submission.setFileHash(hash(dto.files()));
            if (blockedFiles.existsById(submission.getFileHash())) {
                throw new BusinessRuleException("Este arquivo já foi removido do banco de provas e não pode ser enviado de novo.");
            }
            key = files.put(storage, pdf);
            submission.setFileKey(key);
            submissions.save(submission);
        } catch (RuntimeException | IOException e) {
            storedFiles.deletePrivateNow(key);
            release(quota);
            throw e;
        }
    }

    /** Valida as escolhas e monta o envio, ainda sem arquivo. */
    private ExamSubmission describe(SubmitExamDTO dto) {
        ExamSubmission submission = new ExamSubmission();

        String code = clean(dto.subjectCode());
        String newCode = clean(dto.newSubjectCode());
        String newSubject = clean(dto.newSubjectName());
        if ((code == null) == (newCode == null && newSubject == null) || (newCode == null) != (newSubject == null)) {
            throw new BusinessRuleException("Escolha uma disciplina, ou informe o código e o nome da nova.");
        }
        if (code != null) submission.setSubjectCode(subjects.getSubjectByCode(code).getSubjectCode());
        submission.setNewSubjectCode(newCode == null ? null : newCode.toUpperCase());
        submission.setNewSubjectName(newSubject);

        String newType = clean(dto.newTypeName());
        if ((dto.typeId() == null) == (newType == null)) {
            throw new BusinessRuleException("Escolha um tipo de prova, ou sugira um novo.");
        }
        if (dto.typeId() != null) submission.setTypeId(types.getType(dto.typeId()).getId());
        submission.setNewTypeName(newType);

        String newProfessor = clean(dto.newProfessorName());
        if (dto.professorId() != null && newProfessor != null) {
            throw new BusinessRuleException("Escolha um professorie ou sugira um novo, não os dois.");
        }
        if (dto.professorId() != null) submission.setProfessorId(professors.getProfessorById(dto.professorId()).getId());
        submission.setNewProfessorName(newProfessor);

        checkYear(dto.year());
        submission.setYear(dto.year());
        submission.setNote(clean(dto.note()));
        submission.setSubmittedOn(LocalDate.now());
        return submission;
    }

    public static void checkYear(@Nullable Integer year) {
        if (year != null && (year < MIN_YEAR || year > LocalDate.now().getYear())) {
            throw new BusinessRuleException("Ano inválido. Se não souber, deixe em branco.");
        }
    }

    public static @Nullable String clean(@Nullable String text) {
        if (text == null) return null;
        String cleaned = text.strip().replaceAll("\\s+", " ");
        return cleaned.isEmpty() ? null : cleaned;
    }

    // synchronized: o backend roda numa instância só, e assim dois envios simultâneos não furam o limite.
    private synchronized String reserve(UUID userId) {
        LocalDate today = LocalDate.now();
        String id = userId + ":" + today;
        return transaction.execute(status -> {
            quotas.deleteBefore(today);
            ExamSubmissionQuota quota = quotas.findById(id).orElseGet(() -> {
                ExamSubmissionQuota created = new ExamSubmissionQuota();
                created.setId(id);
                created.setDay(today);
                return created;
            });
            if (quota.getCount() >= maxPerDay) {
                throw new BusinessRuleException("Você atingiu o limite de " + maxPerDay + " provas por dia. Volte amanhã.");
            }
            quota.setCount(quota.getCount() + 1);
            quotas.save(quota);
            return id;
        });
    }

    private synchronized void release(String quotaId) {
        transaction.executeWithoutResult(status -> quotas.findById(quotaId).ifPresent(quota -> {
            quota.setCount(Math.max(0, quota.getCount() - 1));
            quotas.save(quota);
        }));
    }

    private static String hash(List<MultipartFile> uploaded) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (MultipartFile file : uploaded) {
                digest.update(file.getBytes());
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
