package com.together.swipes.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Запись о свайпе конкретного пользователя на конкретную идею в конкретном городе.
 *
 * Почему храним city: лента для каждого города независима.
 * lastSeenIdeaId = max(ideaId) WHERE userId=X AND city=Y — курсор для следующего запроса.
 */
@Entity
@Table(
        name = "swipe_records",
        indexes = {
                @Index(name = "idx_swipe_user_city", columnList = "userId, city"),
                @Index(name = "idx_swipe_idea_action", columnList = "ideaId, action"),
        },
        uniqueConstraints = @UniqueConstraint(
                name = "uq_swipe_user_idea",
                columnNames = {"userId", "ideaId"}
        )
)
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class SwipeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    /** ID идеи из idea-hub (инкрементный — используем как курсор) */
    @Column(nullable = false)
    private Long ideaId;

    /** Снимок названия — чтобы история не ломалась при удалении идеи */
    @Column(nullable = false, length = 300)
    private String ideaTitle;

    @Column(length = 50)
    private String ideaCategory;

    /**
     * Город пользователя в момент свайпа — ключ для курсора.
     * Одна и та же идея может быть в разных городах.
     */
    @Column(nullable = false, length = 100)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Action action;

    @CreationTimestamp
    private LocalDateTime createdAt;

    public enum Action { LIKE, DISLIKE, SKIP }
}