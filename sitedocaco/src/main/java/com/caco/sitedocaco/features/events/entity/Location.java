package com.caco.sitedocaco.features.events.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

@Entity
@Table
@Data
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String address; // endereço por extenso

    @Column(length = 1000)
    private String locationUrl; // URL para o mapa da localização
}
