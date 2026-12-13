package com.caco.sitedocaco.features.exams.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

/** Tipo de material de uma disciplina (P1, Exame, Testinho...), cadastrado pelo painel admin. */
@Entity
@Table(name = "exam_type")
@Data
public class ExamType {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 60)
    private String name;

    @Column(nullable = false)
    private int displayOrder;
}
