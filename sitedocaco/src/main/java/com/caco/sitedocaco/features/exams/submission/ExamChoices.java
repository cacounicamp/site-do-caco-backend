package com.caco.sitedocaco.features.exams.submission;

import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO.Choice;
import com.caco.sitedocaco.features.exams.dto.response.ExamSubmissionDTO.Match;
import com.caco.sitedocaco.features.exams.entity.ExamType;
import com.caco.sitedocaco.features.exams.entity.Professor;
import com.caco.sitedocaco.features.exams.entity.Subject;
import com.caco.sitedocaco.features.exams.repository.ExamTypeRepository;
import com.caco.sitedocaco.features.exams.repository.ProfessorRepository;
import com.caco.sitedocaco.features.exams.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/** Monta, para a tela de admins, "o que foi escolhido ou sugerido" de disciplina, professorie e tipo, com os parecidos. */
@Component
@RequiredArgsConstructor
public class ExamChoices {

    private static final int MAX_MATCHES = 5;

    private final SubjectRepository subjectRepository;
    private final ProfessorRepository professorRepository;
    private final ExamTypeRepository typeRepository;

    /** Uma fotografia dos cadastros, para descrever vários itens sem consultar o banco a cada um. */
    public record Catalog(List<Subject> subjects, List<Professor> professors, List<ExamType> types) {}

    public Catalog catalog() {
        return new Catalog(subjectRepository.findAll(), professorRepository.findAll(), typeRepository.findAll());
    }

    public Choice subject(Catalog catalog, @Nullable String code, @Nullable String newCode, @Nullable String newName) {
        if (code != null) {
            String name = catalog.subjects().stream().filter(x -> x.getSubjectCode().equals(code))
                    .map(Subject::getName).findFirst().orElse(null);
            return new Choice(code, name, code, false, List.of());
        }
        List<Match> similar = matches(catalog.subjects(), x ->
                        compact(x.getSubjectCode()).equals(compact(newCode))
                                || (newName != null && SimilarNames.similar(x.getName(), newName)),
                x -> new Match(x.getSubjectCode(), x.getSubjectCode() + " - " + x.getName()));
        return new Choice(null, newName, newCode, true, similar);
    }

    public Choice type(Catalog catalog, @Nullable UUID id, @Nullable String newName) {
        if (id != null) {
            return chosen(id, catalog.types(), ExamType::getId, ExamType::getName);
        }
        return new Choice(null, newName, null, true, matches(catalog.types(),
                x -> newName != null && SimilarNames.similar(x.getName(), newName),
                x -> new Match(x.getId().toString(), x.getName())));
    }

    /** {@code null} quando nada foi escolhido nem sugerido. */
    public @Nullable Choice professor(Catalog catalog, @Nullable UUID id, @Nullable String newName) {
        if (id != null) {
            return chosen(id, catalog.professors(), Professor::getId, Professor::getName);
        }
        if (newName == null) return null;
        return new Choice(null, newName, null, true, matches(catalog.professors(),
                x -> SimilarNames.similar(x.getName(), newName),
                x -> new Match(x.getId().toString(), x.getName())));
    }

    private static <T> Choice chosen(UUID id, List<T> all, Function<T, UUID> idOf, Function<T, String> nameOf) {
        String name = all.stream().filter(x -> idOf.apply(x).equals(id)).map(nameOf).findFirst().orElse(null);
        return new Choice(id.toString(), name, null, false, List.of());
    }

    private static <T> List<Match> matches(List<T> all, Predicate<T> filter, Function<T, Match> map) {
        return all.stream().filter(filter).limit(MAX_MATCHES).map(map).toList();
    }

    private static String compact(@Nullable String code) {
        return code == null ? "" : code.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
    }
}
