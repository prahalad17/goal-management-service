package com.lifetrack.gms.service;

import com.lifetrack.gms.dto.request.CreateActionRequest;
import com.lifetrack.gms.dto.request.UpdateActionRequest;
import com.lifetrack.gms.dto.request.UpdateActionStatusRequest;
import com.lifetrack.gms.dto.response.ActionResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface ActionService {
    ActionResponse create(UUID planId, CreateActionRequest request);
    ActionResponse get(UUID actionId);
    Page<ActionResponse> listByPlan(UUID planId, int page, int size);
    ActionResponse update(UUID actionId, UpdateActionRequest request);
    ActionResponse updateStatus(UUID actionId, UpdateActionStatusRequest request);
    void delete(UUID actionId);
}
