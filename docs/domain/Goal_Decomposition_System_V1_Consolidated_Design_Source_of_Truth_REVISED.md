# Goal Decomposition System — V1
## Consolidated Design Source of Truth (Revised)

**Revision date:** 27 December 2026  
**Status:** Current authoritative V1 design after Plan-model revision.  
**Supersedes:** Earlier consolidated source of truth wherever it conflicts with this document.  
**Phase coverage:** Phase 1 conceptual specification, Phase 2 domain specification, Phase 3A database design, Phase 3B Java/JPA design.

> This document is the single current reference for the revised V1 model. The individual revised phase documents provide the corresponding level of detail. Earlier versions are historical design checkpoints, not the current implementation contract.

# 1. Executive summary

The Goal Decomposition System models desired outcomes and independent approaches to achieving them.

- **Goal** is the stable desired outcome.
- **Plan** is one independent approach/attempt to achieve exactly one Goal.
- **Sub-goal** is an ordinary Goal included in a particular Plan.
- **Phase** is an optional organizational label within a Plan.
- **Action** is optional executable work within a Plan.

A Goal can exist without a Plan. A Goal can own multiple Plans over time, with at most one active Plan. Each Plan independently defines its own optional decomposition, Phases and Actions. A new Plan does not inherit or depend on the structure of a previous Plan. Historical Plans remain available for reference and future analysis.

A Goal included as a sub-goal remains the same Goal and can independently own its own Plans. There is no separate `SubGoal` entity.

# 2. Conceptual rules

## 2.1 Goal identity and lifecycle

A Goal represents what the user wants to achieve. Its identity remains stable when its approach changes. A Goal may be a backlog/unplanned item and need not have a Plan.

Goal lifecycle statuses:

```text
DRAFT, ACTIVE, PAUSED, ACHIEVED, ABANDONED
```

Goal status is global and explicitly controlled by the user. No automatic status derivation occurs. Completing every Action, completing every sub-goal, or completing a Plan does not automatically achieve the Goal. A parent Goal and each sub-goal are independently marked by the user.

## 2.2 Plan

A Plan belongs to exactly one Goal and represents one independent approach to achieving it.

Plan statuses:

```text
DRAFT, ACTIVE, COMPLETED, SUPERSEDED, ABANDONED
```

A Goal may have zero or many Plans; at most one Plan per Goal may be active. Replacing a Plan changes Plan lifecycle, not Goal identity or Goal status. The prior active Plan becomes `SUPERSEDED` when replaced; a Plan discontinued without replacement may become `ABANDONED`.

A Plan may contain any combination of:
- zero or many direct sub-goals;
- zero or many Phases;
- zero or many Actions.

All are optional. A Plan containing only Actions is valid. A Plan containing only sub-goals is valid. A Plan with no contents may exist as a draft.

## 2.3 Independent Plan replanning

A new Plan is an independent description of what the user currently believes is required. It can introduce new sub-goals, reuse existing Goals (including Goals already achieved elsewhere), omit previous sub-goals, and define new Phases and Actions. No automatic copying, inheritance, carry-forward or mandatory reference to earlier Plans exists.

Previous Plans are retained as historical context. Human users and future AI may inspect or compare them, but comparison is not a required domain dependency.

## 2.4 Recursive planning

A Plan includes direct sub-goals by referencing existing Goal records. Each such Goal can own its own Plans. A parent Plan does not own the child Goal's Plans.

```text
Goal A
└── Plan A1
    ├── Goal B
    │   └── Plan B1
    │       ├── optional sub-goals
    │       ├── optional Phases
    │       └── optional Actions
    └── Goal C
        └── Plan C1
```

Replanning Goal A does not automatically replan B or C. Replanning B does not automatically modify A's Plans.

# 3. Domain model and cardinalities

| Relationship | Cardinality | Meaning |
|---|---:|---|
| Goal → Plan | 0..N | A Goal may have no Plan or multiple historical/current Plans |
| Plan → Goal | exactly 1 | Every Plan has one owning Goal |
| Plan → PlanGoalMembership | 0..N | A Plan may define direct sub-goals |
| Membership → Goal | exactly 1 | References an existing Goal |
| Goal → Membership | 0..N | A Goal may appear in multiple Plans |
| Plan → Phase | 0..N | Optional Plan-specific organization |
| Plan → Action | 0..N | Optional Plan-specific executable work |
| Membership → Phase | 0..1 | Optional Phase assignment within the same Plan |

