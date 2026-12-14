package com.caco.sitedocaco.features.exams.seed;

import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamType;
import com.caco.sitedocaco.features.exams.entity.Professor;
import com.caco.sitedocaco.features.exams.entity.Subject;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.repository.ExamTypeRepository;
import com.caco.sitedocaco.features.exams.repository.ProfessorRepository;
import com.caco.sitedocaco.features.exams.repository.SubjectRepository;
import com.caco.sitedocaco.shared.config.local.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.SampleFiles;
import com.caco.sitedocaco.shared.config.local.SeedOrder;
import com.caco.sitedocaco.shared.storage.kind.DocumentKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class ExamSeeder implements LocalSeeder {

    private final SubjectRepository subjects;
    private final ProfessorRepository professors;
    private final ExamRepository exams;
    private final ExamTypeRepository examTypes;
    private final SampleFiles files;

    @Override
    public void seed() {
        Professor professor = new Professor();
        professor.setName("Professor Exemplo");
        professors.save(professor);

        String[] names = {"P1", "P2", "P3", "Exame", "Testinho", "Sub", "Outros"};
        List<ExamType> types = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            ExamType type = new ExamType();
            type.setName(names[i]);
            type.setDisplayOrder(i + 1);
            types.add(examTypes.save(type));
        }

        String pdfUrl = files.pdf(DocumentKind.EXAM_PDF);
        String[][] list = {{"MC102", "Algoritmos e Programação de Computadores"}, {"MC202", "Estruturas de Dados"}};
        for (String[] data : list) {
            Subject subject = new Subject();
            subject.setSubjectCode(data[0]);
            subject.setName(data[1]);
            subject = subjects.save(subject);

            for (ExamType type : types.subList(0, 2)) {
                Exam exam = new Exam();
                exam.setSubject(subject);
                exam.setProfessor(professor);
                exam.setYear(LocalDateTime.now().getYear() - 1);
                exam.setType(type);
                exam.setFileUrl(pdfUrl);
                exams.save(exam);
            }
        }
    }
}
