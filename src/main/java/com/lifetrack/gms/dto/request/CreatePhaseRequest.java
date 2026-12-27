package com.lifetrack.gms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreatePhaseRequest(
        @NotBlank @Size(max = 255) String name,
        @PositiveOrZero Integer displayOrder
) { }
