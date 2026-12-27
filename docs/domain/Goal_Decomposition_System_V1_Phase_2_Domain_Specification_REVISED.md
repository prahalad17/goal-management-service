# Goal Decomposition System — V1
## Phase 2: Formal Domain Specification (Revised)

**Status:** Revised domain baseline, 27 December 2026  
**Supersedes:** Earlier Phase 2 domain specification where it conflicts with this revision.  
**Purpose:** Define technology-independent entities, relationships, cardinalities, invariants and lifecycle semantics for the Plan-based model.

## 1. Domain model

The V1 domain entities are:

1. `Goal`
2. `Plan`
3. `PlanGoalMembership` — association/domain relationship recording that a Goal is a direct sub-goal in a particular Plan
4. `Phase`
5. `Action`

`PlanGoalMembership` does not represent a new kind of Goal. There is no separate `SubGoal` entity. It exists because the same Goal can be included in different Plans and its role as a child is contextual to each Plan.

## 2. Goal

A Goal represents a stable desired outcome. It has one global identity and one global lifecycle status. A Goal may exist without a Plan; such a Goal may be a backlog/unplanned intention or may be pursued informally.

Goal fields at the domain level:
- identity;
- owning User;
- name;
- optional description;
- lifecycle status.

Goal lifecycle statuses: `DRAFT`, `ACTIVE`, `PAUSED`, `ACHIEVED`, `ABANDONED`. The user may change status directly; V1 does not implement a formal transition state machine.

Goal status is global. If a Goal is included in several Plans, all those contexts observe the same status. `ACHIEVED` is explicitly user-controlled. It is not inferred from Plan status, Action completion, or sub-goal completion. A parent Goal and each sub-goal are independently marked by the user.

## 3. Plan

A Plan belongs to exactly one Goal and represents one independent approach/attempt to achieve that Goal.

Cardinality:
- Goal → Plans: `0..N`.
- Plan → owning Goal: exactly `1`.
- At most one Plan belonging to a Goal may be `ACTIVE` at a time.

Plan statuses:
- `DRAFT`
- `ACTIVE`
- `COMPLETED`
- `SUPERSEDED`
- `ABANDONED`

A Plan can be created without sub-goals, Phases or Actions. These are all optional. A Plan may contain any combination of them. Plan status is independent of Goal status. A completed Plan does not automatically achieve the Goal.

Replacing an active Plan is a domain operation: the previous active Plan becomes `SUPERSEDED` and the selected replacement becomes `ACTIVE` in one transaction. If a Plan is discontinued without a replacement, it may become `ABANDONED`. A draft may be prepared while another Plan remains active.

## 4. Plan-specific decomposition

A Plan includes zero or many direct sub-goals through `PlanGoalMembership`.

Cardinality:
- Plan → memberships: `0..N`.
- Membership → Plan: exactly `1`.
- Membership → child Goal: exactly `1`.
- Goal → memberships across Plans: `0..N`.
- A Goal may be included in multiple Plans, including Plans owned by different parent Goals.
- Within one Plan, the same Goal should not be included more than once.

The membership is the plan-specific parent-child relationship. There is no global `Goal.parentGoal`, `Goal.children`, or permanent parent identifier. A Goal's inclusion in a Plan does not transfer ownership of that Goal or its Plans to the parent Plan.

A Goal included as a sub-goal remains a normal Goal and can independently own `0..N` Plans. A parent Plan contains the direct Goal membership only; the child Goal's own Plans are separately owned by that child Goal.

A new Plan's decomposition is independent. No automatic copy, inheritance, or mandatory lineage to previous Plan memberships exists. The user may include an already-achieved Goal as a completed requirement, create new Goals, or omit previous sub-goals. The system does not require the new Plan to explain how a Goal was achieved.

Recursive decomposition must be acyclic: a Goal must not become its own descendant through Plan-specific inclusion relationships. The application/domain service enforces this invariant.

## 5. Phase

A Phase is an optional ordered organizational label owned by exactly one Plan.

Cardinality:
- Plan → Phases: `0..N`.
- Phase → owning Plan: exactly `1`.
- PlanGoalMembership → assigned Phase: `0..1`.
- An assigned Phase must belong to the same Plan as the membership.

A Phase is not a workflow, dependency, gate, progress measure, or lifecycle state. Phase order is organizational only. A Plan may have no Phases. Removing a Phase clears the assignment on memberships in that Plan but does not delete the Goals referenced by those memberships.

## 6. Action

An Action is a minimal executable item owned by exactly one Plan.

Cardinality:
- Plan → Actions: `0..N`.
- Action → owning Plan: exactly `1`.

