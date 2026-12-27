package com.lifetrack.gms.entity;

import jakarta.persistence.*;
import lombok.Getter;

@Getter
@Entity
@Table(name = "phases", uniqueConstraints = @UniqueConstraint(
        name = "uq_phases_plan_name", columnNames = {"plan_id", "name"}), indexes = {
        @Index(name = "ix_phases_plan", columnList = "plan_id"),
        @Index(name = "ix_phases_user", columnList = "user_id")
})
public class Phase extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false, length = 255)
    private String userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false, updatable = false)
    private Plan plan;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "display_order")
    private Integer displayOrder;

    protected Phase() { }

    public static Phase create(String userId, Plan plan, String name, Integer displayOrder) {
        Phase phase = new Phase();
        phase.userId = userId;
        phase.plan = plan;
        phase.name = name;
        phase.displayOrder = displayOrder;
        return phase;
    }

    public void updateDetails(String name, Integer displayOrder) {
        this.name = name;
        this.displayOrder = displayOrder;
    }

    public boolean isOwnedBy(String userId) { return this.userId.equals(userId); }
}
