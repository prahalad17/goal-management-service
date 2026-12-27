package com.lifetrack.gms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGoalRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 10000) String description
) { }
