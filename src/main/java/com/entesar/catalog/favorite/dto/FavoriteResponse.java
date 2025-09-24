package com.entesar.catalog.favorite.dto;

import java.time.Instant;

public record FavoriteResponse(Long id, String catId, Long userId, Instant createdAt) {
}
