package com.lifetrack.gms.service.impl;

import com.lifetrack.gms.dto.request.CreateActionRequest;
import com.lifetrack.gms.dto.request.UpdateActionRequest;
import com.lifetrack.gms.dto.request.UpdateActionStatusRequest;
import com.lifetrack.gms.dto.response.ActionResponse;
import com.lifetrack.gms.entity.Action;
import com.lifetrack.gms.entity.Plan;
import com.lifetrack.gms.exception.NotFoundException;
import com.lifetrack.gms.repository.ActionRepository;
import com.lifetrack.gms.repository.PlanRepository;
import com.lifetrack.gms.security.CurrentUserProvider;
import com.lifetrack.gms.service.ActionService;
import com.lifetrack.gms.util.GmsPaging;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ActionServiceImpl implements ActionService {
    private final PlanRepository plans;
    private final ActionRepository actions;
    private final CurrentUserProvider currentUser;

    public ActionServiceImpl(PlanRepository plans, ActionRepository actions, CurrentUserProvider currentUser) {
        this.plans = plans;
        this.actions = actions;
        this.currentUser = currentUser;
    }

    @Override @Transactional
    public ActionResponse create(UUID planId, CreateActionRequest request) {
        String userId = currentUser.requireUserId();
        Plan plan = findPlan(planId, userId);
        return ActionResponse.from(actions.save(Action.create(userId, plan, request.name())));
    }

    @Override @Transactional(readOnly = true)
    public ActionResponse get(UUID actionId) { return ActionResponse.from(findAction(actionId, currentUser.requireUserId())); }

    @Override @Transactional(readOnly = true)
    public Page<ActionResponse> listByPlan(UUID planId, int page, int size) {
        String userId = currentUser.requireUserId();
        findPlan(planId, userId);
        return actions.findAllByPlanIdAndUserId(planId, userId, GmsPaging.build(page, size)).map(ActionResponse::from);
    }

    @Override @Transactional
    public ActionResponse update(UUID actionId, UpdateActionRequest request) {
        Action action = findAction(actionId, currentUser.requireUserId());
        action.updateName(request.name());
        return ActionResponse.from(action);
    }

    @Override @Transactional
    public ActionResponse updateStatus(UUID actionId, UpdateActionStatusRequest request) {
        Action action = findAction(actionId, currentUser.requireUserId());
        action.changeStatus(request.status());
        return ActionResponse.from(action);
    }

    @Override @Transactional
    public void delete(UUID actionId) { actions.delete(findAction(actionId, currentUser.requireUserId())); }

    private Plan findPlan(UUID id, String userId) {
        return plans.findByIdAndUserId(id, userId).orElseThrow(() -> missing("Plan"));
    }

    private Action findAction(UUID id, String userId) {
        return actions.findByIdAndUserId(id, userId).orElseThrow(() -> missing("Action"));
    }

    private NotFoundException missing(String resource) { return new NotFoundException(resource + " not found"); }
}
