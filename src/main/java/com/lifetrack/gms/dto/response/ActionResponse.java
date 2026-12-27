package com.lifetrack.gms.dto.response;

import com.lifetrack.gms.entity.Action;
import com.lifetrack.gms.enums.ActionStatus;

import java.time.Instant;
import java.util.UUID;

public record ActionResponse(UUID id, UUID planId, String name, ActionStatus status,
                             Instant createdAt, Instant updatedAt) {
    public static ActionResponse from(Action action) {
        return new ActionResponse(action.getId(), action.getPlan().getId(), action.getName(), action.getStatus(),
                action.getCreatedAt(), action.getUpdatedAt());
    }
}
