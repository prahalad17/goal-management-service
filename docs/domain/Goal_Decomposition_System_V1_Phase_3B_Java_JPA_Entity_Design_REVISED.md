# Goal Decomposition System — V1
## Phase 3B: Java / JPA Entity Design (Revised)

**Status:** Revised Java/JPA baseline, 27 December 2026  
**Supersedes:** Earlier Phase 3B entity design where it conflicts with this revision.  
**Technology context:** Existing Spring Boot application, existing `BaseEntity`, existing `User`, Java `Long` identity.

## 1. Entity model

The revised JPA model contains:

- `Goal`
- `Plan`
- `PlanGoalMembership`
- `Phase`
- `Action`

`PlanGoalMembership` is an association entity representing the inclusion of an existing Goal as a direct sub-goal in one Plan. It is not a `SubGoal` domain type.

```text
Goal 1 ─── * Plan
Plan 1 ─── * PlanGoalMembership * ─── 1 Goal
Plan 1 ─── * Phase
Plan 1 ─── * Action
PlanGoalMembership * ─── 0..1 Phase (same Plan)
```

## 2. Goal entity

Responsibilities:
- represent the stable desired outcome;
- own zero or many Plans;
- expose one global lifecycle status;
- remain independently referenceable as a sub-goal in many Plans.

Conceptual mapping:

```java
@Entity
@Table(name = "goals")
public class Goal extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GoalStatus status;

    @OneToMany(mappedBy = "goal")
    private List<Plan> plans = new ArrayList<>();
}
```

Do not add `parentGoal`, `children`, `assignedPhase`, `ownedPhases`, or `actions` to Goal. These relationships are Plan-specific after this revision.

Goal creation must not require a Plan. A Goal may be created as a backlog/unplanned item. Goal status values remain `DRAFT`, `ACTIVE`, `PAUSED`, `ACHIEVED`, `ABANDONED`.

## 3. Plan entity

A Plan belongs to exactly one Goal and stores one independent approach to achieving it.

Conceptual mapping:

```java
@Entity
@Table(name = "plans")
public class Plan extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Goal goal;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlanStatus status;

    @OneToMany(mappedBy = "plan")
    private List<PlanGoalMembership> subGoals = new ArrayList<>();

    @OneToMany(mappedBy = "plan")
    private List<Phase> phases = new ArrayList<>();

    @OneToMany(mappedBy = "plan")
    private List<Action> actions = new ArrayList<>();
}
```

All collections should be encapsulated. Prefer aggregate methods and service operations over public mutable collection access. A Plan may have zero sub-goals, Phases and Actions.

Plan statuses: `DRAFT`, `ACTIVE`, `COMPLETED`, `SUPERSEDED`, `ABANDONED`.

## 4. PlanGoalMembership entity

This entity records that an existing Goal is included as a direct sub-goal in a particular Plan. It allows the same Goal to be reused in different Plans without duplicating Goal identity or storing a global parent pointer.

Conceptual mapping:

```java
@Entity
@Table(
    name = "plan_goal_memberships",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_plan_child_goal",
        columnNames = {"plan_id", "child_goal_id"}
    )
)
public class PlanGoalMembership extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Plan plan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "child_goal_id")
    private Goal childGoal;

    @ManyToOne(fetch = FetchType.LAZY)
    private Phase phase;

    private Integer displayOrder;
}
```

The actual JPA column names and uniqueness declaration should match the finalized naming strategy. If same-Plan Phase integrity is implemented with a composite database FK, map it consistently; otherwise enforce it in the transactional service.

A membership is not an independently planned Goal. The referenced `Goal` owns its own Plans. The parent Plan does not own or cascade into the child Goal's Plans.

## 5. Phase entity

A Phase belongs to exactly one Plan:

```java
@Entity
@Table(
    name = "phases",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_plan_phase_name",
        columnNames = {"plan_id", "name"}
    )
)
public class Phase extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Plan plan;

    @Column(nullable = false, length = 255)
    private String name;

    private Integer displayOrder;
}
```

A membership may optionally reference a Phase, but the Phase must belong to the same Plan. Phase is organizational only; it does not enforce workflow or achievement.

## 6. Action entity

An Action belongs to exactly one Plan:

```java
@Entity
@Table(name = "actions")
public class Action extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Plan plan;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ActionStatus status;
}
```

Action statuses remain `PLANNED`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`, `CANCELLED`. No scheduling, recurrence, due date, priority, dependency or advanced execution fields are added here.

## 7. Enums and ownership

```java
public enum GoalStatus {
    DRAFT, ACTIVE, PAUSED, ACHIEVED, ABANDONED
}

