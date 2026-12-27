package com.lifetrack.gms.dto.response;

import com.lifetrack.gms.entity.Plan;
import com.lifetrack.gms.enums.PlanStatus;

import java.time.Instant;
import java.util.UUID;

public record PlanResponse(UUID id, UUID goalId, String name, String description, PlanStatus status,
                           Instant createdAt, Instant updatedAt) {
    public static PlanResponse from(Plan plan) {
        return new PlanResponse(plan.getId(), plan.getGoal().getId(), plan.getName(), plan.getDescription(),
                plan.getStatus(), plan.getCreatedAt(), plan.getUpdatedAt());
    }
}
