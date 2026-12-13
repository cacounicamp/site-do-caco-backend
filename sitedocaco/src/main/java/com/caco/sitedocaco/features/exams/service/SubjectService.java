package com.caco.sitedocaco.features.exams.service;

import com.caco.sitedocaco.features.exams.dto.request.CreateSubjectDTO;
import com.caco.sitedocaco.features.exams.entity.Subject;
import com.caco.sitedocaco.shared.exception.BusinessRuleException;
import com.caco.sitedocaco.shared.exception.ResourceNotFoundException;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final ExamRepository examRepository;

    @Transactional
    public Subject createSubject(CreateSubjectDTO dto) {
        if (subjectRepository.existsBySubjectCode(dto.subjectCode())) {
            throw new BusinessRuleException("Já existe uma disciplina com este código");
        }

        Subject subject = new Subject();
        subject.setSubjectCode(dto.subjectCode().toUpperCase().trim());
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

    /**
     * Busca por trecho do código ou do nome, sem diferenciar acentos nem maiúsculas. O filtro é feito aqui,
     * e não no banco, porque MySQL e SQLite tratam acentos de formas diferentes; são poucas disciplinas.
     */
    @Transactional(readOnly = true)
    public List<Subject> searchSubjects(String query) {
        String term = normalize(query);
        if (term.isEmpty()) return List.of();

        return subjectRepository.findAll(Sort.by("subjectCode")).stream()
                .filter(subject -> normalize(subject.getSubjectCode()).contains(term)
                        || normalize(subject.getName()).contains(term))
                .toList();
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .strip();
    }

    @Transactional(readOnly = true)
    public Subject getSubjectByCode(String subjectCode) {
        return subjectRepository.findBySubjectCode(subjectCode.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Disciplina não encontrada"));
    }

    @Transactional
    public void deleteSubject(String subjectCode) {
        Subject subject = getSubjectByCode(subjectCode);
        examRepository.deleteBySubjectSubjectCode(subject.getSubjectCode());
        subjectRepository.delete(subject);
    }
}