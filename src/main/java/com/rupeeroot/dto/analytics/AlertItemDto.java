package com.rupeeroot.dto.analytics;

public record AlertItemDto(
        String severity,
        String title,
        String message,
        String link
) {
}
