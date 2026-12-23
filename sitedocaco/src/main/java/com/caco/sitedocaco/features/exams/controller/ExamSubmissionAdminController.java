package com.caco.sitedocaco.features.exams.controller;

import com.caco.sitedocaco.features.exams.dto.request.ExamClassificationDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.submission.ExamSubmissionModerationService;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/admin/exam-submissions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class ExamSubmissionAdminController {

    private final ExamSubmissionModerationService moderation;

    @GetMapping
    public Page<ExamSubmissionDTO> pending(@ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        // A ordem (mais antigos primeiro) é fixa; só a página é do cliente.
        return moderation.pending(pageable.getPageNumber(), pageable.getPageSize());
    }

    @GetMapping("/{id}")
    public ExamSubmissionDTO get(@PathVariable UUID id) {
        return moderation.get(id);
    }

    @PutMapping(value = "/{id}/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ExamSubmissionDTO replaceFile(@PathVariable UUID id, @RequestPart("files") List<MultipartFile> files)
            throws IOException {
        return moderation.replaceFile(id, files);
    }

    @PostMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.CREATED)
    public Exam approve(@PathVariable UUID id, @Valid @RequestBody ExamClassificationDTO dto) {
        return moderation.approve(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@PathVariable UUID id) {
        moderation.reject(id);
    }
}
