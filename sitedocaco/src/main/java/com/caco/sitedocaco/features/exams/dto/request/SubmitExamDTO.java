package com.caco.sitedocaco.features.exams.dto.request;

import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Formulário {@code multipart/form-data} do estudante. Disciplina e tipo: ou um existente, ou a sugestão.
 * Professorie e ano são opcionais ("não sei").
 *
 * @param files um PDF, ou uma ou mais fotos (JPEG/PNG) na ordem das páginas
 */
public record SubmitExamDTO(
        List<MultipartFile> files,
        @Nullable String subjectCode,
        @Nullable @Size(max = 20, message = "Código de disciplina longo demais") String newSubjectCode,
        @Nullable @Size(max = 120, message = "Nome de disciplina longo demais") String newSubjectName,
        @Nullable UUID professorId,
        @Nullable @Size(max = 120, message = "Nome de professorie longo demais") String newProfessorName,
        @Nullable UUID typeId,
        @Nullable @Size(max = 60, message = "Nome de tipo longo demais") String newTypeName,
        @Nullable Integer year,
        @Nullable @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres") String note
) {}
