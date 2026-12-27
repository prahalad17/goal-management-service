package com.lifetrack.gms.repository;

import com.lifetrack.gms.entity.Action;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ActionRepository extends JpaRepository<Action, UUID> {
    Optional<Action> findByIdAndUserId(UUID id, String userId);
    Optional<Action> findByIdAndUserIdAndPlanId(UUID id, String userId, UUID planId);
    Page<Action> findAllByPlanIdAndUserId(UUID planId, String userId, Pageable pageable);
    void deleteAllByPlanIdAndUserId(UUID planId, String userId);
}
