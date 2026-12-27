package com.lifetrack.gms.dto.response;

import com.lifetrack.gms.entity.Goal;
import com.lifetrack.gms.enums.GoalStatus;

import java.time.Instant;
import java.util.UUID;

public record GoalResponse(UUID id, String name, String description, GoalStatus status,
                           Instant createdAt, Instant updatedAt) {
    public static GoalResponse from(Goal goal) {
        return new GoalResponse(goal.getId(), goal.getName(), goal.getDescription(), goal.getStatus(),
                goal.getCreatedAt(), goal.getUpdatedAt());
    }
}
