package com.lifetrack.gms.service.impl;

import com.lifetrack.gms.dto.request.CreatePlanRequest;
import com.lifetrack.gms.dto.request.UpdatePlanRequest;
import com.lifetrack.gms.dto.request.UpdatePlanStatusRequest;
import com.lifetrack.gms.dto.response.PlanResponse;
import com.lifetrack.gms.entity.Goal;
import com.lifetrack.gms.entity.Plan;
import com.lifetrack.gms.enums.PlanStatus;
import com.lifetrack.gms.exception.BadRequestException;
import com.lifetrack.gms.exception.NotFoundException;
import com.lifetrack.gms.repository.*;
import com.lifetrack.gms.security.CurrentUserProvider;
import com.lifetrack.gms.service.PlanService;
import com.lifetrack.gms.util.GmsPaging;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PlanServiceImpl implements PlanService {
    private final GoalRepository goals;
    private final PlanRepository plans;
    private final PlanGoalMembershipRepository memberships;
    private final PhaseRepository phases;
    private final ActionRepository actions;
    private final CurrentUserProvider currentUser;

    public PlanServiceImpl(GoalRepository goals, PlanRepository plans, PlanGoalMembershipRepository memberships,
                           PhaseRepository phases, ActionRepository actions, CurrentUserProvider currentUser) {
        this.goals = goals;
        this.plans = plans;
        this.memberships = memberships;
        this.phases = phases;
        this.actions = actions;
        this.currentUser = currentUser;
    }

    @Override @Transactional
    public PlanResponse create(UUID goalId, CreatePlanRequest request) {
        String userId = currentUser.requireUserId();
        Goal goal = goals.findByIdAndUserId(goalId, userId).orElseThrow(() -> missing("Goal"));
        return PlanResponse.from(plans.save(Plan.create(userId, goal, request.name(), request.description())));
    }

    @Override @Transactional(readOnly = true)
    public PlanResponse get(UUID planId) { return PlanResponse.from(findPlan(planId, currentUser.requireUserId())); }

    @Override @Transactional(readOnly = true)
    public Page<PlanResponse> listByGoal(UUID goalId, int page, int size) {
        String userId = currentUser.requireUserId();
        goals.findByIdAndUserId(goalId, userId).orElseThrow(() -> missing("Goal"));
        return plans.findAllByGoalIdAndUserId(goalId, userId, GmsPaging.build(page, size)).map(PlanResponse::from);
    }

    @Override @Transactional
    public PlanResponse update(UUID planId, UpdatePlanRequest request) {
        Plan plan = findPlan(planId, currentUser.requireUserId());
        plan.updateDetails(request.name(), request.description());
        return PlanResponse.from(plan);
    }

    @Override @Transactional
    public PlanResponse updateStatus(UUID planId, UpdatePlanStatusRequest request) {
        Plan plan = findPlan(planId, currentUser.requireUserId());
        if (request.status() == PlanStatus.ACTIVE) {
            throw new BadRequestException("Use the plan activation operation to activate a Plan");
        }
        plan.changeStatus(request.status());
        return PlanResponse.from(plan);
    }

    @Override @Transactional
    public PlanResponse activate(UUID goalId, UUID planId) {
        String userId = currentUser.requireUserId();
        Goal goal = goals.findOwnedForUpdate(goalId, userId).orElseThrow(() -> missing("Goal"));
        Plan selected = plans.findByIdAndUserId(planId, userId).orElseThrow(() -> missing("Plan"));
        if (!selected.getGoal().getId().equals(goal.getId())) throw missing("Plan");
        plans.findByGoalIdAndUserIdAndStatus(goalId, userId, PlanStatus.ACTIVE).ifPresent(active -> {
            if (!active.getId().equals(planId)) active.changeStatus(PlanStatus.SUPERSEDED);
        });
        selected.changeStatus(PlanStatus.ACTIVE);
        return PlanResponse.from(selected);
    }

    @Override @Transactional
    public void delete(UUID planId) {
        String userId = currentUser.requireUserId();
        Plan plan = findPlan(planId, userId);
        goals.findOwnedForUpdate(plan.getGoal().getId(), userId).orElseThrow(() -> missing("Goal"));
        memberships.deleteAllByPlanIdAndUserId(planId, userId);
        actions.deleteAllByPlanIdAndUserId(planId, userId);
        phases.deleteAllByPlanIdAndUserId(planId, userId);
        plans.delete(plan);
    }

    private Plan findPlan(UUID id, String userId) {
        return plans.findByIdAndUserId(id, userId).orElseThrow(() -> missing("Plan"));
    }

    private NotFoundException missing(String resource) { return new NotFoundException(resource + " not found"); }
}
