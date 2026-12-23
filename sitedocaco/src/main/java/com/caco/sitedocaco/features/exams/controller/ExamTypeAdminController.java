package com.caco.sitedocaco.features.exams.controller;

import com.caco.sitedocaco.features.exams.dto.request.ReorderExamTypesDTO;
import com.caco.sitedocaco.features.exams.dto.request.SaveExamTypeDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamTypeDTO;
import com.caco.sitedocaco.features.exams.service.ExamTypeService;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** A listagem é pública: GET /public/exams/types. */
@RestController
@RequestMapping("/admin/exam-types")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@RateLimit(capacity = 120, refillTokens = 120)
public class ExamTypeAdminController {

    private final ExamTypeService examTypeService;

    @GetMapping
    public ResponseEntity<List<ExamTypeDTO>> list() {
        return ResponseEntity.ok(examTypeService.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ExamTypeDTO> create(@Valid @RequestBody SaveExamTypeDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(examTypeService.create(dto));
    }

    /** Recebe todos os IDs na ordem desejada (como em /admin/home/banners/reorder) e devolve a lista já ordenada. */
    @PutMapping("/reorder")
    public ResponseEntity<List<ExamTypeDTO>> reorder(@Valid @RequestBody ReorderExamTypesDTO dto) {
        return ResponseEntity.ok(examTypeService.reorder(dto.typeIds()));
    }

    @PutMapping("/{typeId}")
    public ResponseEntity<ExamTypeDTO> update(@PathVariable UUID typeId, @Valid @RequestBody SaveExamTypeDTO dto) {
        return ResponseEntity.ok(examTypeService.update(typeId, dto));
    }

    @DeleteMapping("/{typeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID typeId) {
        examTypeService.delete(typeId);
    }
}
