package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.features.exams.dto.request.CreateProfessorDTO;
import com.caco.sitedocaco.features.exams.dto.request.CreateSubjectDTO;
import com.caco.sitedocaco.features.exams.dto.request.ExamClassificationDTO;
import com.caco.sitedocaco.features.exams.dto.request.SaveExamTypeDTO;
import com.caco.sitedocaco.features.exams.repository.ProfessorRepository;
import com.caco.sitedocaco.features.exams.repository.ExamTypeRepository;
import com.caco.sitedocaco.features.exams.service.ExamTypeService;
import com.caco.sitedocaco.features.exams.service.ProfessorService;
import com.caco.sitedocaco.features.exams.service.SubjectService;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Transforma a decisão final de admins em registros: usa o que existe e cria o que for novo. Deve rodar dentro de
 * uma transação, para que um erro desfaça o que já tiver sido criado.
 */
@Component
@RequiredArgsConstructor
public class ExamClassifications {

    private final SubjectService subjectService;
    private final ProfessorService professorService;
    private final ExamTypeService typeService;
    private final ProfessorRepository professorRepository;
    private final ExamTypeRepository typeRepository;

    public String resolveSubject(ExamClassificationDTO dto) {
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

    public UUID resolveType(ExamClassificationDTO dto) {
        String name = ExamSubmissionService.clean(dto.newTypeName());
        if ((dto.typeId() == null) == (name == null)) {
            throw new BusinessRuleException("Informe o tipo existente ou o novo, um dos dois.");
        }
        if (name == null) return typeService.getType(dto.typeId()).getId();
        if (typeRepository.findAll().stream().anyMatch(type -> SimilarNames.same(type.getName(), name))) {
            throw new BusinessRuleException("Já existe um tipo de prova com esse nome. Escolha o existente.");
        }
        return typeService.create(new SaveExamTypeDTO(name, null)).id();
    }

    public @Nullable UUID resolveProfessor(ExamClassificationDTO dto) {
        String name = ExamSubmissionService.clean(dto.newProfessorName());
        if (dto.professorId() != null && name != null) {
            throw new BusinessRuleException("Informe o professorie existente ou o novo, não os dois.");
        }
        if (name == null) {
            return dto.professorId() == null ? null : professorService.getProfessorById(dto.professorId()).getId();
        }
        if (professorRepository.findAll().stream().anyMatch(professor -> SimilarNames.same(professor.getName(), name))) {
            throw new BusinessRuleException("Já existe um professorie com esse nome. Escolha o existente.");
        }
        return professorService.createProfessor(new CreateProfessorDTO(name)).getId();
    }
}
