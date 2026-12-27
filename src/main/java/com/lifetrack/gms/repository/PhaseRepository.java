package com.lifetrack.gms.repository;

import com.lifetrack.gms.entity.Phase;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhaseRepository extends JpaRepository<Phase, UUID> {
    Optional<Phase> findByIdAndUserId(UUID id, String userId);
    Optional<Phase> findByIdAndUserIdAndPlanId(UUID id, String userId, UUID planId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Phase p where p.id = :id and p.userId = :userId and p.plan.id = :planId")
    Optional<Phase> findOwnedForPlanForUpdate(@Param("id") UUID id, @Param("userId") String userId,
                                               @Param("planId") UUID planId);
    Page<Phase> findAllByPlanIdAndUserId(UUID planId, String userId, Pageable pageable);
    List<Phase> findAllByPlanIdAndUserId(UUID planId, String userId);
    void deleteAllByPlanIdAndUserId(UUID planId, String userId);
}
