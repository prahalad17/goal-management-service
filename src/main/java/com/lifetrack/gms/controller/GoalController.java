package com.lifetrack.gms.controller;

import com.lifetrack.gms.common.dto.response.PageResponse;
import com.lifetrack.gms.dto.request.CreateGoalRequest;
import com.lifetrack.gms.dto.request.UpdateGoalRequest;
import com.lifetrack.gms.dto.request.UpdateGoalStatusRequest;
import com.lifetrack.gms.dto.response.GoalResponse;
import com.lifetrack.gms.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/goals")
@Validated
public class GoalController {
    private final GoalService goals;

    public GoalController(GoalService goals) { this.goals = goals; }

    @PostMapping
    public ResponseEntity<GoalResponse> create(@Valid @RequestBody CreateGoalRequest request) {
        GoalResponse response = goals.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public PageResponse<GoalResponse> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        Page<GoalResponse> result = goals.list(page, size);
        return new PageResponse<>(result);
    }

    @GetMapping("/{goalId}")
    public GoalResponse get(@PathVariable UUID goalId) { return goals.get(goalId); }

    @PutMapping("/{goalId}")
    public GoalResponse update(@PathVariable UUID goalId, @Valid @RequestBody UpdateGoalRequest request) {
        return goals.update(goalId, request);
    }

    @PatchMapping("/{goalId}/status")
    public GoalResponse updateStatus(@PathVariable UUID goalId, @Valid @RequestBody UpdateGoalStatusRequest request) {
        return goals.updateStatus(goalId, request);
    }

    @DeleteMapping("/{goalId}")
    public ResponseEntity<Void> delete(@PathVariable UUID goalId) {
        goals.delete(goalId);
        return ResponseEntity.noContent().build();
    }
}
