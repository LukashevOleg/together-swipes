package com.together.swipes.client;

import com.together.swipes.dto.IdeaSummaryDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Collections;
import java.util.List;

/**
 * Получает пачку идей из idea-hub для свайп-ленты.
 *
 * Запрос: GET /api/ideas?location={city}&afterId={cursor}&size={n}&sortBy=id&sortDir=asc
 * idea-hub вернёт только идеи с id > afterId, отсортированные по id ASC.
 */
@Slf4j
@Component
public class IdeaHubClient {

    private final WebClient webClient;

    public IdeaHubClient(@Value("${services.idea-hub-url}") String baseUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    /**
     * @param city      Город (location) для фильтра
     * @param afterId   Курсор — вернуть только идеи с id > afterId (0 = с самого начала)
     * @param size      Кол-во идей в пачке
     * @return          Список Summary DTO
     */
    public List<IdeaSummaryDto> fetchFeed(String city, long afterId, int size) {
        String uri = UriComponentsBuilder.fromPath("/api/ideas")
                .queryParam("location", city)
                .queryParam("afterId",  afterId)
                .queryParam("size",     size)
                .queryParam("sortBy",   "id")
                .queryParam("sortDir",  "asc")
                .build().toUriString();

        try {
            var page = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(IdeaPageResponse.class)
                    .block();

            return page != null ? page.getContent() : Collections.emptyList();
        } catch (Exception e) {
            log.error("Failed to fetch feed from idea-hub: city={}, afterId={}", city, afterId, e);
            return Collections.emptyList();
        }
    }

    /** Внутренний класс — повторяет структуру PageResponse<IdeaDto.Summary> из idea-hub */
    @lombok.Data
    public static class IdeaPageResponse {
        private List<IdeaSummaryDto> content;
        private int totalElements;
        private int totalPages;
        private boolean last;
    }
}