Action statuses remain `PLANNED`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`, `CANCELLED`. Status is manually controlled. Action completion does not achieve the owning Goal or Plan automatically. Actions in a sub-goal's approach belong to that sub-goal's own Plan, not to the parent Plan.

V1 Action scope excludes schedules, due dates, recurrence, priorities, dependencies, and advanced execution semantics; those belong to the wider Execution Management System.

## 7. Relationship summary

```text
User
 ├── Goals
 │    ├── Plans (0..N)
 │    │    ├── PlanGoalMemberships (0..N) ── references Goal
 │    │    ├── Phases (0..N)
 │    │    └── Actions (0..N)
 │    └── may be referenced by memberships in other Plans
 └── owns all records through the same user context
```

A Goal can both own Plans and be referenced as a sub-goal in other Plans. These are separate relationships.

## 8. Lifecycle and achievement rules

Goal status and Plan status are independent.

- All Actions complete ≠ Plan automatically completed.
- All sub-goals achieved ≠ parent Goal automatically achieved.
- Plan completed ≠ Goal achieved.
- A Goal may be achieved without completing any particular Plan.
- Goal status is a global user decision.
- A sub-goal's achieved status is also global and user-controlled.

No automatic scores, percentages, roll-ups, or lifecycle transitions are introduced.

## 9. Mutation and deletion semantics

### Goal
- Updating a Goal's name, description or status does not rewrite any Plan's decomposition.
- A Goal may be included in multiple Plans.
- Deleting a Goal must not cascade-delete other Goals that reference it through memberships.
- A Goal referenced by retained Plan memberships must not be silently deleted; remove/revise those memberships first or apply an explicit future archival policy.
- Deleting a Goal deletes its own Plans only according to an explicit application operation; it must not delete other Goals referenced by those Plans.

### Plan
- Replacing a Plan changes Plan lifecycle, not Goal identity or Goal status.
- Deleting a Plan removes its memberships, owned Phases and Actions, but never deletes the Goal records referenced by its memberships.
- Historical Plans should normally be retained rather than deleted.

### Phase
- Deleting a Phase clears assignments from memberships in that Plan; it does not delete Goals or Actions.

### Action
- Deleting an Action does not affect its Plan or Goal.

## 10. Domain invariants

- **G-01:** Every Goal belongs to exactly one User.
- **G-02:** Goal lifecycle status is global and user-controlled.
- **G-03:** A Goal may exist with zero Plans.
- **P-01:** Every Plan belongs to exactly one Goal.
- **P-02:** A Goal may own multiple Plans.
- **P-03:** At most one Plan per Goal is `ACTIVE`.
- **P-04:** Plan status does not determine Goal status.
- **D-01:** Decomposition is represented by PlanGoalMembership, not a global Goal parent field.
- **D-02:** A membership references exactly one Plan and one Goal.
- **D-03:** A Goal may be included in multiple Plans.
- **D-04:** A Goal cannot be included more than once in the same Plan.
- **D-05:** Recursive decomposition must be acyclic.
- **D-06:** A child Goal remains independently owned and may own Plans.
- **PH-01:** Every Phase belongs to exactly one Plan.
- **PH-02:** A membership may have zero or one assigned Phase.
- **PH-03:** An assigned Phase must belong to the membership's Plan.
- **A-01:** Every Action belongs to exactly one Plan.
- **A-02:** Action status is independent of Goal and Plan status.
- **A-03:** Actions and Phases are optional in a Plan.
- **U-01:** All related records must belong to the same User.

## 11. Explicit V1 exclusions

V1 does not include Goal versioning, detailed change audit, Plan comparison engine, automatic carry-forward, Plan feasibility scoring, automatic Goal achievement, automatic progress percentages, Action scheduling, dependencies, or workflow enforcement. Historical Plans provide source material for future human/AI analysis, but comparison and inference are not required domain behavior.

## 12. Worked example

```text
Goal A: Get a good job (status set by user)
├── Plan A1: SUPERSEDED
│   ├── Goal B: Learn Java
│   └── Goal C: Learn Python
└── Plan A2: ACTIVE
    ├── Goal D: Learn Python (may already be ACHIEVED globally)
    ├── Goal E: Learn system design
    └── Goal F: Build AI applications

Goal E independently owns Plan E1, Plan E2, ...
```

Plan A2 does not need to reference Plan A1. If Goal D is already achieved, its global status is shown as achieved in Plan A2. Goal A remains unachieved until the user explicitly changes its status.

## 13. Next technical stages

Phase 3A must persist `goals`, `plans`, `plan_goal_memberships`, `phases`, and `actions`. Phase 3B must model the same relationships in Java/JPA and enforce transactional/domain invariants in services. The implementation must not reintroduce a global `Goal.parent_id` or Goal-owned Phase/Action collections.
