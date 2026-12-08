package com.example.psa.dto.response.position;

import com.example.psa.entity.Position;

import java.util.UUID;

public record PositionOption(UUID id, String name) {
    public static PositionOption from(Position p) {
        return new PositionOption(p.getId(), p.getName());
    }
}
