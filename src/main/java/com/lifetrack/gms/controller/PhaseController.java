package com.lifetrack.gms.controller;

import com.lifetrack.gms.common.dto.response.PageResponse;
import com.lifetrack.gms.dto.request.CreatePhaseRequest;
import com.lifetrack.gms.dto.request.UpdatePhaseRequest;
import com.lifetrack.gms.dto.response.PhaseResponse;
import com.lifetrack.gms.service.PhaseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PhaseController {
    private final PhaseService phases;

    public PhaseController(PhaseService phases) { this.phases = phases; }

    @PostMapping("/plans/{planId}/phases")
    public ResponseEntity<PhaseResponse> create(@PathVariable UUID planId, @Valid @RequestBody CreatePhaseRequest request) {
        PhaseResponse response = phases.create(planId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/v1/phases/{id}")
                .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/plans/{planId}/phases")
    public PageResponse<PhaseResponse> list(@PathVariable UUID planId,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        Page<PhaseResponse> result = phases.listByPlan(planId, page, size);
        return new PageResponse<>(result);
    }

    @GetMapping("/phases/{phaseId}")
    public PhaseResponse get(@PathVariable UUID phaseId) { return phases.get(phaseId); }

    @PutMapping("/phases/{phaseId}")
    public PhaseResponse update(@PathVariable UUID phaseId, @Valid @RequestBody UpdatePhaseRequest request) {
        return phases.update(phaseId, request);
    }

    @DeleteMapping("/phases/{phaseId}")
    public ResponseEntity<Void> delete(@PathVariable UUID phaseId) {
        phases.delete(phaseId);
        return ResponseEntity.noContent().build();
    }
}
