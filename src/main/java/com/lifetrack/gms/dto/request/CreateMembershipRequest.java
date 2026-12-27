package com.lifetrack.gms.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.UUID;

public record CreateMembershipRequest(
        @NotNull UUID childGoalId,
        @PositiveOrZero Integer displayOrder
) { }
