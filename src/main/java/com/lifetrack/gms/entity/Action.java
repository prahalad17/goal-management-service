package com.lifetrack.gms.entity;

import com.lifetrack.gms.enums.ActionStatus;
import jakarta.persistence.*;
import lombok.Getter;

@Getter
@Entity
@Table(name = "actions", indexes = {
        @Index(name = "ix_actions_plan", columnList = "plan_id"),
        @Index(name = "ix_actions_user", columnList = "user_id")
})
public class Action extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false, length = 255)
    private String userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false, updatable = false)
    private Plan plan;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ActionStatus status;

    protected Action() { }

    public static Action create(String userId, Plan plan, String name) {
        Action action = new Action();
        action.userId = userId;
        action.plan = plan;
        action.name = name;
        action.status = ActionStatus.PLANNED;
        return action;
    }

    public void updateName(String name) { this.name = name; }
    public void changeStatus(ActionStatus status) { this.status = status; }
    public boolean isOwnedBy(String userId) { return this.userId.equals(userId); }
}
