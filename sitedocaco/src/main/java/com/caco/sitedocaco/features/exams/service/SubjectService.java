package com.caco.sitedocaco.features.exams.service;

import com.caco.sitedocaco.features.exams.dto.request.CreateSubjectDTO;
import com.caco.sitedocaco.features.exams.entity.Subject;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.repository.SubjectRepository;
import com.caco.sitedocaco.shared.util.SearchText;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;
    private final ExamCleanup cleanup;

    @Transactional
    public Subject createSubject(CreateSubjectDTO dto) {
        // O código é a chave: salvar um que já existe, com outra caixa, sobrescreveria a disciplina.
        String code = normalizeCode(dto.subjectCode());
        if (subjectRepository.existsBySubjectCode(code)) {
            throw new BusinessRuleException("Já existe uma disciplina com este código");
        }

        Subject subject = new Subject();
        subject.setSubjectCode(code);
        subject.setName(dto.name().trim());

        return subjectRepository.save(subject);
    }

    @Transactional(readOnly = true)
    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Page<Subject> getAllSubjects(Pageable pageable) {
        return subjectRepository.findAll(pageable);
    }

    /** Busca por trecho do código ou do nome, sem diferenciar acentos nem maiúsculas. */
    @Transactional(readOnly = true)
    public List<Subject> searchSubjects(String query) {
        String term = SearchText.normalize(query);
        if (term.isEmpty()) return List.of();

        return subjectRepository.findAll(Sort.by("subjectCode")).stream()
                .filter(subject -> SearchText.normalize(subject.getSubjectCode()).contains(term)
                        || SearchText.normalize(subject.getName()).contains(term))
                .toList();
    }

    @Transactional(readOnly = true)
    public Subject getSubjectByCode(String subjectCode) {
        return subjectRepository.findBySubjectCode(normalizeCode(subjectCode))
                .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));
    }

    @Transactional
    public void deleteSubject(String subjectCode) {
        Subject subject = getSubjectByCode(subjectCode);
        cleanup.afterRemoving(examRepository.findRemovedBySubject(subject.getSubjectCode()));
        examRepository.deleteBySubjectSubjectCode(subject.getSubjectCode());
        subjectRepository.delete(subject);
    }

    private static String normalizeCode(String code) {
        return code.strip().toUpperCase(Locale.ROOT);
    }
}
