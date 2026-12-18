package com.caco.sitedocaco.features.exams.service;

import com.caco.sitedocaco.features.exams.dto.request.SaveExamTypeDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamTypeDTO;
import com.caco.sitedocaco.features.exams.entity.ExamType;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.repository.ExamTypeRepository;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamTypeService {

    private final ExamTypeRepository examTypeRepository;
    private final ExamRepository examRepository;

    @Transactional(readOnly = true)
    public ExamType getType(UUID typeId) {
        return examTypeRepository.findById(typeId)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de prova não encontrado."));
    }

    /** Sem diferenciar maiúsculas: usado pela importação, que traz o nome do tipo. */
    @Transactional(readOnly = true)
    public ExamType getTypeByName(String name) {
        return examTypeRepository.findByNameIgnoreCase(name)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de prova não encontrado: " + name));
    }

    @Transactional(readOnly = true)
    public List<ExamTypeDTO> list() {
        return examTypeRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(ExamTypeDTO::fromEntity)
                .toList();
    }

    @Transactional
    public ExamTypeDTO create(SaveExamTypeDTO dto) {
        ExamType type = new ExamType();
        type.setDisplayOrder(examTypeRepository.findAll().stream()
                .mapToInt(ExamType::getDisplayOrder)
                .max()
                .orElse(0) + 1);
        return save(type, dto);
    }

    @Transactional
    public ExamTypeDTO update(UUID typeId, SaveExamTypeDTO dto) {
        return save(getType(typeId), dto);
    }

    /** Define a ordem de exibição: a posição de cada ID na lista (a partir de 1) vira o seu displayOrder. A lista precisa ter todos os tipos. */
    @Transactional
    public List<ExamTypeDTO> reorder(List<UUID> orderedIds) {
        List<ExamType> all = examTypeRepository.findAll();
        Set<UUID> existing = all.stream().map(ExamType::getId).collect(Collectors.toSet());
        if (orderedIds.size() != existing.size() || !existing.equals(new HashSet<>(orderedIds))) {
            throw new BusinessRuleException(
                    "A lista deve conter todos os tipos de prova, uma vez cada (esperado " + existing.size() + ").");
        }

        Map<UUID, ExamType> byId = all.stream().collect(Collectors.toMap(ExamType::getId, Function.identity()));
        for (int i = 0; i < orderedIds.size(); i++) {
            byId.get(orderedIds.get(i)).setDisplayOrder(i + 1); // de 1 em diante, como no seed e na criação
        }
        examTypeRepository.saveAll(all);
        return list();
    }

    @Transactional
    public void delete(UUID typeId) {
        ExamType type = getType(typeId);
        if (examRepository.existsByType(type)) {
            throw new BusinessRuleException("Este tipo é usado por provas e não pode ser excluído.");
        }
        examTypeRepository.delete(type);
    }

    private ExamTypeDTO save(ExamType type, SaveExamTypeDTO dto) {
        String name = dto.name().strip();
        examTypeRepository.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(type.getId()))
                .ifPresent(other -> {
                    throw new BusinessRuleException("Já existe um tipo de prova com esse nome.");
                });

        type.setName(name);
        if (dto.displayOrder() != null) type.setDisplayOrder(dto.displayOrder());
        return ExamTypeDTO.fromEntity(examTypeRepository.save(type));
    }
}
