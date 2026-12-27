package com.lifetrack.gms.entity;

import com.lifetrack.gms.enums.PlanStatus;
import jakarta.persistence.*;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Entity
@Table(name = "plans", indexes = {
        @Index(name = "ix_plans_goal_status", columnList = "goal_id,status"),
        @Index(name = "ix_plans_user", columnList = "user_id")
})
public class Plan extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false, length = 255)
    private String userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id", nullable = false, updatable = false)
    private Goal goal;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlanStatus status;

    @OneToMany(mappedBy = "plan", fetch = FetchType.LAZY)
    private List<PlanGoalMembership> memberships = new ArrayList<>();

    @OneToMany(mappedBy = "plan", fetch = FetchType.LAZY)
    private List<Phase> phases = new ArrayList<>();

    @OneToMany(mappedBy = "plan", fetch = FetchType.LAZY)
    private List<Action> actions = new ArrayList<>();

    protected Plan() { }

    public static Plan create(String userId, Goal goal, String name, String description) {
        Plan plan = new Plan();
        plan.userId = userId;
        plan.goal = goal;
        plan.name = name;
        plan.description = description;
        plan.status = PlanStatus.DRAFT;
        return plan;
    }

    public void updateDetails(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public void changeStatus(PlanStatus status) {
        this.status = status;
    }

    public List<PlanGoalMembership> getMemberships() { return List.copyOf(memberships); }
    public List<Phase> getPhases() { return List.copyOf(phases); }
    public List<Action> getActions() { return List.copyOf(actions); }

    public boolean isOwnedBy(String userId) { return this.userId.equals(userId); }
}
