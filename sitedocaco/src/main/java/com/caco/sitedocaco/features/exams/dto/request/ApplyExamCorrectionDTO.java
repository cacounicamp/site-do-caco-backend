package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * @param classification os valores finais da prova (o que não for informado, como professorie e ano, fica vazio)
 * @param response       mostrada a quem denunciou; sem ela vale "Correção aplicada."
 */
public record ApplyExamCorrectionDTO(
        @NotNull @Valid ExamClassificationDTO classification,
        @Nullable @Size(max = 500, message = "A resposta deve ter no máximo 500 caracteres") String response
) {}
