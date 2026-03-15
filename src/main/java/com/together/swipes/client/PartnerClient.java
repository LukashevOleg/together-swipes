package com.together.swipes.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Optional;

/**
 * Получает ID партнёра из profiler-service.
 * GET /api/partner → { partnerId: Long }
 *
 * Вызывается при каждом LIKE для проверки матча.
 * Передаём X-User-Id в заголовке — profiler возвращает данные пары.
 */
@Slf4j
@Component
public class PartnerClient {

    private final WebClient webClient;

    public PartnerClient(@Value("${services.profiler-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    /**
     * Возвращает Optional<Long> с partnerId.
     * Empty если партнёра нет или profiler недоступен.
     */
    public Optional<Long> getPartnerId(Long userId) {
        try {
            var response = webClient.get()
                    .uri("/api/partner")
                    .header("X-User-Id", String.valueOf(userId))
                    .exchangeToMono(r -> {
                        if (r.statusCode().value() == 204) {
                            return reactor.core.publisher.Mono.empty();
                        }
                        return r.bodyToMono(PartnerResponse.class);
                    })
                    .block();

            if (response == null || response.getPartnerUserId() == null) return Optional.empty();
            return Optional.of(response.getPartnerUserId());
        } catch (Exception e) {
            log.warn("Could not fetch partner for userId={}: {}", userId, e.getMessage());
            return Optional.empty();
        }
    }

    @lombok.Data
    public static class PartnerResponse {
        // Совпадает с PartnerDto.PartnerResponse в profiler-service
        private Long   partnerUserId;
        private String partnerName;
        private String partnerAvatarUrl;
    }
}