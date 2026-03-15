package com.together.swipes.repository;

import com.together.swipes.entity.SwipeRecord;
import com.together.swipes.entity.SwipeRecord.Action;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SwipeRecordRepository extends JpaRepository<SwipeRecord, Long> {

    /**
     * Курсор для ленты: максимальный просмотренный ideaId в данном городе.
     * Если null — пользователь ещё не свайпал в этом городе, начинаем с нуля.
     */
    @Query("""
        SELECT MAX(s.ideaId) FROM SwipeRecord s
        WHERE s.userId = :userId AND s.city = :city
        """)
    Optional<Long> findLastSeenIdeaId(@Param("userId") Long userId,
                                      @Param("city") String city);

    /**
     * Все ideaId, которые пользователь лайкнул (для поиска матчей).
     */
    @Query("""
        SELECT s.ideaId FROM SwipeRecord s
        WHERE s.userId = :userId AND s.action = 'LIKE'
        """)
    Set<Long> findLikedIdeaIds(@Param("userId") Long userId);

    /**
     * Все ideaId которые пользователь уже просматривал (любое действие).
     * Используется при рестарте ленты чтобы не показывать уже просмотренные.
     */
    @Query("""
        SELECT s.ideaId FROM SwipeRecord s
        WHERE s.userId = :userId
        """)
    Set<Long> findAllSwipedIdeaIds(@Param("userId") Long userId);

    /**
     * История свайпов пользователя.
     */
    List<SwipeRecord> findByUserIdOrderByCreatedAtDesc(Long userId);

    /**
     * Уже свайпал ли пользователь эту идею?
     */
    boolean existsByUserIdAndIdeaId(Long userId, Long ideaId);

    /**
     * Лайкнул ли конкретный пользователь конкретную идею?
     */
    boolean existsByUserIdAndIdeaIdAndAction(Long userId, Long ideaId, Action action);
}