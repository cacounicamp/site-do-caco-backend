package com.caco.sitedocaco.features.forms.dto.response;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.features.forms.entity.FormAnswerOption;

public record SelectedOptionDTO(String code, String label, @Nullable String freeText) {

    public static SelectedOptionDTO fromEntity(FormAnswerOption answerOption) {
        return new SelectedOptionDTO(
                answerOption.getOption().getCode(),
                answerOption.getOption().getLabel(),
                answerOption.getFreeText()
        );
    }
}
