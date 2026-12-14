package com.caco.sitedocaco.features.forms.seed;

import com.caco.sitedocaco.shared.config.local.auth.LocalUser;
import com.caco.sitedocaco.shared.config.local.media.SampleFiles;
import com.caco.sitedocaco.shared.config.local.seed.FakeData;
import com.caco.sitedocaco.shared.config.local.seed.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.seed.SeedContext;
import com.caco.sitedocaco.shared.config.local.seed.SeedItem;
import com.caco.sitedocaco.shared.config.local.seed.SeedOrder;
import com.caco.sitedocaco.features.forms.entity.*;
import com.caco.sitedocaco.features.forms.repository.*;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.storage.kind.DocumentKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

/** Formulários em todos os estados, com todos os tipos de pergunta, e as respostas deles. */
@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class FormSeeder implements LocalSeeder {

    private static final List<String> SHORT_ANSWERS = List.of(
            "Nenhuma observação.", "Gostei bastante!", "Já participei de um projeto parecido.",
            "Prefiro horários à noite.", "Indicação de colegas.", "Quero aprender mais sobre o assunto.");

    private final OptionSetRepository optionSets;
    private final FormOptionRepository formOptions;
    private final FormRepository forms;
    private final FormQuestionRepository formQuestions;
    private final FormSubmissionRepository submissions;
    private final FormAnswerRepository answers;
    private final UserRepository users;
    private final SeedContext context;
    private final SampleFiles files;

    /** Perguntas de cada formulário e opções de cada conjunto, para responder sem consultar o banco de novo. */
    private final Map<Form, List<FormQuestion>> questionsByForm = new LinkedHashMap<>();
    private final Map<OptionSet, List<FormOption>> optionsBySet = new HashMap<>();

    @Override
    public void seed() {
        questionsByForm.clear();
        optionsBySet.clear();
        int total = context.amount(SeedItem.FORMS);
        if (total < 1) return;

        OptionSet shifts = optionSet("turnos", "Turnos", "manha:Manhã", "tarde:Tarde");
        Form signup = form("formulario-exemplo", "Inscrição de exemplo",
                "Formulário aberto para testar respostas.", FormStatus.OPEN, false);
        question(signup, "motivo", "Por que você quer participar?", QuestionType.LONG_TEXT, null, true);
        question(signup, "turno", "Qual turno você prefere?", QuestionType.SINGLE_CHOICE, shifts, true);
        question(signup, "curriculo", "Anexe um currículo (opcional)", QuestionType.FILE, null, false);
        if (context.isMinimal()) return;

        extras(signup);
        OptionSet grades = optionSet("notas-exemplo", "Avaliação de 1 a 5",
                "1:1 · Muito ruim", "2:2 · Ruim", "3:3 · Regular", "4:4 · Bom", "5:5 · Ótimo");
        Form survey = null;
        if (total >= 2) {
            survey = form("pesquisa-de-satisfacao", "Pesquisa de satisfação da Semana da Computação",
                    "Encerrada: serve para ver muitas respostas na área de administração.", FormStatus.CLOSED, false);
            question(survey, "geral", "Que nota você dá para o evento?", QuestionType.SINGLE_CHOICE, grades, true);
            question(survey, "organizacao", "E para a organização?", QuestionType.SINGLE_CHOICE, grades, true);
            question(survey, "comentario", "O que podemos melhorar?", QuestionType.LONG_TEXT, null, false);
        }
        Form ideas = null;
        if (total >= 3) {
            ideas = form("sugestoes", "Caixa de sugestões",
                    "Aceita várias respostas da mesma pessoa.", FormStatus.OPEN, true);
            question(ideas, "titulo", "Resuma a sugestão", QuestionType.TEXT, null, true);
            question(ideas, "detalhes", "Explique a ideia", QuestionType.LONG_TEXT, null, false);
        }
        for (int i = 4; i <= total; i++) {
            Form draft = form("rascunho-" + i, "Inscrição para o Hackathon (rascunho " + (i - 3) + ")",
                    "Ainda em construção: não aparece para o público.", FormStatus.DRAFT, false);
            question(draft, "equipe", "Nome da equipe", QuestionType.TEXT, null, true);
        }

        respond(signup, survey, ideas);
    }

    /** Perguntas a mais no formulário principal: condicional, múltipla escolha com "outra", número e e-mail. */
    private void extras(Form form) {
        OptionSet yesNo = optionSet("sim-ou-nao-exemplo", "Sim ou não", "sim:Sim", "nao:Não");
        OptionSet areas = optionSet("areas-exemplo", "Áreas de interesse", "web:Desenvolvimento web",
                "ia:Inteligência artificial", "seguranca:Segurança", "jogos:Jogos", "outra:Outra");

        FormQuestion experience = question(form, "experiencia", "Você já participou antes?",
                QuestionType.SINGLE_CHOICE, yesNo, true);
        FormQuestion which = question(form, "qual-experiencia", "Conte como foi",
                QuestionType.TEXT, null, false);
        which.setShowIfQuestion(experience);
        which.setShowIfOption(optionsBySet.get(yesNo).getFirst());
        question(form, "areas", "Quais áreas te interessam?", QuestionType.MULTIPLE_CHOICE, areas, false);
        FormQuestion semester = question(form, "semestre", "Em que semestre você está?", QuestionType.TEXT, null, false);
        semester.setTextFormat(TextFormat.INTEGER);
        semester.setMinValue(1);
        semester.setMaxValue(20);
        question(form, "contato", "E-mail para contato", QuestionType.TEXT, null, false)
                .setTextFormat(TextFormat.EMAIL);
    }

    private OptionSet optionSet(String slug, String name, String... options) {
        OptionSet set = new OptionSet();
        set.setSlug(slug);
        set.setName(name);
        optionSets.save(set);

        List<FormOption> saved = new ArrayList<>();
        for (int i = 0; i < options.length; i++) {
            String[] parts = options[i].split(":", 2);
            FormOption option = new FormOption();
            option.setOptionSet(set);
            option.setCode(parts[0]);
            option.setLabel(parts[1]);
            option.setDisplayOrder(i + 1);
            option.setAllowsFreeText(parts[0].equals("outra"));
            saved.add(formOptions.save(option));
        }
        optionsBySet.put(set, saved);
        return set;
    }

    private Form form(String slug, String name, String description, FormStatus status, boolean multiple) {
        Form form = new Form();
        form.setSlug(slug);
        form.setName(name);
        form.setDescription(description);
        form.setStatus(status);
        form.setAllowMultipleSubmissions(multiple);
        forms.save(form);
        questionsByForm.put(form, new ArrayList<>());
        return form;
    }

    private FormQuestion question(Form form, String code, String prompt, QuestionType type, OptionSet set,
                                  boolean required) {
        List<FormQuestion> siblings = questionsByForm.get(form);
        FormQuestion question = new FormQuestion();
        question.setForm(form);
        question.setCode(code);
        question.setPrompt(prompt);
        question.setType(type);
        question.setOptionSet(set);
        question.setRequired(required);
        question.setDisplayOrder(siblings.size() + 1);
        siblings.add(question);
        return formQuestions.save(question);
    }

    /** Divide as respostas entre os formulários. O estudante local respondeu a pesquisa, mas não a inscrição. */
    private void respond(Form signup, Form survey, Form ideas) {
        int total = context.amount(SeedItem.SUBMISSIONS);
        if (total == 0) return;
        Random random = context.random(getClass());
        User student = users.findByEmail(LocalUser.STUDENT.email()).orElseThrow();
        List<User> others = new ArrayList<>(users.findAll());
        others.removeIf(u -> u.getId().equals(student.getId()));
        if (others.isEmpty()) return;

        Collections.shuffle(others, random);
        others.stream().limit(total * 45L / 100).forEach(user -> submit(random, signup, user));
        if (survey != null) {
            submit(random, survey, student);
            Collections.shuffle(others, random);
            others.stream().limit(total * 40L / 100).forEach(user -> submit(random, survey, user));
        }
        if (ideas != null) {
            for (int i = 0; i < total * 15L / 100; i++) {
                submit(random, ideas, i < 3 ? student : FakeData.pick(random, others));
            }
        }
    }

    private void submit(Random random, Form form, User user) {
        FormSubmission submission = new FormSubmission();
        submission.setForm(form);
        submission.setUser(user);
        // Algumas ficam como rascunho, sem data de envio
        if (!FakeData.chance(random, 5)) {
            submission.setSubmittedAt(LocalDateTime.now().minusMinutes(random.nextInt(60 * 24 * 90)));
        }
        submissions.save(submission);

        Set<FormOption> marked = new HashSet<>();
        for (FormQuestion question : questionsByForm.get(form)) {
            if (question.getShowIfOption() != null && !marked.contains(question.getShowIfOption())) continue;
            if (!question.isRequired() && !FakeData.chance(random, question.getType() == QuestionType.FILE ? 25 : 65)) {
                continue;
            }
            FormAnswer answer = new FormAnswer();
            answer.setSubmission(submission);
            answer.setQuestion(question);
            switch (question.getType()) {
                case TEXT -> answer.setTextValue(text(random, question, user));
                case LONG_TEXT -> answer.setTextValue(FakeData.sentences(random, 1 + random.nextInt(4)));
                case SINGLE_CHOICE -> marked.add(choose(answer, FakeData.pick(random, optionsBySet.get(question.getOptionSet()))));
                case MULTIPLE_CHOICE -> {
                    List<FormOption> options = new ArrayList<>(optionsBySet.get(question.getOptionSet()));
                    Collections.shuffle(options, random);
                    options.stream().limit(1 + random.nextInt(3)).forEach(o -> marked.add(choose(answer, o)));
                }
                case FILE -> {
                    answer.setFileName("curriculo-" + FakeData.slug(user.getUsername()) + ".pdf");
                    answer.setFileUrl(files.pdf(DocumentKind.FORM_ATTACHMENT, List.of(
                            "Currículo de " + user.getUsername(), "Documento fictício do ambiente local.",
                            "Formação: graduação em andamento na Unicamp.", "Interesses: " + FakeData.sentences(random, 1))));
                }
            }
            answers.save(answer);
        }
    }

    private static String text(Random random, FormQuestion question, User user) {
        if (question.getTextFormat() == TextFormat.INTEGER) return String.valueOf(1 + random.nextInt(12));
        if (question.getTextFormat() == TextFormat.EMAIL) return user.getEmail();
        return FakeData.pick(random, SHORT_ANSWERS);
    }

    private static FormOption choose(FormAnswer answer, FormOption option) {
        FormAnswerOption chosen = new FormAnswerOption();
        chosen.setAnswer(answer);
        chosen.setOption(option);
        if (option.isAllowsFreeText()) chosen.setFreeText("Robótica");
        answer.getOptions().add(chosen);
        return option;
    }
}
