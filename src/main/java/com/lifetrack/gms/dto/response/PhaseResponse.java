package com.lifetrack.gms.dto.response;

import com.lifetrack.gms.entity.Phase;

import java.time.Instant;
import java.util.UUID;

public record PhaseResponse(UUID id, UUID planId, String name, Integer displayOrder,
                            Instant createdAt, Instant updatedAt) {
    public static PhaseResponse from(Phase phase) {
        return new PhaseResponse(phase.getId(), phase.getPlan().getId(), phase.getName(), phase.getDisplayOrder(),
                phase.getCreatedAt(), phase.getUpdatedAt());
    }
}
