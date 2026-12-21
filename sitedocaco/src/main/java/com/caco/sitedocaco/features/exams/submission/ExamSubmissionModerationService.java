package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.features.exams.dto.request.*;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO.Choice;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO.Duplicates;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO.Match;
import com.caco.sitedocaco.features.exams.entity.*;
import com.caco.sitedocaco.features.exams.repository.*;
import com.caco.sitedocaco.features.exams.service.ExamService;
import com.caco.sitedocaco.features.exams.service.ExamTypeService;
import com.caco.sitedocaco.features.exams.service.ProfessorService;
import com.caco.sitedocaco.features.exams.service.SubjectService;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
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
import java.util.function.Function;

/** O lado do admin: a fila, a troca do arquivo, a aprovação e a recusa. */
@Service
@RequiredArgsConstructor
public class ExamSubmissionModerationService {

    private static final int MAX_MATCHES = 5;

    private final ExamSubmissionRepository submissions;
    private final ExamRepository exams;
    private final SubjectRepository subjectRepository;
    private final ProfessorRepository professorRepository;
    private final ExamTypeRepository typeRepository;
    private final ExamService examService;
    private final SubjectService subjectService;
    private final ProfessorService professorService;
    private final ExamTypeService typeService;
    private final ExamSubmissionFiles files;

