package com.caco.sitedocaco.features.exams.dto.request;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Os valores finais de uma prova, todos decididos pelo admin (nada é herdado). Para cada campo, ou o ID de um
 * existente ou o nome, já padronizado, do que deve ser criado. Professorie e ano podem ficar vazios.
 */
public record ExamClassificationDTO(
        @Nullable String subjectCode,
        @Nullable CreateSubjectDTO newSubject,
        @Nullable UUID professorId,
        @Nullable String newProfessorName,
        @Nullable UUID typeId,
        @Nullable String newTypeName,
        @Nullable Integer year
) {}
