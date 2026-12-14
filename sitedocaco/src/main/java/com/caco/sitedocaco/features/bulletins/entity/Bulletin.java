package com.caco.sitedocaco.features.bulletins.entity;

import com.caco.sitedocaco.features.users.entity.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Bulletin {
    /*
    3. **`Bulletin`**
        - `UUID id`
        - `String title`
        - `String slug` (Unique, indexado)
        - `String summary` (Max 255 chars)
        - `String content` (TEXT/CLOB - Markdown)
        - `User author` (ManyToOne)
        - `LocalDateTime publishDate`
    */

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(length = 255)
    private String summary;

    @Lob
    private String content;

    @ManyToOne
    private User author;

    private LocalDateTime publishDate;
}
