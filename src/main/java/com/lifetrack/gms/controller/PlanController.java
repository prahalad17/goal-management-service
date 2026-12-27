package com.lifetrack.gms.controller;

import com.lifetrack.gms.common.dto.response.PageResponse;
import com.lifetrack.gms.dto.request.CreatePlanRequest;
import com.lifetrack.gms.dto.request.UpdatePlanRequest;
import com.lifetrack.gms.dto.request.UpdatePlanStatusRequest;
import com.lifetrack.gms.dto.response.PlanResponse;
import com.lifetrack.gms.service.PlanService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PlanController {
    private final PlanService plans;

    public PlanController(PlanService plans) { this.plans = plans; }

    @PostMapping("/goals/{goalId}/plans")
    public ResponseEntity<PlanResponse> create(@PathVariable UUID goalId, @Valid @RequestBody CreatePlanRequest request) {
        PlanResponse response = plans.create(goalId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/v1/plans/{id}")
                .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/goals/{goalId}/plans")
    public PageResponse<PlanResponse> list(@PathVariable UUID goalId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        Page<PlanResponse> result = plans.listByGoal(goalId, page, size);
        return new PageResponse<>(result);
    }

    @PostMapping("/goals/{goalId}/plans/{planId}/activate")
    public PlanResponse activate(@PathVariable UUID goalId, @PathVariable UUID planId) {
        return plans.activate(goalId, planId);
    }

    @GetMapping("/plans/{planId}")
    public PlanResponse get(@PathVariable UUID planId) { return plans.get(planId); }

    @PutMapping("/plans/{planId}")
    public PlanResponse update(@PathVariable UUID planId, @Valid @RequestBody UpdatePlanRequest request) {
        return plans.update(planId, request);
    }

    @PatchMapping("/plans/{planId}/status")
    public PlanResponse updateStatus(@PathVariable UUID planId, @Valid @RequestBody UpdatePlanStatusRequest request) {
        return plans.updateStatus(planId, request);
    }

    @DeleteMapping("/plans/{planId}")
    public ResponseEntity<Void> delete(@PathVariable UUID planId) {
        plans.delete(planId);
        return ResponseEntity.noContent().build();
    }
}