public enum PlanStatus {
    DRAFT, ACTIVE, COMPLETED, SUPERSEDED, ABANDONED
}

public enum ActionStatus {
    PLANNED, IN_PROGRESS, ON_HOLD, COMPLETED, CANCELLED
}
```

Persist enums using `EnumType.STRING`. Every entity retains the existing mandatory `User` relationship and `BaseEntity` identity/audit behavior.

## 8. Transactional domain operations

The entity layer should protect local invariants where practical. Cross-record rules belong in application/domain services and must run transactionally.

### Create Goal

Create Goal without requiring a Plan. Do not create implicit/default Plans, Phases or Actions.

### Create Plan

Associate exactly one owning Goal. A Plan may start as `DRAFT`. It may have no memberships, Phases or Actions.

### Activate / replace Plan

Within one transaction:
1. Load and lock the owning Goal or otherwise serialize Plan activation for that Goal.
2. Verify the requested Plan belongs to that Goal.
3. Change any existing `ACTIVE` Plan to `SUPERSEDED` when replacement is intended.
4. Set the selected Plan to `ACTIVE`.
5. Commit atomically.

Enforce at most one active Plan per Goal. Do not change Goal status automatically.

### Add sub-goal to Plan

Create a `PlanGoalMembership` referencing an existing Goal. Verify same User, no duplicate membership in the Plan, and no recursive decomposition cycle. Do not clone the Goal. Do not transfer ownership of its Plans.

### Assign Phase

Verify that the Phase belongs to the same Plan as the membership. Phase assignment is stored on the membership, not on Goal.

### Add Action / Phase

Verify the target Plan and User. Action and Phase ownership is Plan, not Goal.

## 9. Lifecycle and status boundaries

Goal status is global and user-controlled. Plan status is independent. Action status is independently controlled. No entity listener, cascade callback, or service should automatically infer Goal achievement from completed Actions, completed sub-goals, or Plan completion.

A child Goal's `ACHIEVED` status is global. If the same Goal is included in multiple Plans, each context observes that same status.

## 10. Cascade and deletion policy

- Goal → Plans: owned relationship; deleting a Goal requires an explicit operation and must not delete other Goals referenced in its Plans.
- Plan → memberships, Phases, Actions: owned dependent records; Plan deletion may remove these records.
- Membership → child Goal: reference only; never cascade persist/remove to the Goal.
- Membership → Phase: optional reference; Phase deletion clears assignment.
- Phase/Action do not cascade to Goal.

Historical Plans should normally be retained by changing status to `SUPERSEDED` or `ABANDONED`, not physically deleted.

## 11. JPA implementation guidance

- Use protected no-argument constructors.
- Use static factories or constructors that enforce required relationships.
- Avoid public setters for ownership and lifecycle fields.
- Encapsulate collections; expose unmodifiable views or query methods.
- Use `LAZY` for `ManyToOne` and collection associations unless a measured use case requires otherwise.
- Avoid serializing bidirectional entity graphs directly; use DTOs.
- Use explicit service-layer transactions for Plan activation/replacement and decomposition validation.
- Ensure all linked entities belong to the same User.
- Do not cascade remove from a membership to its referenced Goal.

## 12. Removed mappings from the previous design

Do not retain these old mappings:

- `Goal.parent` / `Goal.children`;
- `Goal.assignedPhase` / `Goal.ownedPhases`;
- `Goal.actions`;
- `Phase.goal`;
- `Action.goal`.

Replace them with:

- `Goal.plans`;
- `Plan.goal`;
- `Plan.subGoals` through `PlanGoalMembership`;
- `Plan.phases` and `Phase.plan`;
- `Plan.actions` and `Action.plan`.

## 13. Final implementation checklist

- [ ] Goal can be created without a Plan.
- [ ] Goal owns multiple Plans.
- [ ] At most one Plan per Goal can be active.
- [ ] Plan contains optional memberships, Phases and Actions.
- [ ] Membership references an existing Goal and is unique per Plan/Goal pair.
- [ ] A referenced Goal can independently own Plans.
- [ ] Same-Plan Phase assignment is validated.
- [ ] Recursive decomposition cycles are rejected.
- [ ] Goal status remains global and manually controlled.
- [ ] Plan completion/replacement does not alter Goal status.
- [ ] User ownership is consistent across all relationships.
- [ ] Historical Plans are retained.
