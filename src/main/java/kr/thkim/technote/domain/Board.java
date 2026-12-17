package kr.thkim.technote.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "boards")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Board {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String slug;

    @Column(nullable = false, unique = true, length = 40)
    private String name;

    @Column(length = 200)
    private String description;

    @Column(nullable = false, length = 16)
    @Builder.Default
    private String icon = "📋";

    @Builder.Default
    private int sortOrder = 10;

    @Builder.Default
    private boolean adminOnly = false;

    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public void update(String slug, String name, String description, String icon, int sortOrder, boolean adminOnly) {
        this.slug = slug;
        this.name = name;
        this.description = description;
        this.icon = icon;
        this.sortOrder = sortOrder;
        this.adminOnly = adminOnly;
    }
}
