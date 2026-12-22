package com.caco.sitedocaco.features.exams.controller;

import com.caco.sitedocaco.features.exams.dto.request.SubmitExamReportDTO;
import com.caco.sitedocaco.features.exams.dto.response.ExamReportDTO;
import com.caco.sitedocaco.features.exams.report.ExamReportService;
import com.caco.sitedocaco.features.users.service.UserService;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Pedidos de correção ou remoção de provas. A pessoa é identificada, para os admins e para acompanhar a resposta. */
@RestController
@RequestMapping("/private/user/exam-reports")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@RateLimit(capacity = 20, refillTokens = 20)
public class UserExamReportController {

    private final ExamReportService reports;
    private final UserService userService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamReportDTO submit(@Valid @RequestBody SubmitExamReportDTO dto) {
        return reports.submit(userService.getCurrentUser(), dto);
    }

    @GetMapping("/mine")
    public List<ExamReportDTO> mine() {
        return reports.mine(userService.getCurrentUser());
    }

    @DeleteMapping("/{reportId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@PathVariable UUID reportId) {
        reports.withdraw(userService.getCurrentUser(), reportId);
    }
}
