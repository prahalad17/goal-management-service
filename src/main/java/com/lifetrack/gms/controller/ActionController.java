package com.lifetrack.gms.controller;

import com.lifetrack.gms.common.dto.response.PageResponse;
import com.lifetrack.gms.dto.request.CreateActionRequest;
import com.lifetrack.gms.dto.request.UpdateActionRequest;
import com.lifetrack.gms.dto.request.UpdateActionStatusRequest;
import com.lifetrack.gms.dto.response.ActionResponse;
import com.lifetrack.gms.service.ActionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ActionController {
    private final ActionService actions;

    public ActionController(ActionService actions) { this.actions = actions; }

    @PostMapping("/plans/{planId}/actions")
    public ResponseEntity<ActionResponse> create(@PathVariable UUID planId, @Valid @RequestBody CreateActionRequest request) {
        ActionResponse response = actions.create(planId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/v1/actions/{id}")
                .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/plans/{planId}/actions")
    public PageResponse<ActionResponse> list(@PathVariable UUID planId,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        Page<ActionResponse> result = actions.listByPlan(planId, page, size);
        return new PageResponse<>(result);
    }

    @GetMapping("/actions/{actionId}")
    public ActionResponse get(@PathVariable UUID actionId) { return actions.get(actionId); }

    @PutMapping("/actions/{actionId}")
    public ActionResponse update(@PathVariable UUID actionId, @Valid @RequestBody UpdateActionRequest request) {
        return actions.update(actionId, request);
    }

    @PatchMapping("/actions/{actionId}/status")
    public ActionResponse updateStatus(@PathVariable UUID actionId,
                                       @Valid @RequestBody UpdateActionStatusRequest request) {
        return actions.updateStatus(actionId, request);
    }

    @DeleteMapping("/actions/{actionId}")
    public ResponseEntity<Void> delete(@PathVariable UUID actionId) {
        actions.delete(actionId);
        return ResponseEntity.noContent().build();
    }
}
