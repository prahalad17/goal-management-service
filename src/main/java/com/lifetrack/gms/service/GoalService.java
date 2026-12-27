package com.lifetrack.gms.service;

import com.lifetrack.gms.dto.request.CreateGoalRequest;
import com.lifetrack.gms.dto.request.UpdateGoalRequest;
import com.lifetrack.gms.dto.request.UpdateGoalStatusRequest;
import com.lifetrack.gms.dto.response.GoalResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface GoalService {
    GoalResponse create(CreateGoalRequest request);
    GoalResponse get(UUID goalId);
    Page<GoalResponse> list(int page, int size);
    GoalResponse update(UUID goalId, UpdateGoalRequest request);
    GoalResponse updateStatus(UUID goalId, UpdateGoalStatusRequest request);
    void delete(UUID goalId);
}
