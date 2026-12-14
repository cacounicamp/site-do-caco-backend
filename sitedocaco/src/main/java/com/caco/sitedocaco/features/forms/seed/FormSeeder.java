package com.caco.sitedocaco.features.forms.seed;

import com.caco.sitedocaco.features.forms.entity.Form;
import com.caco.sitedocaco.features.forms.entity.FormOption;
import com.caco.sitedocaco.features.forms.entity.FormQuestion;
import com.caco.sitedocaco.features.forms.entity.FormStatus;
import com.caco.sitedocaco.features.forms.entity.OptionSet;
import com.caco.sitedocaco.features.forms.entity.QuestionType;
import com.caco.sitedocaco.features.forms.repository.FormOptionRepository;
import com.caco.sitedocaco.features.forms.repository.FormQuestionRepository;
import com.caco.sitedocaco.features.forms.repository.FormRepository;
import com.caco.sitedocaco.features.forms.repository.OptionSetRepository;
import com.caco.sitedocaco.shared.config.local.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.SeedOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class FormSeeder implements LocalSeeder {

    private final OptionSetRepository optionSets;
    private final FormOptionRepository formOptions;
    private final FormRepository forms;
    private final FormQuestionRepository formQuestions;

    @Override
    public void seed() {
        OptionSet set = new OptionSet();
        set.setSlug("turnos");
        set.setName("Turnos");
        optionSets.save(set);

        String[][] options = {{"manha", "Manhã"}, {"tarde", "Tarde"}};
        for (int i = 0; i < options.length; i++) {
            FormOption option = new FormOption();
            option.setOptionSet(set);
            option.setCode(options[i][0]);
            option.setLabel(options[i][1]);
            option.setDisplayOrder(i + 1);
            formOptions.save(option);
        }

        Form form = new Form();
        form.setSlug("formulario-exemplo");
        form.setName("Inscrição de exemplo");
        form.setDescription("Formulário aberto para testar respostas.");
        form.setStatus(FormStatus.OPEN);
        forms.save(form);

        question(form, "motivo", "Por que você quer participar?", QuestionType.LONG_TEXT, null, 1);
        question(form, "turno", "Qual turno você prefere?", QuestionType.SINGLE_CHOICE, set, 2);
        question(form, "curriculo", "Anexe um currículo (opcional)", QuestionType.FILE, null, 3);
    }

    private void question(Form form, String code, String prompt, QuestionType type, OptionSet set, int order) {
        FormQuestion question = new FormQuestion();
        question.setForm(form);
        question.setCode(code);
        question.setPrompt(prompt);
        question.setType(type);
        question.setOptionSet(set);
        question.setRequired(type != QuestionType.FILE);
        question.setDisplayOrder(order);
        formQuestions.save(question);
    }
}
