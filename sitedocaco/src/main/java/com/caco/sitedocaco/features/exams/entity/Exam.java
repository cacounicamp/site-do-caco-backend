package com.caco.sitedocaco.features.exams.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.jspecify.annotations.Nullable;
import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

@Entity
@Table
@Data
public class Exam {
    /*
    1. **`Exam`**
        - `UUID id`
        - `Subject subject` (Disciplina, ManyToOne)
        - `Integer year`
        - `ExamType type` (ManyToOne, cadastrado pelo admin)
        - `String fileUrl`
    */

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "subject_code", nullable = false)
    private Subject subject;

    @ManyToOne
    @JoinColumn(name = "professor_id", nullable = true)
    private @Nullable Professor professor;

    private @Nullable Integer year; // null = ano desconhecido
    @ManyToOne
    @JoinColumn(name = "type_id")
    private ExamType type;

    @Column(nullable = false)
    private String fileUrl;

    /** SHA-256 do arquivo enviado por um estudante, para avisar de duplicatas. Vazio nas demais provas. */
    @JsonIgnore
    @Column(length = 64)
    private @Nullable String fileHash;
}
