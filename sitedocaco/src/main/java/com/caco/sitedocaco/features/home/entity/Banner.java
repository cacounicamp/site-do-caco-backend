package com.caco.sitedocaco.features.home.entity;

import org.jspecify.annotations.Nullable;
import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

@Table
@Entity
@Data
public class Banner {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String title;
    private @Nullable String imageUrl;
    private String targetLink;
    private Integer displayOrder;
    private Boolean active;
}
