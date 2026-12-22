package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * @param blockFile impede que o mesmo arquivo seja enviado de novo; só funciona em provas enviadas por estudantes
 * @param response  mostrada a quem denunciou; sem ela vale "A prova foi removida."
 */
public record RemoveExamDTO(
        @Nullable Boolean blockFile,
        @Nullable @Size(max = 500, message = "A resposta deve ter no máximo 500 caracteres") String response
) {}
