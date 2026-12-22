package com.caco.sitedocaco.features.exams.controller;

import com.caco.sitedocaco.features.exams.dto.request.ApplyExamCorrectionDTO;
import com.caco.sitedocaco.features.exams.dto.request.DismissExamReportDTO;
import com.caco.sitedocaco.features.exams.dto.request.RemoveExamDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamReportDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamReportGroupDTO;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.report.ExamReportModerationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/admin/exam-reports")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class ExamReportAdminController {

    private final ExamReportModerationService moderation;

    @GetMapping
    public Page<ExamReportGroupDTO> pending(@ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        // A ordem (denúncia mais antiga primeiro) é fixa; só a página é do cliente.
        return moderation.pending(pageable.getPageNumber(), pageable.getPageSize());
    }

    @PostMapping("/exams/{examId}/apply-correction")
    public Exam applyCorrection(@PathVariable UUID examId, @Valid @RequestBody ApplyExamCorrectionDTO dto) {
        return moderation.applyCorrection(examId, dto);
    }

    @PostMapping("/exams/{examId}/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID examId, @Valid @RequestBody(required = false) RemoveExamDTO dto) {
        moderation.remove(examId, dto);
    }

    @PostMapping("/{reportId}/dismiss")
    public ExamReportDTO dismiss(@PathVariable UUID reportId, @Valid @RequestBody DismissExamReportDTO dto) {
        return moderation.dismiss(reportId, dto.response());
    }
}
