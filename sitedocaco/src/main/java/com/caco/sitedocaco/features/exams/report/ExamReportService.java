package com.caco.sitedocaco.features.exams.report;

import com.caco.sitedocaco.features.exams.dto.request.SubmitExamReportDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamReportDTO;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamReport;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Kind;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Status;
import com.caco.sitedocaco.features.exams.repository.ExamReportRepository;
import com.caco.sitedocaco.features.exams.service.ExamService;
import com.caco.sitedocaco.features.exams.service.ExamTypeService;
import com.caco.sitedocaco.features.exams.service.ProfessorService;
import com.caco.sitedocaco.features.exams.service.SubjectService;
import com.caco.sitedocaco.features.exams.submission.ExamChoices;
import com.caco.sitedocaco.features.exams.submission.ExamSubmissionService;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** O lado de estudantes: denunciar uma prova, acompanhar as próprias denúncias e retirar uma ainda aberta. */
@Service
@RequiredArgsConstructor
public class ExamReportService {

    private static final int MIN_EXPLANATION = 20;

    private final ExamReportRepository reports;
    private final ExamService exams;
    private final SubjectService subjects;
    private final ProfessorService professors;
    private final ExamTypeService types;
    private final ExamChoices choices;
    private final ExamReportViews views;

    @Value("${app.exams.reports.max-per-day:10}")
    private int maxPerDay;

    @Transactional
    public ExamReportDTO submit(User user, SubmitExamReportDTO dto) {
        Exam exam = exams.getExamById(dto.examId());
        String explanation = ExamSubmissionService.clean(dto.explanation());
        if (explanation == null || explanation.length() < MIN_EXPLANATION) {
            throw new BusinessRuleException("Explique o problema com pelo menos " + MIN_EXPLANATION + " caracteres.");
        }
        if (reports.countByReporterIdAndCreatedAtAfter(user.getId(), LocalDate.now().atStartOfDay()) >= maxPerDay) {
            throw new BusinessRuleException("Você atingiu o limite de " + maxPerDay + " denúncias por dia. Volte amanhã.");
        }
        if (reports.existsByReporterIdAndExamIdAndKindAndStatus(user.getId(), exam.getId(), dto.kind(), Status.OPEN)) {
            throw new BusinessRuleException("Você já tem uma denúncia desse tipo aberta para esta prova.");
        }

        ExamReport report = new ExamReport();
        report.setExamId(exam.getId());
        report.setExamTitle(ExamReportViews.title(exam));
        report.setReporter(user);
        report.setKind(dto.kind());
        report.setExplanation(explanation);
        if (dto.kind() == Kind.REMOVAL) {
            describeRemoval(report, dto);
        } else {
            describeCorrection(report, dto);
        }
        return views.describe(reports.save(report), choices.catalog(), false);
    }

    @Transactional(readOnly = true)
    public List<ExamReportDTO> mine(User user) {
        ExamChoices.Catalog catalog = choices.catalog();
        return reports.findByReporterIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(report -> views.describe(report, catalog, false))
                .toList();
    }

    @Transactional
    public void withdraw(User user, UUID reportId) {
        ExamReport report = reports.findById(reportId)
                .filter(found -> found.getReporter().getId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Denúncia não encontrada"));
        if (report.getStatus() != Status.OPEN) {
            throw new BusinessRuleException("Esta denúncia já foi analisada.");
        }
        reports.delete(report);
    }

    private void describeRemoval(ExamReport report, SubmitExamReportDTO dto) {
        if (dto.reason() == null) {
            throw new BusinessRuleException("Escolha o motivo do pedido de remoção.");
        }
        if (suggestsAnything(dto)) {
            throw new BusinessRuleException("Pedidos de remoção não levam sugestões de correção.");
        }
        report.setReason(dto.reason());
    }

    private void describeCorrection(ExamReport report, SubmitExamReportDTO dto) {
        if (dto.reason() != null) {
            throw new BusinessRuleException("O motivo só vale para pedidos de remoção.");
        }

        String code = ExamSubmissionService.clean(dto.subjectCode());
        String newCode = ExamSubmissionService.clean(dto.newSubjectCode());
        String newSubject = ExamSubmissionService.clean(dto.newSubjectName());
        if (code != null && (newCode != null || newSubject != null)) {
            throw new BusinessRuleException("Escolha uma disciplina existente ou sugira uma nova, não as duas.");
        }
        if ((newCode == null) != (newSubject == null)) {
            throw new BusinessRuleException("Uma nova disciplina precisa de código e de nome.");
        }
        if (code != null) report.setSubjectCode(subjects.getSubjectByCode(code).getSubjectCode());
        report.setNewSubjectCode(newCode == null ? null : newCode.toUpperCase());
        report.setNewSubjectName(newSubject);

        String newType = ExamSubmissionService.clean(dto.newTypeName());
        if (dto.typeId() != null && newType != null) {
            throw new BusinessRuleException("Escolha um tipo existente ou sugira um novo, não os dois.");
        }
        if (dto.typeId() != null) report.setTypeId(types.getType(dto.typeId()).getId());
        report.setNewTypeName(newType);

        String newProfessor = ExamSubmissionService.clean(dto.newProfessorName());
        boolean noProfessor = Boolean.TRUE.equals(dto.noProfessor());
        if ((dto.professorId() != null ? 1 : 0) + (newProfessor != null ? 1 : 0) + (noProfessor ? 1 : 0) > 1) {
            throw new BusinessRuleException("Sobre o professorie, escolha só uma opção: um existente, um novo ou nenhum.");
        }
        if (dto.professorId() != null) report.setProfessorId(professors.getProfessorById(dto.professorId()).getId());
        report.setNewProfessorName(newProfessor);
        report.setNoProfessor(noProfessor);

        boolean noYear = Boolean.TRUE.equals(dto.noYear());
        if (dto.year() != null && noYear) {
            throw new BusinessRuleException("Informe o ano ou marque que a prova não tem ano, não os dois.");
        }
        ExamSubmissionService.checkYear(dto.year());
        report.setYear(dto.year());
        report.setNoYear(noYear);

        if (report.getSubjectCode() == null && newCode == null && report.getTypeId() == null && newType == null
                && report.getProfessorId() == null && newProfessor == null && !noProfessor
                && dto.year() == null && !noYear) {
            throw new BusinessRuleException("Informe o que deveria ser diferente na classificação da prova.");
        }
    }

    private static boolean suggestsAnything(SubmitExamReportDTO dto) {
        return ExamSubmissionService.clean(dto.subjectCode()) != null || ExamSubmissionService.clean(dto.newSubjectCode()) != null
                || ExamSubmissionService.clean(dto.newSubjectName()) != null || dto.professorId() != null
                || ExamSubmissionService.clean(dto.newProfessorName()) != null || Boolean.TRUE.equals(dto.noProfessor())
                || dto.typeId() != null || ExamSubmissionService.clean(dto.newTypeName()) != null
                || dto.year() != null || Boolean.TRUE.equals(dto.noYear());
    }
}
