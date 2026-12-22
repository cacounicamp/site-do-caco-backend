package com.caco.sitedocaco.features.exams.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Prova enviada por um estudante, esperando um admin. <b>De propósito não há nenhuma referência a quem enviou</b>,
 * e a data não tem hora, para não dar para cruzar com outros registros. Não adicione.
 *
 * <p>O que o estudante escolheu ou sugeriu fica solto aqui (sem chave estrangeira): nada é criado no banco de
 * provas antes da aprovação.
 */
@Entity
@Table(name = "exam_submission")
@Data
public class ExamSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Chave do PDF na área privada. */
    @Column(nullable = false)
    private String fileKey;

    /** SHA-256 do que o estudante enviou, para achar duplicatas. */
    @Column(nullable = false, length = 64)
    private String fileHash;

    private @Nullable String subjectCode;
    private @Nullable String newSubjectCode;
    private @Nullable String newSubjectName;

    private @Nullable UUID professorId;
    private @Nullable String newProfessorName;

    private @Nullable UUID typeId;
    private @Nullable String newTypeName;

    private @Nullable Integer year;

    @Column(length = 500)
    private @Nullable String note;

    @Column(nullable = false)
    private LocalDate submittedOn;
}
