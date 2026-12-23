package com.caco.sitedocaco.features.exams.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table
@Data
public class Subject {

    @Id
    @Column(nullable = false, unique = true)
    private String subjectCode;

    @Column(nullable = false)
    private String name;
}