`PlanGoalMembership` is the association entity for plan-specific decomposition. It is not a new Goal type. There is no global `Goal.parent_id` relationship.

A Goal may be included in different Plans, including Plans owned by different Goals. Within one Plan, the same Goal cannot appear twice. Recursive decomposition must be acyclic.

# 4. Phase semantics

A Phase belongs to exactly one Plan. It is an optional ordered organizational label, not a workflow state, dependency, gate, progress measure or lifecycle. A membership may be assigned to zero or one Phase, and the Phase must belong to the same Plan as that membership. Phase deletion clears those assignments but does not delete Goals.

# 5. Action semantics

An Action belongs to exactly one Plan. It is a minimal executable item for the owning Goal's approach. Actions for a sub-goal belong to that sub-goal's own Plan. Action statuses:

```text
PLANNED, IN_PROGRESS, ON_HOLD, COMPLETED, CANCELLED
```

Action status is independent of Goal and Plan status. V1 does not add schedules, due dates, recurrence, priorities, dependencies or advanced execution semantics; those belong to the wider Execution Management System.

# 6. Worked examples

## 6.1 Fitness

Goal: Perform 100 continuous push-ups. Plan 1 contains only daily Actions. After a long break, the original progression is no longer feasible. The user creates Plan 2 with a more realistic progression and new Actions. The Goal remains the same; no decomposition or Phase is required.

## 6.2 Job/capability development

Goal: Get a good job. Plan 1 contains an initial set of sub-goals. Some are achieved and others are not. Plan 2 independently defines the current requirements. It may include already-achieved Goals as completed, introduce new Goals, and omit irrelevant requirements. It does not have to reference Plan 1.

## 6.3 Complex Goal

Goal A's Plan A1 includes Goals B and C. B and C each own independent Plans. If Plan A1 fails, Plan A2 can define a different decomposition. It may include already-achieved Goals and new Goals. The new parent Plan does not automatically change the Plans belonging to B or C.

# 7. Lifecycle rules

Goal and Plan lifecycle are separate.

- Goal status is global and user-controlled.
- Plan status is independent and records the state of one approach.
- Action status is independently controlled.
- Completing all Actions does not automatically complete a Plan or achieve a Goal.
- Completing all sub-goals does not automatically achieve a parent Goal.
- Completing a Plan does not automatically achieve its Goal.
- A Goal can be achieved without completing a particular Plan.

Plan activation/replacement must enforce at most one active Plan per Goal. Replacement should be one transaction: supersede the previous active Plan and activate the replacement.

# 8. Persistence model (Phase 3A)

The revised V1 domain tables are:

```text
goals
plans
plan_goal_memberships
phases
actions
```

## 8.1 Logical fields

**goals**
- `id` BIGINT PK
- `user_id` BIGINT NOT NULL
- `name` VARCHAR(255) NOT NULL
- `description` TEXT NULL
- `status` VARCHAR(20) NOT NULL

**plans**
- `id` BIGINT PK
- `user_id` BIGINT NOT NULL
- `goal_id` BIGINT NOT NULL FK → goals.id
- `name` VARCHAR(255) NOT NULL
- `description` TEXT NULL
- `status` VARCHAR(20) NOT NULL

**plan_goal_memberships**
- `id` BIGINT PK
- `user_id` BIGINT NOT NULL
- `plan_id` BIGINT NOT NULL FK → plans.id
- `child_goal_id` BIGINT NOT NULL FK → goals.id
- `phase_id` BIGINT NULL FK → phases.id
- `display_order` INT NULL

**phases**
- `id` BIGINT PK
- `user_id` BIGINT NOT NULL
- `plan_id` BIGINT NOT NULL FK → plans.id
- `name` VARCHAR(255) NOT NULL
- `display_order` INT UNSIGNED NULL

