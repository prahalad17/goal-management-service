package com.lifetrack.gms.service.impl;

import com.lifetrack.gms.dto.request.CreateGoalRequest;
import com.lifetrack.gms.dto.request.UpdateGoalRequest;
import com.lifetrack.gms.dto.request.UpdateGoalStatusRequest;
import com.lifetrack.gms.dto.response.GoalResponse;
import com.lifetrack.gms.entity.Goal;
import com.lifetrack.gms.entity.Plan;
import com.lifetrack.gms.exception.BusinessException;
import com.lifetrack.gms.exception.NotFoundException;
import com.lifetrack.gms.repository.*;
import com.lifetrack.gms.security.CurrentUserProvider;
import com.lifetrack.gms.service.GoalService;
import com.lifetrack.gms.util.GmsPaging;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class GoalServiceImpl implements GoalService {
    private final GoalRepository goals;
    private final PlanRepository plans;
    private final PlanGoalMembershipRepository memberships;
    private final PhaseRepository phases;
    private final ActionRepository actions;
    private final CurrentUserProvider currentUser;

    public GoalServiceImpl(GoalRepository goals, PlanRepository plans, PlanGoalMembershipRepository memberships,
                           PhaseRepository phases, ActionRepository actions, CurrentUserProvider currentUser) {
        this.goals = goals;
        this.plans = plans;
        this.memberships = memberships;
        this.phases = phases;
        this.actions = actions;
        this.currentUser = currentUser;
    }

    @Override @Transactional
    public GoalResponse create(CreateGoalRequest request) {
        return GoalResponse.from(goals.save(Goal.create(currentUser.requireUserId(), request.name(), request.description())));
    }

    @Override @Transactional(readOnly = true)
    public GoalResponse get(UUID goalId) { return GoalResponse.from(findGoal(goalId, currentUser.requireUserId())); }

    @Override @Transactional(readOnly = true)
    public Page<GoalResponse> list(int page, int size) {
        return goals.findAllByUserId(currentUser.requireUserId(), GmsPaging.build(page, size)).map(GoalResponse::from);
    }

    @Override @Transactional
    public GoalResponse update(UUID goalId, UpdateGoalRequest request) {
        Goal goal = findGoal(goalId, currentUser.requireUserId());
        goal.updateDetails(request.name(), request.description());
        return GoalResponse.from(goal);
    }

    @Override @Transactional
    public GoalResponse updateStatus(UUID goalId, UpdateGoalStatusRequest request) {
        Goal goal = findGoal(goalId, currentUser.requireUserId());
        goal.changeStatus(request.status());
        return GoalResponse.from(goal);
    }

    @Override @Transactional
    public void delete(UUID goalId) {
        String userId = currentUser.requireUserId();
        Goal goal = goals.findOwnedForUpdate(goalId, userId).orElseThrow(() -> missing("Goal"));
        if (memberships.countByChildGoalIdAndUserId(goalId, userId) > 0) {
            throw new BusinessException("Goal is referenced by a Plan; remove those memberships before deleting it");
        }
        for (Plan plan : plans.findAllByGoalIdAndUserId(goalId, userId)) {
            memberships.deleteAllByPlanIdAndUserId(plan.getId(), userId);
            actions.deleteAllByPlanIdAndUserId(plan.getId(), userId);
            phases.deleteAllByPlanIdAndUserId(plan.getId(), userId);
            plans.delete(plan);
        }
        goals.delete(goal);
    }

    private Goal findGoal(UUID id, String userId) {
        return goals.findByIdAndUserId(id, userId).orElseThrow(() -> missing("Goal"));
    }

    private NotFoundException missing(String resource) { return new NotFoundException(resource + " not found"); }
}
