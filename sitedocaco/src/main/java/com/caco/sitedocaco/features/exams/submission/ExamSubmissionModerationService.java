package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.features.exams.dto.request.CreateExamDTO;
import com.caco.sitedocaco.features.exams.dto.request.ExamClassificationDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO.Choice;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO.Duplicates;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamSubmission;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.repository.ExamSubmissionRepository;
import com.caco.sitedocaco.features.exams.service.ExamService;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import com.caco.sitedocaco.shared.storage.StoredFiles;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** O lado de admins: a fila, a troca do arquivo, a aprovação e a recusa. */
@Service
@RequiredArgsConstructor
public class ExamSubmissionModerationService {

    private final ExamSubmissionRepository submissions;
    private final ExamRepository exams;
    private final ExamService examService;
    private final ExamChoices choices;
    private final ExamClassifications classifications;
    private final ExamSubmissionFiles files;
    private final StoredFiles storedFiles;

    /** Os mais antigos primeiro. */
    @Transactional(readOnly = true)
    public Page<ExamSubmissionDTO> pending(int page, int size) {
        Page<ExamSubmission> found = submissions.findAll(PageRequest.of(page, size, Sort.by("submittedOn", "id")));
        ExamChoices.Catalog catalog = choices.catalog();
        return new PageImpl<>(found.stream().map(submission -> describe(submission, catalog)).toList(),
                found.getPageable(), found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ExamSubmissionDTO get(UUID id) {
        return describe(find(id), choices.catalog());
    }

    /** Para admins trocarem o arquivo por uma versão tarjada ou melhorada. */
    @Transactional
    public ExamSubmissionDTO replaceFile(UUID id, List<MultipartFile> uploaded) throws IOException {
        ExamSubmission submission = find(id);
        String old = submission.getFileKey();
        String key = files.put(files.storage(), ExamPdf.from(uploaded));
        storedFiles.deletePrivateOnRollback(key);
        submission.setFileKey(key);
        storedFiles.deletePrivateAfterCommit(old);
        return describe(submission, choices.catalog());
    }

    /** Cria o que for novo, publica o arquivo e cria a prova: ou tudo, ou nada. */
    @Transactional
    public Exam approve(UUID id, ExamClassificationDTO dto) {
        ExamSubmission submission = find(id);
        String key = submission.getFileKey();
        String hash = submission.getFileHash();
        if (submissions.claim(id) == 0) throw notFound();

        String subjectCode = classifications.resolveSubject(dto);
        UUID typeId = classifications.resolveType(dto);
        UUID professorId = classifications.resolveProfessor(dto);
        ExamSubmissionService.checkYear(dto.year());

        Exam exam = examService.createExam(
                new CreateExamDTO(subjectCode, professorId, dto.year(), typeId, files.publish(key)));
        exam.setFileHash(hash);
        storedFiles.deletePrivateAfterCommit(key);
        return exam;
    }

    @Transactional
    public void reject(UUID id) {
        String key = find(id).getFileKey();
        if (submissions.claim(id) == 0) throw notFound();
        storedFiles.deletePrivateAfterCommit(key);
    }

    private ExamSubmissionDTO describe(ExamSubmission s, ExamChoices.Catalog catalog) {
        Choice subject = choices.subject(catalog, s.getSubjectCode(), s.getNewSubjectCode(), s.getNewSubjectName());
        Choice type = choices.type(catalog, s.getTypeId(), s.getNewTypeName());
        Choice professor = choices.professor(catalog, s.getProfessorId(), s.getNewProfessorName());
        return new ExamSubmissionDTO(s.getId(), s.getSubmittedOn(), files.previewUrl(s.getFileKey()), subject, professor,
                type, s.getYear(), s.getNote(), duplicates(s));
    }

    private Duplicates duplicates(ExamSubmission s) {
        List<UUID> identical = exams.findByFileHash(s.getFileHash()).stream().map(Exam::getId).toList();
        // Só faz sentido comparar a descrição quando disciplina e tipo já existem e o professorie não é uma sugestão.
        List<UUID> sameDescription = s.getSubjectCode() == null || s.getTypeId() == null || s.getNewProfessorName() != null
                ? List.of()
                : exams.findBySubjectSubjectCode(s.getSubjectCode()).stream()
                .filter(exam -> exam.getType() != null && exam.getType().getId().equals(s.getTypeId())
                        && Objects.equals(exam.getYear(), s.getYear())
                        && Objects.equals(exam.getProfessor() == null ? null : exam.getProfessor().getId(), s.getProfessorId()))
                .map(Exam::getId)
                .toList();
        return new Duplicates(submissions.countByFileHash(s.getFileHash()) - 1, identical, sameDescription);
    }

    private ExamSubmission find(UUID id) {
        return submissions.findById(id).orElseThrow(ExamSubmissionModerationService::notFound);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Envio não encontrado. Ele pode já ter sido aprovado ou recusado.");
    }
}