    /** Os mais antigos primeiro. */
    @Transactional(readOnly = true)
    public Page<ExamSubmissionDTO> pending(int page, int size) {
        Page<ExamSubmission> found = submissions.findAll(PageRequest.of(page, size, Sort.by("submittedOn", "id")));
        Catalog catalog = catalog();
        return new PageImpl<>(found.stream().map(submission -> describe(submission, catalog)).toList(),
                found.getPageable(), found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ExamSubmissionDTO get(UUID id) {
        return describe(find(id), catalog());
    }

    /** Para o admin trocar o arquivo por uma versão tarjada ou melhorada. */
    @Transactional
    public ExamSubmissionDTO replaceFile(UUID id, List<MultipartFile> uploaded) throws IOException {
        ExamSubmission submission = find(id);
        String old = submission.getFileKey();
        String key = files.put(files.storage(), ExamPdf.from(uploaded));
        submission.setFileKey(key);
        files.deletePrivateAfterCommit(old);
        return describe(submission, catalog());
    }

    /** Cria o que for novo, publica o arquivo e cria a prova: ou tudo, ou nada. */
    @Transactional
    public Exam approve(UUID id, ApproveExamSubmissionDTO dto) {
        ExamSubmission submission = find(id);
        String key = submission.getFileKey();
        String hash = submission.getFileHash();
        if (submissions.claim(id) == 0) throw notFound();

        String subjectCode = resolveSubject(dto);
        UUID typeId = resolveType(dto);
        UUID professorId = resolveProfessor(dto);
        ExamSubmissionService.checkYear(dto.year());

        Exam exam = examService.createExam(
                new CreateExamDTO(subjectCode, professorId, dto.year(), typeId, files.publish(key)));
        exam.setFileHash(hash);
        files.deletePrivateAfterCommit(key);
        return exam;
    }

    @Transactional
    public void reject(UUID id) {
        String key = find(id).getFileKey();
        if (submissions.claim(id) == 0) throw notFound();
        files.deletePrivateAfterCommit(key);
    }

    private String resolveSubject(ApproveExamSubmissionDTO dto) {
        String code = ExamSubmissionService.clean(dto.subjectCode());
        CreateSubjectDTO created = dto.newSubject();
        if ((code == null) == (created == null)) {
            throw new BusinessRuleException("Informe a disciplina existente ou a nova, uma das duas.");
        }
        if (code != null) return subjectService.getSubjectByCode(code).getSubjectCode();

        String newCode = ExamSubmissionService.clean(created.subjectCode());
        String name = ExamSubmissionService.clean(created.name());
        if (newCode == null || name == null) {
            throw new BusinessRuleException("A nova disciplina precisa de código e nome.");
        }
        return subjectService.createSubject(new CreateSubjectDTO(newCode.toUpperCase(), name)).getSubjectCode();
    }

    private UUID resolveType(ApproveExamSubmissionDTO dto) {
        String name = ExamSubmissionService.clean(dto.newTypeName());
        if ((dto.typeId() == null) == (name == null)) {
            throw new BusinessRuleException("Informe o tipo existente ou o novo, um dos dois.");
        }
        if (name == null) return dto.typeId();
        if (typeRepository.findAll().stream().anyMatch(type -> SimilarNames.same(type.getName(), name))) {
            throw new BusinessRuleException("Já existe um tipo de prova com esse nome. Escolha o existente.");
        }
        return typeService.create(new SaveExamTypeDTO(name, null)).id();
    }

    private @Nullable UUID resolveProfessor(ApproveExamSubmissionDTO dto) {
        String name = ExamSubmissionService.clean(dto.newProfessorName());
        if (dto.professorId() != null && name != null) {
            throw new BusinessRuleException("Informe o professor existente ou o novo, não os dois.");
        }
        if (name == null) return dto.professorId();
        if (professorRepository.findAll().stream().anyMatch(professor -> SimilarNames.same(professor.getName(), name))) {
            throw new BusinessRuleException("Já existe um professor com esse nome. Escolha o existente.");
        }
        return professorService.createProfessor(new CreateProfessorDTO(name)).getId();
    }

    private record Catalog(List<Subject> subjects, List<Professor> professors, List<ExamType> types) {}

    private Catalog catalog() {
        return new Catalog(subjectRepository.findAll(), professorRepository.findAll(), typeRepository.findAll());
    }

    private ExamSubmissionDTO describe(ExamSubmission s, Catalog catalog) {
        Choice subject;
        if (s.getSubjectCode() != null) {
            String name = catalog.subjects().stream().filter(x -> x.getSubjectCode().equals(s.getSubjectCode()))
                    .map(Subject::getName).findFirst().orElse(null);
            subject = new Choice(s.getSubjectCode(), name, s.getSubjectCode(), false, List.of());
        } else {
            List<Match> similar = matches(catalog.subjects(), x ->
                            compact(x.getSubjectCode()).equals(compact(s.getNewSubjectCode()))
                                    || SimilarNames.similar(x.getName(), s.getNewSubjectName()),
                    x -> new Match(x.getSubjectCode(), x.getSubjectCode() + " - " + x.getName()));
            subject = new Choice(null, s.getNewSubjectName(), s.getNewSubjectCode(), true, similar);
        }

        Choice type = s.getTypeId() != null
                ? chosen(s.getTypeId(), catalog.types(), ExamType::getId, ExamType::getName)
                : new Choice(null, s.getNewTypeName(), null, true, matches(catalog.types(),
                x -> SimilarNames.similar(x.getName(), s.getNewTypeName()),
                x -> new Match(x.getId().toString(), x.getName())));

        Choice professor = null;
        if (s.getProfessorId() != null) {
            professor = chosen(s.getProfessorId(), catalog.professors(), Professor::getId, Professor::getName);
        } else if (s.getNewProfessorName() != null) {
            professor = new Choice(null, s.getNewProfessorName(), null, true, matches(catalog.professors(),
                    x -> SimilarNames.similar(x.getName(), s.getNewProfessorName()),
                    x -> new Match(x.getId().toString(), x.getName())));
        }

        return new ExamSubmissionDTO(s.getId(), s.getSubmittedOn(), files.previewUrl(s.getFileKey()), subject, professor,
                type, s.getYear(), s.getNote(), duplicates(s));
    }

    private Duplicates duplicates(ExamSubmission s) {
        List<UUID> identical = exams.findByFileHash(s.getFileHash()).stream().map(Exam::getId).toList();
        // Só faz sentido comparar a descrição quando disciplina e tipo já existem e o professor não é uma sugestão.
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

    private static <T> Choice chosen(UUID id, List<T> all, Function<T, UUID> idOf, Function<T, String> nameOf) {
        String name = all.stream().filter(x -> idOf.apply(x).equals(id)).map(nameOf).findFirst().orElse(null);
        return new Choice(id.toString(), name, null, false, List.of());
    }

    private static <T> List<Match> matches(List<T> all, java.util.function.Predicate<T> filter, Function<T, Match> map) {
        return all.stream().filter(filter).limit(MAX_MATCHES).map(map).toList();
    }

    private static String compact(@Nullable String code) {
        return code == null ? "" : code.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
    }

    private ExamSubmission find(UUID id) {
        return submissions.findById(id).orElseThrow(ExamSubmissionModerationService::notFound);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Envio não encontrado. Ele pode já ter sido aprovado ou recusado.");
    }
}
