package com.caco.sitedocaco.features.exams.dto.request;

import com.caco.sitedocaco.features.exams.entity.ExamReport.Kind;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Reason;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Denúncia de uma prova. Em {@code REMOVAL}, o motivo é obrigatório e não há sugestões. Em {@code CORRECTION}, não há
 * motivo, e pelo menos um dos campos sugeridos vem preenchido (cada um: um existente <b>ou</b> um novo <b>ou</b> nada).
 */
public record SubmitExamReportDTO(
        @NotNull(message = "A prova é obrigatória") UUID examId,
        @NotNull(message = "O tipo da denúncia é obrigatório") Kind kind,
        @Nullable Reason reason,
        @NotBlank(message = "Explique o problema") @Size(max = 1000, message = "A explicação deve ter no máximo 1000 caracteres")
        String explanation,

        @Nullable String subjectCode,
        @Nullable @Size(max = 20, message = "Código de disciplina longo demais") String newSubjectCode,
        @Nullable @Size(max = 120, message = "Nome de disciplina longo demais") String newSubjectName,
        @Nullable UUID professorId,
        @Nullable @Size(max = 120, message = "Nome de professorie longo demais") String newProfessorName,
        /** A prova não deveria ter professorie. */
        @Nullable Boolean noProfessor,
        @Nullable UUID typeId,
        @Nullable @Size(max = 60, message = "Nome de tipo longo demais") String newTypeName,
        @Nullable Integer year,
        /** A prova não deveria ter ano. */
        @Nullable Boolean noYear
) {}
