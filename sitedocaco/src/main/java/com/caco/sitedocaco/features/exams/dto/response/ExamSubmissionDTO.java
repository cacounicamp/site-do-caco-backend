package com.caco.sitedocaco.features.exams.dto.response;

import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Um envio na fila do admin.
 *
 * @param fileUrl URL temporária (1 hora) do PDF
 */
public record ExamSubmissionDTO(
        UUID id,
        LocalDate submittedOn,
        String fileUrl,
        Choice subject,
        @Nullable Choice professor,
        Choice type,
        @Nullable Integer year,
        @Nullable String note,
        Duplicates duplicates
) {
    /**
     * @param id       do registro escolhido (código, no caso da disciplina); vazio se é uma sugestão
     * @param name     nome do escolhido, ou o texto sugerido; vazio se o registro foi apagado depois do envio
     * @param code     código da disciplina (só em disciplinas)
     * @param similar  para sugestões: registros parecidos que já existem
     */
    public record Choice(@Nullable String id, @Nullable String name, @Nullable String code,
                         boolean suggested, List<Match> similar) {}

    public record Match(String id, String name) {}

    /**
     * @param identicalPending       outros envios na fila com exatamente o mesmo arquivo
     * @param identicalExamIds       provas publicadas a partir do mesmo arquivo
     * @param sameDescriptionExamIds provas publicadas com mesma disciplina, tipo, ano e professorie
     */
    public record Duplicates(long identicalPending, List<UUID> identicalExamIds, List<UUID> sameDescriptionExamIds) {}
}
