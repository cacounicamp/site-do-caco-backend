package com.caco.sitedocaco.features.exams.report;

import com.caco.sitedocaco.features.exams.dto.request.ApplyExamCorrectionDTO;
import com.caco.sitedocaco.features.exams.dto.request.ExamClassificationDTO;
import com.caco.sitedocaco.features.exams.dto.request.RemoveExamDTO;
import com.caco.sitedocaco.features.exams.dto.request.UpdateExamDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamReportDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamReportGroupDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamReportGroupDTO.ExamInfo;
import com.caco.sitedocaco.features.exams.entity.BlockedFile;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamReport;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Kind;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Status;
import com.caco.sitedocaco.features.exams.repository.BlockedFileRepository;
import com.caco.sitedocaco.features.exams.repository.ExamReportRepository;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.service.ExamCleanup;
import com.caco.sitedocaco.features.exams.service.ExamService;
import com.caco.sitedocaco.features.exams.submission.ExamChoices;
import com.caco.sitedocaco.features.exams.submission.ExamClassifications;
import com.caco.sitedocaco.features.exams.submission.ExamSubmissionService;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** O lado de admins: a fila de denúncias agrupada por prova, a correção, a remoção e a recusa. */
@Service
@RequiredArgsConstructor
public class ExamReportModerationService {

    private final ExamReportRepository reports;
    private final ExamRepository exams;
    private final ExamService examService;
    private final ExamClassifications classifications;
    private final ExamCleanup cleanup;
    private final BlockedFileRepository blockedFiles;
    private final ExamChoices choices;
    private final ExamReportViews views;

    /** As provas com denúncias abertas, a de denúncia mais antiga primeiro. */
    @Transactional(readOnly = true)
    public Page<ExamReportGroupDTO> pending(int page, int size) {
        Page<UUID> examIds = reports.examsWithReports(Status.OPEN, PageRequest.of(page, size));
        Map<UUID, List<ExamReport>> byExam = reports
                .findByExamIdInAndStatusOrderByCreatedAt(examIds.getContent(), Status.OPEN).stream()
                .collect(Collectors.groupingBy(ExamReport::getExamId));
        Map<UUID, Exam> found = exams.findAllById(examIds.getContent()).stream()
                .collect(Collectors.toMap(Exam::getId, Function.identity()));
        ExamChoices.Catalog catalog = choices.catalog();

        List<ExamReportGroupDTO> groups = examIds.getContent().stream()
                .map(id -> new ExamReportGroupDTO(id, info(found.get(id)),
                        byExam.get(id).stream().map(report -> views.describe(report, catalog, true)).toList()))
                .toList();
        return new PageImpl<>(groups, examIds.getPageable(), examIds.getTotalElements());
    }

    /**
     * Corrige a classificação da prova com os valores finais definidos por admins, criando o que for novo, e dá por resolvidas as
     * denúncias de correção abertas dela. Pedidos de remoção continuam abertos.
     */
    @Transactional
    public Exam applyCorrection(UUID examId, ApplyExamCorrectionDTO dto) {
        Exam exam = examService.getExamById(examId);
        ExamClassificationDTO c = dto.classification();
        String subjectCode = classifications.resolveSubject(c);
        UUID typeId = classifications.resolveType(c);
        UUID professorId = classifications.resolveProfessor(c);
        ExamSubmissionService.checkYear(c.year());

        Exam updated = examService.updateExam(exam.getId(), new UpdateExamDTO(
                subjectCode, professorId, professorId == null, c.year(), c.year() == null, typeId, null));

        String response = answer(dto.response(), "Correção aplicada.");
        reports.findByExamIdAndStatus(examId, Status.OPEN).stream()
                .filter(report -> report.getKind() == Kind.CORRECTION)
                .forEach(report -> close(report, Status.RESOLVED, response));
        return updated;
    }

    /** Apaga a prova e o arquivo, e dá por resolvidas todas as denúncias abertas dela. */
    @Transactional
    public void remove(UUID examId, RemoveExamDTO dto) {
        Exam exam = examService.getExamById(examId);
        if (dto != null && Boolean.TRUE.equals(dto.blockFile()) && exam.getFileHash() != null
                && !blockedFiles.existsById(exam.getFileHash())) {
            BlockedFile blocked = new BlockedFile();
            blocked.setHash(exam.getFileHash());
            blockedFiles.save(blocked);
        }
        cleanup.close(examId, answer(dto == null ? null : dto.response(), ExamCleanup.REMOVED_RESPONSE));
        examService.deleteExam(examId);
    }

    @Transactional
    public ExamReportDTO dismiss(UUID reportId, String response) {
        ExamReport report = reports.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Denúncia não encontrada"));
        if (report.getStatus() != Status.OPEN) {
            throw new BusinessRuleException("Esta denúncia já foi analisada.");
        }
        close(report, Status.DISMISSED, response.strip());
        return views.describe(report, choices.catalog(), true);
    }

    private static void close(ExamReport report, Status status, String response) {
        report.setStatus(status);
        report.setResponse(response);
        report.setResolvedAt(LocalDateTime.now());
    }

    private static String answer(String given, String fallback) {
        String cleaned = ExamSubmissionService.clean(given);
        return cleaned == null ? fallback : cleaned;
    }

    private static ExamInfo info(Exam exam) {
        if (exam == null) return null;
        return new ExamInfo(exam.getId(), ExamReportViews.title(exam), exam.getFileUrl(),
                exam.getSubject().getSubjectCode(), exam.getSubject().getName(),
                exam.getProfessor() == null ? null : exam.getProfessor().getId(),
                exam.getProfessor() == null ? null : exam.getProfessor().getName(),
                exam.getType().getId(), exam.getType().getName(), exam.getYear());
    }
}
