package com.lifetrack.gms.dto.response;

import com.lifetrack.gms.entity.PlanGoalMembership;

import java.time.Instant;
import java.util.UUID;

public record MembershipResponse(UUID id, UUID planId, UUID childGoalId, UUID phaseId, Integer displayOrder,
                                 Instant createdAt, Instant updatedAt) {
    public static MembershipResponse from(PlanGoalMembership membership) {
        return new MembershipResponse(membership.getId(), membership.getPlan().getId(),
                membership.getChildGoal().getId(), membership.getPhase() == null ? null : membership.getPhase().getId(),
                membership.getDisplayOrder(), membership.getCreatedAt(), membership.getUpdatedAt());
    }
}
