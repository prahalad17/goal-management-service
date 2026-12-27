package com.lifetrack.gms.dto.request;

import jakarta.validation.constraints.PositiveOrZero;

import java.util.UUID;

public record UpdateMembershipRequest(
        @PositiveOrZero Integer displayOrder,
        UUID phaseId
) { }
