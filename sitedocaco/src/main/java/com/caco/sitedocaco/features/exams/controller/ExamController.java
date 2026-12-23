package com.caco.sitedocaco.features.exams.controller;

import org.springdoc.core.annotations.ParameterObject;
import com.caco.sitedocaco.features.exams.dto.response.ExamTypeDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamWithoutSubjectDTO;
import com.caco.sitedocaco.features.exams.service.ExamTypeService;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.Subject;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import com.caco.sitedocaco.features.exams.service.ExamService;
import com.caco.sitedocaco.features.exams.service.SubjectService;
import lombok.RequiredArgsConstructor;
import com.caco.sitedocaco.features.exams.service.ProfessorService;
import com.caco.sitedocaco.features.exams.entity.Professor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/public/exams")
@RequiredArgsConstructor
// Por IP para quem não fez login: a rede da Unicamp inteira pode aparecer como um IP só.
@RateLimit(capacity = 300, refillTokens = 300)
public class ExamController {

    private final SubjectService subjectService;
    private final ExamService examService;
    private final ProfessorService professorService;
    private final ExamTypeService examTypeService;

    @GetMapping("/subjects")
    public ResponseEntity<Page<Subject>> getAllSubjects(@ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        Page<Subject> subjects = subjectService.getAllSubjects(pageable);
        return ResponseEntity.ok(subjects);
    }

    /** @param q trecho do código ou do nome da disciplina; em branco devolve lista vazia */
    @GetMapping("/subjects/search")
    public ResponseEntity<List<Subject>> searchSubjects(@RequestParam String q) {
        return ResponseEntity.ok(subjectService.searchSubjects(q));
    }

    @GetMapping("/subjects/all")
    public ResponseEntity<List<Subject>> getAllSubjectsWithoutPagination() {
        List<Subject> subjects = subjectService.getAllSubjects();
        return ResponseEntity.ok(subjects);
    }

    @GetMapping
    public ResponseEntity<Page<Exam>> getAllExams(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) UUID professorId,
            @RequestParam(required = false) UUID typeId,
            @RequestParam(required = false) String subjectCode,
            @ParameterObject @PageableDefault(size = 20, sort = "year") Pageable pageable) {
        Page<Exam> exams = examService.getAllExams(year, professorId, typeId, subjectCode, pageable);
        return ResponseEntity.ok(exams);
    }

    @GetMapping("/subject/{subjectCode}")
    public ResponseEntity<Page<ExamWithoutSubjectDTO>> getExamsBySubject(
            @PathVariable String subjectCode,
            @ParameterObject @PageableDefault(size = 20, sort = "year") Pageable pageable) {
        Page<ExamWithoutSubjectDTO> exams = examService.getExamsBySubject(subjectCode, pageable);
        return ResponseEntity.ok(exams);
    }

    @GetMapping("/types")
    public ResponseEntity<List<ExamTypeDTO>> getAllTypes() {
        return ResponseEntity.ok(examTypeService.list());
    }

    @GetMapping("/years")
    public ResponseEntity<List<Integer>> getAllAvailableYears() {
        List<Integer> years = examService.getAllAvailableYears();
        return ResponseEntity.ok(years);
    }

    @GetMapping("/professors")
    public ResponseEntity<Page<Professor>> getAllProfessors(
            @RequestParam(required = false) String name,
            @ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        Page<Professor> professors = (name == null || name.isBlank())
                ? professorService.getAllProfessors(pageable)
                : professorService.searchProfessorsByName(name, pageable);
        return ResponseEntity.ok(professors);
    }
}