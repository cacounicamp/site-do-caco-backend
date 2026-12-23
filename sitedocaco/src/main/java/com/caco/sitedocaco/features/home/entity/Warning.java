package com.caco.sitedocaco.features.home.entity;

import org.jspecify.annotations.Nullable;
import com.caco.sitedocaco.shared.entity.SeverityLevel;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
@Table
public class Warning {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String markdownText;

    @Enumerated(EnumType.STRING)
    @Nullable SeverityLevel severityLevel = SeverityLevel.MEDIUM;

    @Column(nullable = false)
    private LocalDateTime startsAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;
}
