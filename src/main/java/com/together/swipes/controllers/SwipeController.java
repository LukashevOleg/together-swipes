package com.together.swipes.controllers;

import com.together.swipes.dto.SwipeDto.*;
import com.together.swipes.services.SwipeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/swipes")
@RequiredArgsConstructor
public class SwipeController {

    private final SwipeService service;

    /**
     * GET /api/swipes/feed?city=Москва
     * Возвращает пачку идей для свайпа.
     * Курсор (afterId) вычисляется сервисом автоматически из истории.
     */
    @GetMapping("/feed")
    public ResponseEntity<FeedResponse> getFeed(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam String city,
            @RequestParam(required = false) Long afterId
    ) {
        return ResponseEntity.ok(service.getFeed(userId, city, afterId));
    }

    /**
     * POST /api/swipes
     * Записать действие пользователя: LIKE / DISLIKE / SKIP.
     * Если LIKE и партнёр тоже лайкнул — в ответе будет match.
     */
    @PostMapping
    public ResponseEntity<SwipeResponse> swipe(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody SwipeRequest req
    ) {
        SwipeResponse response = service.recordSwipe(userId, req);
        HttpStatus status = response.getMatch() != null
                ? HttpStatus.CREATED   // 201 — новый матч
                : HttpStatus.OK;       // 200 — просто свайп
        return ResponseEntity.status(status).body(response);
    }

    /**
     * GET /api/swipes/history
     * История свайпов текущего пользователя (все, от новых к старым).
     */
    @GetMapping("/history")
    public ResponseEntity<List<SwipeResponse>> getHistory(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(service.getHistory(userId));
    }

    /**
     * GET /api/swipes/matches
     * Матчи текущей пары (оба лайкнули одну идею).
     */
    @GetMapping("/matches")
    public ResponseEntity<List<MatchResponse>> getMatches(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(service.getMatches(userId));
    }
}
