package com.together.swipes.services;

import com.together.swipes.client.IdeaHubClient;
import com.together.swipes.client.PartnerClient;
import com.together.swipes.dto.IdeaSummaryDto;
import com.together.swipes.dto.SwipeDto.*;
import com.together.swipes.entity.Match;
import com.together.swipes.entity.SwipeRecord;
import com.together.swipes.entity.SwipeRecord.Action;
import com.together.swipes.exceptions.SwipeException.*;
import com.together.swipes.repository.MatchRepository;
import com.together.swipes.repository.SwipeRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class SwipeService {

    private final SwipeRecordRepository swipeRepo;
    private final MatchRepository       matchRepo;
    private final IdeaHubClient         ideaHubClient;
    private final PartnerClient         partnerClient;

    @Value("${swipe.feed-size:10}")
    private int feedSize;

    // ── 1. Получить ленту для свайпа ──────────────────────────────────────

    /**
     * Запрашивает у idea-hub пачку идей с id > cursor (последний просмотренный в городе).
     * Если idea-hub вернул 0 записей — курсор сбрасывается и лента начинается заново.
     */
    @Transactional(readOnly = true)
    public FeedResponse getFeed(Long userId, String city, Long afterIdOverride) {
        // Берём максимум из серверного курсора и клиентского — чтобы не повторять
        // карточки которые уже показали в этой сессии но ещё не свайпнули
        long serverCursor = swipeRepo.findLastSeenIdeaId(userId, city).orElse(0L);
        long cursor = afterIdOverride != null
                ? Math.max(serverCursor, afterIdOverride)
                : serverCursor;

        Set<Long> alreadySwiped = swipeRepo.findAllSwipedIdeaIds(userId);

        List<IdeaSummaryDto> ideas = fetchFiltered(city, cursor, alreadySwiped);

        boolean restarted = false;

        if (ideas.isEmpty() && cursor > 0) {
            log.debug("Feed exhausted for userId={} city={}, restarting", userId, city);
            ideas     = fetchFiltered(city, 0L, alreadySwiped);
            restarted = true;
        }

        long newCursor = ideas.isEmpty() ? cursor
                : ideas.get(ideas.size() - 1).getId();

        return FeedResponse.builder()
                .items(ideas.stream().map(this::toFeedItem).toList())
                .cursor(newCursor)
                .restarted(restarted)
                .build();
    }

    /**
     * Получить пачку идей, отфильтровав уже просмотренные.
     * Запрашиваем с запасом (x3) чтобы после фильтрации осталось достаточно.
     */
    private List<IdeaSummaryDto> fetchFiltered(String city, long cursor, Set<Long> exclude) {
        if (exclude.isEmpty()) {
            return ideaHubClient.fetchFeed(city, cursor, feedSize);
        }
        // Запрашиваем больше чтобы после фильтрации набрать нужное количество
        List<IdeaSummaryDto> raw = ideaHubClient.fetchFeed(city, cursor, feedSize * 3);
        List<IdeaSummaryDto> filtered = raw.stream()
                .filter(idea -> !exclude.contains(idea.getId()))
                .limit(feedSize)
                .toList();
        return filtered;
    }

    // ── 2. Записать свайп ─────────────────────────────────────────────────

    /**
     * Сохраняет действие пользователя (LIKE / DISLIKE / SKIP).
     * Если LIKE — проверяет матч с партнёром.
     */
    @Transactional
    public SwipeResponse recordSwipe(Long userId, SwipeRequest req) {
        // Идемпотентность — уже свайпал эту идею
        if (swipeRepo.existsByUserIdAndIdeaId(userId, req.getIdeaId())) {
            throw new AlreadySwiped(req.getIdeaId());
        }

        SwipeRecord record = SwipeRecord.builder()
                .userId(userId)
                .ideaId(req.getIdeaId())
                .ideaTitle(req.getIdeaTitle())
                .ideaCategory(req.getIdeaCategory())
                .city(req.getCity())
                .action(req.getAction())
                .build();

        SwipeRecord saved = swipeRepo.save(record);

        // Проверяем матч только при LIKE
        MatchResponse matchResponse = null;
        if (req.getAction() == Action.LIKE) {
            matchResponse = checkAndCreateMatch(userId, req);
        }

        return SwipeResponse.builder()
                .id(saved.getId())
                .userId(saved.getUserId())
                .ideaId(saved.getIdeaId())
                .ideaTitle(saved.getIdeaTitle())
                .ideaCategory(saved.getIdeaCategory())
                .city(saved.getCity())
                .action(saved.getAction())
                .createdAt(saved.getCreatedAt())
                .match(matchResponse)
                .build();
    }

    // ── 3. История свайпов ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<SwipeResponse> getHistory(Long userId) {
        return swipeRepo.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(r -> SwipeResponse.builder()
                        .id(r.getId())
                        .userId(r.getUserId())
                        .ideaId(r.getIdeaId())
                        .ideaTitle(r.getIdeaTitle())
                        .ideaCategory(r.getIdeaCategory())
                        .city(r.getCity())
                        .action(r.getAction())
                        .createdAt(r.getCreatedAt())
                        .build())
                .toList();
    }

    // ── 4. Матчи пары ─────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<MatchResponse> getMatches(Long userId) {
        Optional<Long> partnerOpt = partnerClient.getPartnerId(userId);
        if (partnerOpt.isEmpty()) return List.of();

        Long partnerId = partnerOpt.get();
        long u1 = Math.min(userId, partnerId);
        long u2 = Math.max(userId, partnerId);

        return matchRepo.findByPair(u1, u2)
                .stream()
                .map(this::toMatchResponse)
                .toList();
    }

    // ── Match detection ───────────────────────────────────────────────────

    private MatchResponse checkAndCreateMatch(Long userId, SwipeRequest req) {
        // Узнаём ID партнёра из profiler
        Optional<Long> partnerOpt = partnerClient.getPartnerId(userId);
        if (partnerOpt.isEmpty()) {
            log.debug("No partner for userId={}, skip match check", userId);
            return null;
        }

        Long partnerId = partnerOpt.get();

        // Партнёр тоже лайкнул эту идею?
        boolean partnerLiked = swipeRepo.existsByUserIdAndIdeaIdAndAction(
                partnerId, req.getIdeaId(), Action.LIKE);

        if (!partnerLiked) return null;

        // Матч уже существует?
        long u1 = Math.min(userId, partnerId);
        long u2 = Math.max(userId, partnerId);
        if (matchRepo.existsByUser1IdAndUser2IdAndIdeaId(u1, u2, req.getIdeaId())) {
            return null;
        }

        // Создаём матч
        Match match = Match.builder()
                .user1Id(u1)
                .user2Id(u2)
                .ideaId(req.getIdeaId())
                .ideaTitle(req.getIdeaTitle())
                .ideaCategory(req.getIdeaCategory())
                .build();

        Match saved = matchRepo.save(match);
        log.info("New match! ideaId={} between userId={} and partnerId={}",
                req.getIdeaId(), userId, partnerId);

        return toMatchResponse(saved);
    }

    // ── Mappers ───────────────────────────────────────────────────────────

    private FeedItem toFeedItem(IdeaSummaryDto dto) {
        return FeedItem.builder()
                .ideaId(dto.getId())
                .ideaTitle(dto.getTitle())
                .ideaCategory(dto.getCategory())
                .coverPhotoUrl(dto.getCoverPhotoUrl())
                .location(dto.getLocation())
                .priceFrom(dto.getPriceFrom())
                .reviewsCount(dto.getReviewsCount())
                .description(dto.getDescription())
                .durationMin(dto.getDurationMin())
                .rating(dto.getRating())
                .tags(dto.getTags())
                .build();
    }

    private MatchResponse toMatchResponse(Match m) {
        return MatchResponse.builder()
                .id(m.getId())
                .user1Id(m.getUser1Id())
                .user2Id(m.getUser2Id())
                .ideaId(m.getIdeaId())
                .ideaTitle(m.getIdeaTitle())
                .ideaCategory(m.getIdeaCategory())
                .createdAt(m.getCreatedAt())
                .build();
    }
}