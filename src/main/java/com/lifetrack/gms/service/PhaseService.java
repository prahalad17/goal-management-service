package com.lifetrack.gms.service;

import com.lifetrack.gms.dto.request.CreatePhaseRequest;
import com.lifetrack.gms.dto.request.UpdatePhaseRequest;
import com.lifetrack.gms.dto.response.PhaseResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface PhaseService {
    PhaseResponse create(UUID planId, CreatePhaseRequest request);
    PhaseResponse get(UUID phaseId);
    Page<PhaseResponse> listByPlan(UUID planId, int page, int size);
    PhaseResponse update(UUID phaseId, UpdatePhaseRequest request);
    void delete(UUID phaseId);
}
