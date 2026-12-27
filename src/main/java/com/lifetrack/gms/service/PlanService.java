package com.lifetrack.gms.service;

import com.lifetrack.gms.dto.request.CreatePlanRequest;
import com.lifetrack.gms.dto.request.UpdatePlanRequest;
import com.lifetrack.gms.dto.request.UpdatePlanStatusRequest;
import com.lifetrack.gms.dto.response.PlanResponse;
import com.lifetrack.gms.enums.PlanStatus;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface PlanService {
    PlanResponse create(UUID goalId, CreatePlanRequest request);
    PlanResponse get(UUID planId);
    Page<PlanResponse> listByGoal(UUID goalId, int page, int size);
    PlanResponse update(UUID planId, UpdatePlanRequest request);
    PlanResponse updateStatus(UUID planId, UpdatePlanStatusRequest request);
    PlanResponse activate(UUID goalId, UUID planId);
    void delete(UUID planId);
}
