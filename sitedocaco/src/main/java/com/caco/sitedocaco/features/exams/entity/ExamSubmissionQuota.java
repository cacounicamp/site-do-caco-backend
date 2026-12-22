package com.caco.sitedocaco.features.exams.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

/** Quantos envios uma conta fez num dia. Só a contagem: não há ligação com os envios em si. */
@Entity
@Table(name = "exam_submission_quota")
@Data
public class ExamSubmissionQuota {

    /** {@code idDoUsuário:data} */
    @Id
    private String id;

    @Column(nullable = false)
    private LocalDate day;

    @Column(nullable = false)
    private int count;
}
