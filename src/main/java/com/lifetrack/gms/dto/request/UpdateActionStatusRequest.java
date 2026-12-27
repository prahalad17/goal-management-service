package com.lifetrack.gms.dto.request;

import com.lifetrack.gms.enums.ActionStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateActionStatusRequest(@NotNull ActionStatus status) { }
