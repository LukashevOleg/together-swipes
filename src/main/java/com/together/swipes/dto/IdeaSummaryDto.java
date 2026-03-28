package com.together.swipes.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class IdeaSummaryDto {
    private Long id;
    private String title;
    private String category;
    private BigDecimal priceFrom;
    private Integer durationMin;
    private String location;
    private BigDecimal rating;
    private Integer reviewsCount;   // кол-во отзывов
    private String description;    // описание идеи
    private String coverPhotoUrl;
    private List<String> tags;
}