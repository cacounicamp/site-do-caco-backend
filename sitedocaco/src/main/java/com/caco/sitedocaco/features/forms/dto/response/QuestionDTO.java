package com.caco.sitedocaco.features.forms.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.forms.entity.FormOption;
import com.caco.sitedocaco.features.forms.entity.FormQuestion;
import com.caco.sitedocaco.features.forms.entity.QuestionType;
import com.caco.sitedocaco.features.forms.entity.TextFormat;

import java.util.List;
import java.util.Set;

public record QuestionDTO(
        String code,
        String prompt,
        @Nullable String helpText,
        QuestionType type,
        boolean required,
        @Nullable String section,
        @Nullable TextFormat textFormat,
        @Nullable Integer minValue,
        @Nullable Integer maxValue,
        List<OptionDTO> options,
        @Nullable ConditionDTO showIf,
        /** Só para FILE (efetivo: já resolve o padrão quando o admin não configurou nada). */
        @Nullable Set<String> allowedExtensions,
        /** Só para FILE (efetivo). */
        @Nullable Integer maxFileSizeBytes
) {
    public static QuestionDTO from(FormQuestion question, List<FormOption> activeOptions,
                                    Set<String> allowedExtensions, Integer maxFileSizeBytes) {
        return new QuestionDTO(
                question.getCode(),
                question.getPrompt(),
                question.getHelpText(),
                question.getType(),
                question.isRequired(),
                question.getSection(),
                question.getTextFormat(),
                question.getMinValue(),
                question.getMaxValue(),
                activeOptions.stream().map(OptionDTO::fromEntity).toList(),
                ConditionDTO.fromQuestion(question),
                allowedExtensions,
                maxFileSizeBytes
        );
    }
}
