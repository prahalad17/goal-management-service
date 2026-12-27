package com.lifetrack.gms.repository;

import com.lifetrack.gms.entity.Goal;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface GoalRepository extends JpaRepository<Goal, UUID> {
    Optional<Goal> findByIdAndUserId(UUID id, String userId);
    Page<Goal> findAllByUserId(String userId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Goal g where g.id = :id and g.userId = :userId")
    Optional<Goal> findOwnedForUpdate(@Param("id") UUID id, @Param("userId") String userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Goal g where g.userId = :userId order by g.id")
    List<Goal> lockAllOwned(@Param("userId") String userId);
}
