package com.lifetrack.gms.repository;

import com.lifetrack.gms.entity.PlanGoalMembership;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanGoalMembershipRepository extends JpaRepository<PlanGoalMembership, UUID> {
    Optional<PlanGoalMembership> findByIdAndUserId(UUID id, String userId);
    Page<PlanGoalMembership> findAllByPlanIdAndUserId(UUID planId, String userId, Pageable pageable);
    List<PlanGoalMembership> findAllByPlanIdAndUserId(UUID planId, String userId);
    List<PlanGoalMembership> findAllByPhaseIdAndUserId(UUID phaseId, String userId);
    long countByChildGoalIdAndUserId(UUID childGoalId, String userId);
    boolean existsByPlanIdAndChildGoalIdAndUserId(UUID planId, UUID childGoalId, String userId);
    void deleteAllByPlanIdAndUserId(UUID planId, String userId);

    @Query("select p.goal.id, m.childGoal.id from PlanGoalMembership m join m.plan p where p.userId = :userId")
    List<Object[]> findDecompositionEdges(@Param("userId") String userId);
}
