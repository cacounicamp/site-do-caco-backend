package com.caco.sitedocaco.features.exams.controller;

import com.caco.sitedocaco.features.exams.dto.request.SubmitExamDTO;
import com.caco.sitedocaco.features.exams.submission.ExamSubmissionService;
import com.caco.sitedocaco.features.users.service.UserService;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * Estudantes colaboram com o banco de provas. O envio é anônimo e passa por um admin; por isso a resposta não
 * devolve nada que permita acompanhá-lo.
 */
@RestController
@RequestMapping("/private/user/exam-submissions")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@RateLimit(capacity = 10, refillTokens = 10)
public class UserExamSubmissionController {

    private final ExamSubmissionService submissions;
    private final UserService userService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public void submit(@Valid @ModelAttribute SubmitExamDTO dto) throws IOException {
        submissions.submit(userService.getCurrentUser().getId(), dto);
    }
}
