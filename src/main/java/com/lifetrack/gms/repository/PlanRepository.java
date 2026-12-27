package com.lifetrack.gms.repository;

import com.lifetrack.gms.entity.Plan;
import com.lifetrack.gms.enums.PlanStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanRepository extends JpaRepository<Plan, UUID> {
    Optional<Plan> findByIdAndUserId(UUID id, String userId);
    Page<Plan> findAllByGoalIdAndUserId(UUID goalId, String userId, Pageable pageable);
    List<Plan> findAllByGoalIdAndUserId(UUID goalId, String userId);
    Optional<Plan> findByGoalIdAndUserIdAndStatus(UUID goalId, String userId, PlanStatus status);
}
