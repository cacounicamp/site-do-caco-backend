package com.caco.sitedocaco.features.exams.entity;

import com.caco.sitedocaco.features.users.entity.User;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Pedido de correção ou de remoção de uma prova. Ao contrário dos envios, <b>aqui a pessoa é identificada</b>
 * (só para admins). A prova é guardada por ID solto e título copiado: quando ela é removida, a denúncia continua
 * existindo para quem a fez ver a resposta.
 */
@Entity
@Table(name = "exam_report")
@Data
public class ExamReport {

    public enum Kind { CORRECTION, REMOVAL }

    public enum Reason { PERSONAL_DATA, COPYRIGHT, WRONG_FILE, DUPLICATE, OTHER }

    public enum Status { OPEN, RESOLVED, DISMISSED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID examId;

    /** Como a prova era descrita quando foi denunciada. */
    @Column(nullable = false)
    private String examTitle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Kind kind;

    /** Só em remoções. */
    @Enumerated(EnumType.STRING)
    private @Nullable Reason reason;

    @Column(nullable = false, length = 1000)
    private String explanation;

    // O que a pessoa sugere (só em correções). Cada campo é opcional, mas pelo menos um vem preenchido.
    private @Nullable String subjectCode;
    private @Nullable String newSubjectCode;
    private @Nullable String newSubjectName;
    private @Nullable UUID professorId;
    private @Nullable String newProfessorName;
    private boolean noProfessor;
    private @Nullable UUID typeId;
    private @Nullable String newTypeName;
    private @Nullable Integer year;
    private boolean noYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.OPEN;

    /** Resposta do admin, mostrada a quem denunciou. */
    @Column(length = 500)
    private @Nullable String response;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    private @Nullable LocalDateTime resolvedAt;
}
