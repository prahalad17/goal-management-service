package com.lifetrack.gms.service.impl;

import com.lifetrack.gms.dto.request.CreateMembershipRequest;
import com.lifetrack.gms.dto.request.UpdateMembershipRequest;
import com.lifetrack.gms.dto.response.MembershipResponse;
import com.lifetrack.gms.entity.Goal;
import com.lifetrack.gms.entity.Phase;
import com.lifetrack.gms.entity.Plan;
import com.lifetrack.gms.entity.PlanGoalMembership;
import com.lifetrack.gms.exception.BusinessException;
import com.lifetrack.gms.exception.NotFoundException;
import com.lifetrack.gms.repository.GoalRepository;
import com.lifetrack.gms.repository.PhaseRepository;
import com.lifetrack.gms.repository.PlanGoalMembershipRepository;
import com.lifetrack.gms.repository.PlanRepository;
import com.lifetrack.gms.security.CurrentUserProvider;
import com.lifetrack.gms.service.MembershipService;
import com.lifetrack.gms.util.GmsPaging;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class MembershipServiceImpl implements MembershipService {
    private final PlanRepository plans;
    private final GoalRepository goals;
    private final PhaseRepository phases;
    private final PlanGoalMembershipRepository memberships;
    private final CurrentUserProvider currentUser;

    public MembershipServiceImpl(PlanRepository plans, GoalRepository goals, PhaseRepository phases,
                                 PlanGoalMembershipRepository memberships, CurrentUserProvider currentUser) {
        this.plans = plans;
        this.goals = goals;
        this.phases = phases;
        this.memberships = memberships;
        this.currentUser = currentUser;
    }

    @Override @Transactional
    public MembershipResponse create(UUID planId, CreateMembershipRequest request) {
        String userId = currentUser.requireUserId();
        goals.lockAllOwned(userId);
        Plan plan = findPlan(planId, userId);
        Goal child = goals.findByIdAndUserId(request.childGoalId(), userId).orElseThrow(() -> missing("Goal"));
        if (memberships.existsByPlanIdAndChildGoalIdAndUserId(planId, child.getId(), userId)) {
            throw new BusinessException("Goal is already included in this Plan");
        }
        if (wouldCreateCycle(userId, plan.getGoal().getId(), child.getId())) {
            throw new BusinessException("Plan membership would create a recursive Goal decomposition cycle");
        }
        return MembershipResponse.from(memberships.save(
                PlanGoalMembership.create(userId, plan, child, request.displayOrder())));
    }

    @Override @Transactional(readOnly = true)
    public MembershipResponse get(UUID membershipId) {
        return MembershipResponse.from(findMembership(membershipId, currentUser.requireUserId()));
    }

    @Override @Transactional(readOnly = true)
    public Page<MembershipResponse> listByPlan(UUID planId, int page, int size) {
        String userId = currentUser.requireUserId();
        findPlan(planId, userId);
        return memberships.findAllByPlanIdAndUserId(planId, userId, GmsPaging.build(page, size))
                .map(MembershipResponse::from);
    }

    @Override @Transactional
    public MembershipResponse update(UUID membershipId, UpdateMembershipRequest request) {
        String userId = currentUser.requireUserId();
        PlanGoalMembership membership = findMembership(membershipId, userId);
        Phase phase = request.phaseId() == null ? null : phases
                .findOwnedForPlanForUpdate(request.phaseId(), userId, membership.getPlan().getId())
                .orElseThrow(() -> missing("Phase"));
        membership.updateDetails(request.displayOrder(), phase);
        return MembershipResponse.from(membership);
    }

    @Override @Transactional
    public void delete(UUID membershipId) {
        memberships.delete(findMembership(membershipId, currentUser.requireUserId()));
    }

    private boolean wouldCreateCycle(String userId, UUID parentGoalId, UUID childGoalId) {
        if (parentGoalId.equals(childGoalId)) return true;
        Map<UUID, List<UUID>> graph = new HashMap<>();
        for (Object[] edge : memberships.findDecompositionEdges(userId)) {
            UUID parent = (UUID) edge[0];
            UUID child = (UUID) edge[1];
            graph.computeIfAbsent(parent, ignored -> new ArrayList<>()).add(child);
        }
        Set<UUID> visited = new HashSet<>();
        Deque<UUID> pending = new ArrayDeque<>();
        pending.push(childGoalId);
        while (!pending.isEmpty()) {
            UUID current = pending.pop();
            if (current.equals(parentGoalId)) return true;
            if (visited.add(current)) graph.getOrDefault(current, List.of()).forEach(pending::push);
        }
        return false;
    }

    private Plan findPlan(UUID id, String userId) {
        return plans.findByIdAndUserId(id, userId).orElseThrow(() -> missing("Plan"));
    }

    private PlanGoalMembership findMembership(UUID id, String userId) {
        return memberships.findByIdAndUserId(id, userId).orElseThrow(() -> missing("Plan membership"));
    }

    private NotFoundException missing(String resource) { return new NotFoundException(resource + " not found"); }
}
