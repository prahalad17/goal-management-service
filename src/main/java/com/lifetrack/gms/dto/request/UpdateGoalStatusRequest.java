package com.lifetrack.gms.dto.request;

import com.lifetrack.gms.enums.GoalStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateGoalStatusRequest(@NotNull GoalStatus status) { }
