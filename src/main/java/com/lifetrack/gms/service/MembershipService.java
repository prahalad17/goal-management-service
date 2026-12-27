package com.lifetrack.gms.service;

import com.lifetrack.gms.dto.request.CreateMembershipRequest;
import com.lifetrack.gms.dto.request.UpdateMembershipRequest;
import com.lifetrack.gms.dto.response.MembershipResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface MembershipService {
    MembershipResponse create(UUID planId, CreateMembershipRequest request);
    MembershipResponse get(UUID membershipId);
    Page<MembershipResponse> listByPlan(UUID planId, int page, int size);
    MembershipResponse update(UUID membershipId, UpdateMembershipRequest request);
    void delete(UUID membershipId);
}
