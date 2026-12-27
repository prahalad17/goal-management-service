package com.lifetrack.gms.entity;

import com.lifetrack.gms.enums.GoalStatus;
import jakarta.persistence.*;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Entity
@Table(name = "goals", indexes = @Index(name = "ix_goals_user", columnList = "user_id"))
public class Goal extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false, length = 255)
    private String userId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GoalStatus status;

    @OneToMany(mappedBy = "goal", fetch = FetchType.LAZY)
    private List<Plan> plans = new ArrayList<>();

    protected Goal() { }

    public static Goal create(String userId, String name, String description) {
        Goal goal = new Goal();
        goal.userId = userId;
        goal.name = name;
        goal.description = description;
        goal.status = GoalStatus.DRAFT;
        return goal;
    }

    public void updateDetails(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public void changeStatus(GoalStatus status) {
        this.status = status;
    }

    public List<Plan> getPlans() {
        return List.copyOf(plans);
    }

    public boolean isOwnedBy(String userId) {
        return this.userId.equals(userId);
    }
}
