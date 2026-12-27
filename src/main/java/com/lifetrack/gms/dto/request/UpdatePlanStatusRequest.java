package com.lifetrack.gms.dto.request;

import com.lifetrack.gms.enums.PlanStatus;
import jakarta.validation.constraints.NotNull;

public record UpdatePlanStatusRequest(@NotNull PlanStatus status) { }
