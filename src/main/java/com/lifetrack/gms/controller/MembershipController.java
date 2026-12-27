package com.lifetrack.gms.controller;

import com.lifetrack.gms.common.dto.response.PageResponse;
import com.lifetrack.gms.dto.request.CreateMembershipRequest;
import com.lifetrack.gms.dto.request.UpdateMembershipRequest;
import com.lifetrack.gms.dto.response.MembershipResponse;
import com.lifetrack.gms.service.MembershipService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class MembershipController {
    private final MembershipService memberships;

    public MembershipController(MembershipService memberships) { this.memberships = memberships; }

    @PostMapping("/plans/{planId}/memberships")
    public ResponseEntity<MembershipResponse> create(@PathVariable UUID planId,
                                                     @Valid @RequestBody CreateMembershipRequest request) {
        MembershipResponse response = memberships.create(planId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/v1/memberships/{id}")
                .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/plans/{planId}/memberships")
    public PageResponse<MembershipResponse> list(@PathVariable UUID planId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        Page<MembershipResponse> result = memberships.listByPlan(planId, page, size);
        return new PageResponse<>(result);
    }

    @GetMapping("/memberships/{membershipId}")
    public MembershipResponse get(@PathVariable UUID membershipId) { return memberships.get(membershipId); }

    @PutMapping("/memberships/{membershipId}")
    public MembershipResponse update(@PathVariable UUID membershipId,
                                     @Valid @RequestBody UpdateMembershipRequest request) {
        return memberships.update(membershipId, request);
    }

    @DeleteMapping("/memberships/{membershipId}")
    public ResponseEntity<Void> delete(@PathVariable UUID membershipId) {
        memberships.delete(membershipId);
        return ResponseEntity.noContent().build();
    }
}
