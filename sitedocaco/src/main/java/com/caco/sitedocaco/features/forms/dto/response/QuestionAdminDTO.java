package com.caco.sitedocaco.features.forms.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.forms.entity.FormQuestion;
import com.caco.sitedocaco.features.forms.entity.QuestionType;
import com.caco.sitedocaco.features.forms.entity.TextFormat;

import java.util.Set;
import java.util.UUID;

public record QuestionAdminDTO(
        UUID id,
        String code,
        String prompt,
        @Nullable String helpText,
        QuestionType type,
        boolean required,
        boolean active,
        int displayOrder,
        @Nullable String section,
        @Nullable String optionSetSlug,
        @Nullable TextFormat textFormat,
        @Nullable Integer minValue,
        @Nullable Integer maxValue,
        @Nullable ConditionDTO showIf,
        /** Com respostas, o tipo e o conjunto de opções ficam travados e a pergunta não pode ser excluída. */
        boolean hasAnswers,
        /** Só para FILE. Valor configurado (vazio = usa o catálogo completo por padrão). */
        @Nullable Set<String> allowedExtensions,
        /** Só para FILE. Valor configurado (nulo = usa o padrão de 3MB). */
        @Nullable Integer maxFileSizeBytes
) {
    public static QuestionAdminDTO from(FormQuestion question, boolean hasAnswers) {
        return new QuestionAdminDTO(
                question.getId(),
                question.getCode(),
                question.getPrompt(),
                question.getHelpText(),
                question.getType(),
                question.isRequired(),
                question.isActive(),
                question.getDisplayOrder(),
                question.getSection(),
                question.getOptionSet() != null ? question.getOptionSet().getSlug() : null,
                question.getTextFormat(),
                question.getMinValue(),
                question.getMaxValue(),
                ConditionDTO.fromQuestion(question),
                hasAnswers,
                question.getAllowedExtensions(),
                question.getMaxFileSizeBytes()
        );
    }
}
