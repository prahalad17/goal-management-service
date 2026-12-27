package com.lifetrack.gms.service.impl;

import com.lifetrack.gms.dto.request.CreatePhaseRequest;
import com.lifetrack.gms.dto.request.UpdatePhaseRequest;
import com.lifetrack.gms.dto.response.PhaseResponse;
import com.lifetrack.gms.entity.Phase;
import com.lifetrack.gms.entity.Plan;
import com.lifetrack.gms.repository.PhaseRepository;
import com.lifetrack.gms.repository.PlanGoalMembershipRepository;
import com.lifetrack.gms.repository.PlanRepository;
import com.lifetrack.gms.security.CurrentUserProvider;
import com.lifetrack.gms.service.PhaseService;
import com.lifetrack.gms.util.GmsPaging;
import com.lifetrack.gms.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PhaseServiceImpl implements PhaseService {
    private final PlanRepository plans;
    private final PhaseRepository phases;
    private final PlanGoalMembershipRepository memberships;
    private final CurrentUserProvider currentUser;

    public PhaseServiceImpl(PlanRepository plans, PhaseRepository phases,
                            PlanGoalMembershipRepository memberships, CurrentUserProvider currentUser) {
        this.plans = plans;
        this.phases = phases;
        this.memberships = memberships;
        this.currentUser = currentUser;
    }

    @Override @Transactional
    public PhaseResponse create(UUID planId, CreatePhaseRequest request) {
        String userId = currentUser.requireUserId();
        Plan plan = findPlan(planId, userId);
        return PhaseResponse.from(phases.save(Phase.create(userId, plan, request.name(), request.displayOrder())));
    }

    @Override @Transactional(readOnly = true)
    public PhaseResponse get(UUID phaseId) { return PhaseResponse.from(findPhase(phaseId, currentUser.requireUserId())); }

    @Override @Transactional(readOnly = true)
    public Page<PhaseResponse> listByPlan(UUID planId, int page, int size) {
        String userId = currentUser.requireUserId();
        findPlan(planId, userId);
        return phases.findAllByPlanIdAndUserId(planId, userId, GmsPaging.build(page, size)).map(PhaseResponse::from);
    }

    @Override @Transactional
    public PhaseResponse update(UUID phaseId, UpdatePhaseRequest request) {
        Phase phase = findPhase(phaseId, currentUser.requireUserId());
        phase.updateDetails(request.name(), request.displayOrder());
        return PhaseResponse.from(phase);
    }

    @Override @Transactional
    public void delete(UUID phaseId) {
        String userId = currentUser.requireUserId();
        Phase phase = phases.findByIdAndUserId(phaseId, userId).orElseThrow(() -> missing("Phase"));
        phase = phases.findOwnedForPlanForUpdate(phaseId, userId, phase.getPlan().getId())
                .orElseThrow(() -> missing("Phase"));
        memberships.findAllByPhaseIdAndUserId(phaseId, userId).forEach(membership -> membership.assignPhase(null));
        phases.delete(phase);
    }

    private Plan findPlan(UUID id, String userId) {
        return plans.findByIdAndUserId(id, userId).orElseThrow(() -> missing("Plan"));
    }

    private Phase findPhase(UUID id, String userId) {
        return phases.findByIdAndUserId(id, userId).orElseThrow(() -> missing("Phase"));
    }

    private NotFoundException missing(String resource) { return new NotFoundException(resource + " not found"); }
}
