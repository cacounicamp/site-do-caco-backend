package com.caco.sitedocaco.features.exams.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** Arquivo removido do banco de provas que não pode ser enviado de novo. Identificado pelo SHA-256 do envio. */
@Entity
@Table(name = "blocked_file")
@Data
public class BlockedFile {

    @Id
    @Column(length = 64)
    private String hash;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime blockedAt;
}
