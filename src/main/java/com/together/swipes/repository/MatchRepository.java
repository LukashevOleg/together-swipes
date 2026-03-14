package com.together.swipes.repository;

import com.together.swipes.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {

    /**
     * Все матчи пары (порядок userId не важен — используем MIN/MAX при записи).
     */
    @Query("""
        SELECT m FROM Match m
        WHERE m.user1Id = :u1 AND m.user2Id = :u2
        ORDER BY m.createdAt DESC
        """)
    List<Match> findByPair(@Param("u1") Long u1, @Param("u2") Long u2);

    /**
     * Существует ли матч по этой идее между парой?
     */
    boolean existsByUser1IdAndUser2IdAndIdeaId(Long user1Id, Long user2Id, Long ideaId);
}
