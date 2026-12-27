package com.lifetrack.gms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateActionRequest(@NotBlank @Size(max = 255) String name) { }