**actions**
- `id` BIGINT PK
- `user_id` BIGINT NOT NULL
- `plan_id` BIGINT NOT NULL FK → plans.id
- `name` VARCHAR(255) NOT NULL
- `status` VARCHAR(20) NOT NULL

Common `BaseEntity` fields and the existing User table mapping are inherited/reused from the host application.

## 8.2 Constraints

- `UNIQUE(plan_id, child_goal_id)` on memberships.
- `UNIQUE(plan_id, name)` on Phases.
- Index Plan lookup by `(goal_id, status)`.
- Index membership lookup by `plan_id` and `child_goal_id`.
- Index Phase and Action lookup by `plan_id`.
- Enforce same-User ownership across all relationships.
- Enforce at most one active Plan per Goal transactionally in the application.
- Enforce same-Plan Phase assignment.
- Enforce acyclic decomposition in the domain/application service.
- Restrict deletion of Goals referenced by retained memberships unless references are explicitly resolved.

No `goals.parent_id`, `goals.phase_id`, `phases.goal_id`, or `actions.goal_id` remains in the revised schema.

# 9. Java/JPA model (Phase 3B)

Entities:

- `Goal`: User, name, description, GoalStatus, `plans`.
- `Plan`: User, owning Goal, name, description, PlanStatus, memberships, phases, actions.
- `PlanGoalMembership`: User, Plan, referenced child Goal, optional Phase, optional display order.
- `Phase`: User, owning Plan, name, display order.
- `Action`: User, owning Plan, name, ActionStatus.

All extend the existing `BaseEntity`. Use `Long` identity, mandatory User ownership, protected no-argument constructors, encapsulated collections, explicit factories/mutation methods, LAZY associations by default, DTOs rather than serializing entity graphs, and transactional service operations for cross-record invariants.

Do not map global Goal parent/children, Goal-owned Phases, Goal-assigned Phase, or Goal-owned Actions.

# 10. Deletion and retention

- Deleting a Plan may delete its memberships, Phases and Actions, but never the referenced Goal records.
- Deleting a Phase clears membership Phase assignments.
- Deleting an Action affects only that Action.
- A Goal referenced by retained memberships cannot be silently deleted. Resolve references explicitly first.
- Deleting a Goal must not cascade to other Goals that appear in its Plans.
- Prefer retaining historical Plans with `SUPERSEDED` or `ABANDONED` status rather than deleting them.

# 11. V1 exclusions

Not included: automatic Goal achievement, automatic progress percentages, Plan feasibility scoring, automatic Plan comparison, automatic carry-forward, detailed audit/event sourcing, Goal versioning, Action scheduling, recurrence, dependencies, workflow enforcement, AI-generated decomposition. Future AI may use historical Plans as context without making Plan-to-Plan references mandatory.

# 12. Migration note from the previous design

The previous V1 design had three domain tables (`goals`, `phases`, `actions`) and stored a global `goals.parent_id`, `goals.phase_id`, `phases.goal_id`, and `actions.goal_id`. Those mappings are superseded.

The revised design introduces `plans` and `plan_goal_memberships`, moves Phase ownership to Plan, moves Action ownership to Plan, and makes decomposition Plan-specific. This is not a simple additive change to the old schema; it requires a deliberate migration/rebuild or a data migration that assigns existing Goals, Phases and Actions to Plans and converts parent-child edges into Plan memberships. Migration policy is a separate implementation task and must not be guessed during schema creation.

# 13. Implementation sequence

1. Finalize naming and any optional Plan metadata.
2. Implement the five entities and schema.
3. Implement Goal and Plan CRUD.
4. Implement Plan activation/replacement transaction.
5. Implement Plan membership CRUD and cycle validation.
6. Implement Plan Phase and Action CRUD.
7. Add integration tests for ownership, lifecycle independence, multiple Plans, optional components, membership reuse, and deletion behavior.

# 14. Authoritative mental model

```text
Goal = desired outcome
Plan = independent approach to one Goal
Sub-goal = ordinary Goal included in a Plan
Phase = optional organizational label within a Plan
Action = optional executable work within a Plan
```

A new Plan describes the user's current understanding. It stands independently from previous Plans. Goal achievement remains a deliberate user decision.
