package com.caco.sitedocaco.features.exams.dto.request;

import org.jspecify.annotations.Nullable;

import java.util.UUID;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;

/**
 * Os valores finais de uma prova, todos decididos pelo admin (nada é herdado). Para cada campo, ou o ID de um
 * existente ou o nome, já padronizado, do que deve ser criado. Professorie e ano podem ficar vazios.
 */
public record ExamClassificationDTO(
        @Nullable String subjectCode,
        @Nullable @Valid CreateSubjectDTO newSubject,
        @Nullable UUID professorId,
        @Nullable @Size(max = 255, message = "O nome de professorie deve ter no máximo 255 caracteres") String newProfessorName,
        @Nullable UUID typeId,
        @Nullable @Size(max = 60, message = "O nome do tipo deve ter no máximo 60 caracteres") String newTypeName,
        @Nullable Integer year
) {}
