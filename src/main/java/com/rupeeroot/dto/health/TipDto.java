package com.rupeeroot.dto.health;

public record TipDto(
        ComponentType component,
        String message,
        int pointsGain
) {
}
