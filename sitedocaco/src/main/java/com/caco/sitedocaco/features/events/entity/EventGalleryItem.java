package com.caco.sitedocaco.features.events.entity;

import com.caco.sitedocaco.features.users.entity.User;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.jspecify.annotations.Nullable;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table
@Data
public class EventGalleryItem {
    /*
    2. **`EventGalleryItem`**
        - `UUID id`
        - `Event event` (ManyToOne)
        - `String mediaUrl`
        - `MediaType type` (Enum: `IMAGE`, `VIDEO`)
    */

    public enum MediaType {
        IMAGE,
        VIDEO
    }

    /** Só {@code APPROVED} aparece na galeria pública. O que o admin adiciona já nasce aprovado. */
    public enum Status {
        /** Vídeo com endereço de envio emitido, esperando o navegador mandar o arquivo. */
        UPLOADING,
        /** Vídeo recebido, esperando conversão. */
        PROCESSING,
        /** Pronto, esperando um admin aprovar ou recusar. */
        PENDING,
        APPROVED,
        /** Recusado por um admin. Não guarda mais nenhum arquivo. */
        REJECTED,
        /** Vídeo que não pôde ser convertido (ver failureReason). Não guarda mais nenhum arquivo. */
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    Event event;

    private String mediaUrl;

    @Enumerated(EnumType.STRING)
    private MediaType type;

    @Column(columnDefinition = "TEXT")
    private @Nullable String caption;

    // O default cobre os itens que já existiam quando a coluna foi criada.
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'APPROVED'")
    @Column(nullable = false, length = 20)
    private Status status = Status.APPROVED;

    /** Nulo nos itens adicionados por admins. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private @Nullable User uploadedBy;

    /** Quem enviou não quer o nome na galeria. Os admins continuam vendo. */
    @ColumnDefault("false")
    @Column(nullable = false)
    private boolean anonymous;

    /** Nulo nos itens anteriores a esta coluna. */
    @CreationTimestamp
    @Column(updatable = false)
    private @Nullable LocalDateTime createdAt;

    private @Nullable String thumbnailUrl;

    /** Chaves na área privada, enquanto o item não é publicado. */
    private @Nullable String privateKey;
    private @Nullable String privateThumbnailKey;

    /** Tamanho declarado de um vídeo em envio direto. */
    private @Nullable Long uploadSizeBytes;

    private @Nullable String failureReason;
}
