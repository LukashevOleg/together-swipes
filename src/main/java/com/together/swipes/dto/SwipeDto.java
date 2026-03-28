package com.together.swipes.dto;

import com.together.swipes.entity.SwipeRecord.Action;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class SwipeDto {

    // ── Входящий свайп ────────────────────────────────────────────────────

    @Data
    public static class SwipeRequest {

        @NotNull(message = "ideaId is required")
        private Long ideaId;

        @NotBlank(message = "ideaTitle is required")
        @Size(max = 300)
        private String ideaTitle;

        @Size(max = 50)
        private String ideaCategory;

        /**
         * Город из которого пришёл запрос — нужен для курсора
         */
        @NotBlank(message = "city is required")
        @Size(max = 100)
        private String city;

        @NotNull(message = "action is required")
        private Action action;
    }

    // ── Запрос ленты ──────────────────────────────────────────────────────

    @Data
    public static class FeedRequest {
        @NotBlank(message = "city is required")
        private String city;
    }

    // ── Ответ: карточка в ленте ───────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FeedItem {
        private Long ideaId;
        private String ideaTitle;
        private String ideaCategory;
        private BigDecimal priceFrom;
        private Integer durationMin;
        private String location;
        private BigDecimal rating;
        private Integer reviewsCount;   // ← было пропущено
        private String description;    // ← было пропущено
        private String coverPhotoUrl;
        private List<String> tags;
    }

    // ── Ответ: лента ─────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FeedResponse {
        private List<FeedItem> items;
        /**
         * Курсор — последний ideaId в этой пачке. Нужен для следующего запроса
         */
        private Long cursor;
        /**
         * true = идеи в этом городе закончились, начнём с нуля
         */
        private boolean restarted;
    }

    // ── Ответ: запись свайпа ──────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SwipeResponse {
        private Long id;
        private Long userId;
        private Long ideaId;
        private String ideaTitle;
        private String ideaCategory;
        private String city;
        private Action action;
        private LocalDateTime createdAt;
        /**
         * Заполняется только если action=LIKE и это новый матч
         */
        private MatchResponse match;
    }

    // ── Ответ: матч ───────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MatchResponse {
        private Long id;
        private Long user1Id;
        private Long user2Id;
        private Long ideaId;
        private String ideaTitle;
        private String ideaCategory;
        private LocalDateTime createdAt;
    }
}