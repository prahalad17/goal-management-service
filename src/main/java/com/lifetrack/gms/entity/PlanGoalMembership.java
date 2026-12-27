package com.lifetrack.gms.entity;

import jakarta.persistence.*;
import lombok.Getter;

@Getter
@Entity
@Table(name = "plan_goal_memberships", uniqueConstraints = @UniqueConstraint(
        name = "uq_membership_plan_child", columnNames = {"plan_id", "child_goal_id"}), indexes = {
        @Index(name = "ix_memberships_plan", columnList = "plan_id"),
        @Index(name = "ix_memberships_child_goal", columnList = "child_goal_id"),
        @Index(name = "ix_memberships_user", columnList = "user_id")
})
public class PlanGoalMembership extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false, length = 255)
    private String userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false, updatable = false)
    private Plan plan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "child_goal_id", nullable = false, updatable = false)
    private Goal childGoal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phase_id")
    private Phase phase;

    @Column(name = "display_order")
    private Integer displayOrder;

    protected PlanGoalMembership() { }

    public static PlanGoalMembership create(String userId, Plan plan, Goal childGoal, Integer displayOrder) {
        PlanGoalMembership membership = new PlanGoalMembership();
        membership.userId = userId;
        membership.plan = plan;
        membership.childGoal = childGoal;
        membership.displayOrder = displayOrder;
        return membership;
    }

    public void updateDetails(Integer displayOrder, Phase phase) {
        this.displayOrder = displayOrder;
        this.phase = phase;
    }

    public void assignPhase(Phase phase) { this.phase = phase; }
    public boolean isOwnedBy(String userId) { return this.userId.equals(userId); }
}
