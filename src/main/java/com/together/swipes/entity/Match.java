package com.together.swipes.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Матч — оба партнёра лайкнули одну и ту же идею.
 * user1Id < user2Id — каноническая форма, чтобы не дублировать.
 */
@Entity
@Table(
        name = "matches",
        indexes = {
                @Index(name = "idx_match_users", columnList = "user1Id, user2Id"),
                @Index(name = "idx_match_idea",  columnList = "ideaId"),
        },
        uniqueConstraints = @UniqueConstraint(
                name = "uq_match_users_idea",
                columnNames = {"user1Id", "user2Id", "ideaId"}
        )
)
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Меньший из двух userId (каноническая форма) */
    @Column(nullable = false)
    private Long user1Id;

    /** Больший из двух userId */
    @Column(nullable = false)
    private Long user2Id;

    @Column(nullable = false)
    private Long ideaId;

    @Column(nullable = false, length = 300)
    private String ideaTitle;

    @Column(length = 50)
    private String ideaCategory;

    @CreationTimestamp
    private LocalDateTime createdAt;
}