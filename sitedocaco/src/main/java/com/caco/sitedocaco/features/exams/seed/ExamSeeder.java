package com.caco.sitedocaco.features.exams.seed;

import com.caco.sitedocaco.shared.config.local.media.SampleFiles;
import com.caco.sitedocaco.shared.config.local.seed.FakeData;
import com.caco.sitedocaco.shared.config.local.seed.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.seed.SeedContext;
import com.caco.sitedocaco.shared.config.local.seed.SeedItem;
import com.caco.sitedocaco.shared.config.local.seed.SeedOrder;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamType;
import com.caco.sitedocaco.features.exams.entity.Professor;
import com.caco.sitedocaco.features.exams.entity.Subject;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.repository.ExamTypeRepository;
import com.caco.sitedocaco.features.exams.repository.ProfessorRepository;
import com.caco.sitedocaco.features.exams.repository.SubjectRepository;
import com.caco.sitedocaco.shared.storage.kind.DocumentKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class ExamSeeder implements LocalSeeder {

    private static final String SUBJECTS = """
            MC102 Algoritmos e Programação de Computadores
            MC202 Estruturas de Dados
            MA111 Cálculo I
            MA141 Geometria Analítica e Vetores
            F128 Física Geral I
            MA211 Cálculo II
            MA327 Álgebra Linear
            MC358 Fundamentos Matemáticos da Computação
            MC322 Programação Orientada a Objetos
            MC404 Organização Básica de Computadores e Linguagem de Montagem
            ME323 Introdução aos Modelos Probabilísticos
            MC458 Projeto e Análise de Algoritmos I
            MC302 Programação Avançada
            F228 Física Geral II
            MA311 Cálculo III
            EA513 Circuitos Lógicos
            MC504 Sistemas Operacionais
            MC536 Bancos de Dados: Teoria e Prática
            MC558 Projeto e Análise de Algoritmos II
            MC602 Circuitos Lógicos e Organização de Computadores
            MC613 Laboratório de Circuitos Digitais
            MC658 Projeto e Análise de Algoritmos III
            MC722 Projeto de Sistemas Computacionais
            MC732 Arquitetura de Computadores
            MC750 Construção de Interfaces Homem-Computador
            MC833 Programação de Redes de Computadores
            MC855 Projeto de Sistemas de Computação
            MC886 Aprendizado de Máquina
            MC906 Introdução à Inteligência Artificial
            MC921 Projeto e Construção de Compiladores
            MC920 Introdução ao Processamento de Imagem Digital
            MC937 Computação Gráfica
            MA502 Análise I
            ME414 Estatística para Experimentalistas
            MS211 Cálculo Numérico
            MS428 Programação Linear
            F315 Mecânica Geral
            F328 Física Geral III
            EA871 Laboratório de Programação Básica de Sistemas Digitais
            EA879 Introdução ao Software Básico
            MC346 Paradigmas de Programação
            MC426 Engenharia de Software
            MC437 Projeto de Sistemas de Informação
            MC448 Análise de Algoritmos I
            MC542 Organização de Computadores
            MC603 Arquitetura de Computadores I
            MC621 Desafios de Programação
            MC714 Sistemas Distribuídos
            MC741 Arquitetura de Sistemas Computacionais
            MC823 Laboratório de Redes de Computadores
            MC871 Sistemas de Informação
            MC934 Tópicos em Otimização
            MC949 Visão Computacional
            MC964 Introdução à Criptografia
            """;

    private static final List<String> TOPICS = List.of(
            "Grafos", "Otimização", "Computação Quântica", "Segurança", "Sistemas Embarcados", "Mineração de Dados",
            "Redes Neurais", "Computação em Nuvem", "Bioinformática", "Verificação Formal");

    private static final List<String> TYPES = List.of("P1", "P2", "P3", "Exame", "Testinho", "Sub", "Outros");

    /** Sorteio com peso: há muito mais P1 e P2 do que exames e subs. */
    private static final int[] TYPE_WEIGHTS = {30, 28, 12, 8, 12, 6, 4};

    private static final List<String> QUESTIONS = List.of(
            "(2,5) Demonstre a corretude do algoritmo apresentado em aula.",
            "(2,0) Calcule a complexidade no pior caso e justifique.",
            "(3,0) Implemente a função pedida sem usar memória auxiliar.",
            "(1,5) Verdadeiro ou falso? Dê um contraexemplo quando for falso.",
            "(2,0) Desenhe o estado da estrutura após cada inserção.",
            "(2,5) Calcule o limite e explique cada passagem.",
            "(1,0) Questão bônus: compare as duas abordagens vistas no curso.");

    private final SubjectRepository subjects;
    private final ProfessorRepository professors;
    private final ExamRepository exams;
    private final ExamTypeRepository examTypes;
    private final SeedContext context;
    private final SampleFiles files;

    /** Uma prova a criar, com as linhas do PDF dela. */
    private record Draft(Exam exam, List<String> lines) {
    }

    @Override
    public void seed() {
        Random random = context.random(getClass());
        int lastYear = LocalDateTime.now().getYear() - 1;

        List<ExamType> types = new ArrayList<>();
        for (int i = 0; i < TYPES.size(); i++) {
            ExamType type = new ExamType();
            type.setName(TYPES.get(i));
            type.setDisplayOrder(i + 1);
            types.add(examTypes.save(type));
        }
        List<Professor> teachers = professors(random);
        List<Subject> courses = subjects();

        List<Draft> drafts = new ArrayList<>();
        // Exemplos fixos: P1 e P2 das duas primeiras disciplinas
        for (Subject subject : courses.subList(0, Math.min(2, courses.size()))) {
            for (ExamType type : types.subList(0, 2)) {
                drafts.add(draft(random, subject, teachers.getFirst(), type, lastYear));
            }
        }
        int extra = context.amount(SeedItem.EXAMS) - drafts.size();
        for (int i = 0; i < extra && !courses.isEmpty(); i++) {
            // O quadrado concentra as provas nas primeiras disciplinas, que são as mais cursadas
            Subject subject = courses.get((int) (courses.size() * Math.pow(random.nextDouble(), 1.7)));
            Professor professor = FakeData.chance(random, 93) ? FakeData.pick(random, teachers) : null;
            int year = lastYear - (int) (10 * Math.pow(random.nextDouble(), 1.5));
            drafts.add(draft(random, subject, professor, types.get(weighted(random)), year));
        }

        List<String> urls = files.inParallel(drafts, draft -> files.pdf(DocumentKind.EXAM_PDF, draft.lines()));
        for (int i = 0; i < drafts.size(); i++) {
            Exam exam = drafts.get(i).exam();
            exam.setFileUrl(urls.get(i));
            exams.save(exam);
        }
    }

    private List<Professor> professors(Random random) {
        List<Professor> list = new ArrayList<>();
        Set<String> names = new LinkedHashSet<>(List.of("Professorie Exemplo"));
        while (names.size() < Math.max(1, context.amount(SeedItem.PROFESSORS))) {
            names.add(FakeData.fullName(random));
        }
        for (String name : names) {
            Professor professor = new Professor();
            professor.setName(name);
            list.add(professors.save(professor));
        }
        return list;
    }

    private List<Subject> subjects() {
        List<String> lines = SUBJECTS.lines().toList();
        List<Subject> list = new ArrayList<>();
        for (int i = 0; i < context.amount(SeedItem.SUBJECTS); i++) {
            Subject subject = new Subject();
            if (i < lines.size()) {
                String[] parts = lines.get(i).split(" ", 2);
                subject.setSubjectCode(parts[0]);
                subject.setName(parts[1]);
            } else { // acabaram as da lista: inventa tópicos de pós
                int number = i - lines.size();
                subject.setSubjectCode("MO" + (600 + number));
                subject.setName("Tópicos em " + TOPICS.get(number % TOPICS.size()) + " " + roman(number / TOPICS.size()));
            }
            list.add(subjects.save(subject));
        }
        return list;
    }

    private static String roman(int index) {
        String[] numbers = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return index < numbers.length ? numbers[index] : String.valueOf(index + 1);
    }

    private static int weighted(Random random) {
        int draw = random.nextInt(100);
        for (int i = 0; i < TYPE_WEIGHTS.length; i++) {
            draw -= TYPE_WEIGHTS[i];
            if (draw < 0) return i;
        }
        return 0;
    }

    private static Draft draft(Random random, Subject subject, Professor professor, ExamType type, int year) {
        Exam exam = new Exam();
        exam.setSubject(subject);
        exam.setProfessor(professor);
        exam.setType(type);
        exam.setYear(year);

        List<String> lines = new ArrayList<>(List.of(
                subject.getSubjectCode() + " - " + type.getName() + " (" + year + ")",
                subject.getName(),
                professor == null ? "Docente não informado" : "Docente: " + professor.getName(),
                "Documento fictício, gerado para o ambiente local.",
                "Nome: ______________________________   RA: __________"));
        List<String> questions = new ArrayList<>(QUESTIONS);
        Collections.shuffle(questions, random);
        int count = 3 + random.nextInt(3);
        for (int i = 1; i <= count; i++) {
            lines.add(i + ". " + questions.get(i - 1));
        }
        return new Draft(exam, lines);
    }
}
