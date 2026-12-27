# Goal Decomposition System — V1
## Phase 1: Conceptual Specification & Design Rationale (Revised)

**Status:** Revised conceptual baseline, 27 December 2026  
**Supersedes:** Earlier Phase 1 conceptual specification where it conflicts with this revision.  
**Purpose:** Define the meaning and philosophy of Goals and independent Plans before domain and technical implementation.

## 1. Executive summary

The Goal Decomposition System represents meaningful desired outcomes and the user's evolving understanding of how to achieve them. A **Goal** is the stable desired outcome. A **Plan** is one independently defined approach or attempt to achieve that Goal. A Plan may optionally organize its approach through sub-goals, Phases, Actions, or any combination of these. None of these planning components is mandatory.

A Goal may have multiple Plans over time, with at most one Plan active at a time. A new Plan is an independent planning structure; it does not automatically copy, inherit, or depend on the previous Plan. Previous Plans remain available as historical context. Replanning changes the approach, not the identity of the Goal.

## 2. The problem being solved

The system supports the cycle:

Meaningful intention → clarify the desired outcome → create an approach → optionally decompose and organize it → execute → observe reality → learn → create or revise an approach → continue.

The system must accommodate incomplete understanding, changing circumstances, failed approaches, naturally acquired capabilities, and goals that become clearer over time. It must not assume that the first decomposition is complete or correct.

## 3. Fundamental concepts

### 3.1 Goal

A Goal is a meaningful desired state or outcome. Its identity represents *what is to be achieved*, not a particular method of achieving it.

A Goal can:
- exist before a Plan is known or created;
- remain in a backlog or be pursued without a formal Plan;
- own multiple Plans over its lifetime;
- appear as a sub-goal in one or more Plans belonging to other Goals;
- have its own independent Plans even when it is a sub-goal elsewhere.

A Goal's role as a sub-goal does not create a different Goal type. **Sub-goal is a contextual role: an ordinary Goal included in a particular Plan's decomposition.**

### 3.2 Plan

A Plan is one independently defined approach/attempt to achieve exactly one owning Goal. A Plan captures the user's current understanding of what is required to achieve that Goal.

A Goal may have zero or many Plans. A Goal without a Plan is valid; it may be unplanned, in a backlog, or being pursued informally. At most one Plan belonging to a Goal may be `ACTIVE` at a time.

A Plan may contain any optional combination of:
- **Sub-goals:** other existing Goal records selected as direct components of this Plan's decomposition;
- **Phases:** organizational groupings for this Plan;
- **Actions:** executable work directly associated with this Plan.

A Plan with only Actions is valid. A Plan with only sub-goals is valid. A Plan with only Phases is valid, though Phases remain organizational labels rather than work. A Plan may also have none of these while it is being drafted.

### 3.3 Independent replanning

When an approach fails, becomes infeasible, or is no longer preferred, the user can create a new Plan for the same Goal. The new Plan is independent:
- it may have a different number and arrangement of sub-goals;
- it may introduce new Goals or include Goals already achieved elsewhere;
- it may omit items from previous Plans;
- it may contain new Phases and Actions;
- it does not require references to, copies from, or automatic carry-forward from an earlier Plan.

The user may inspect previous Plans. Future AI may compare them to identify what changed or what was missed, but such comparison is an analysis capability, not a dependency in the domain model.

### 3.4 Recursive planning

A Goal included in a Plan can independently own its own Plans. Those Plans may themselves contain sub-goals, Phases and Actions. This creates recursive planning without introducing a separate `SubGoal` entity.

Example:

```text
Goal A: Get a good job
└── Plan A1
    ├── Goal B: Learn Java
    │   └── Plan B1
    │       ├── optional sub-goals
    │       ├── optional phases
    │       └── optional actions
    └── Goal C: Learn system design
        └── Plan C1
```

Plan A1 includes Goal B and Goal C. It does not own Plan B1 or Plan C1. Each child Goal owns its own Plans.

## 4. Goal completion and lifecycle

Goal lifecycle remains a property of the Goal, not a calculation from its Plans.

V1 statuses remain:

- `DRAFT`
- `ACTIVE`
- `PAUSED`
- `ACHIEVED`
- `ABANDONED`

The user explicitly controls Goal status. Completing all Actions, completing all sub-goals, or completing a Plan does **not** automatically achieve the Goal. A complex outcome such as “build a successful business” may remain unachieved even if every planned sub-goal is complete. A sub-goal's completion is also the user's explicit decision and is global to that Goal, regardless of which Plan includes it.

No automatic scoring, percentage calculation, or achievement inference is introduced in V1.

## 5. Plan lifecycle

Plan lifecycle is separate from Goal lifecycle. The proposed V1 Plan statuses are:

- `DRAFT` — being prepared and not yet the active approach;
- `ACTIVE` — the current approach for its Goal;
- `COMPLETED` — the user considers this Plan's intended work completed;
- `SUPERSEDED` — replaced by a newer Plan;
- `ABANDONED` — discontinued without being treated as a completed approach.

At most one Plan per Goal may be `ACTIVE`. Activating a replacement Plan should supersede the prior active Plan as part of one transactional operation. Plan completion does not automatically mark its Goal as achieved.

Historical Plan content is retained. V1 does not require a detailed audit log or immutable database snapshots; however, superseded/abandoned Plan decomposition, Phases and Actions must not be silently rewritten as though they were the current Plan. Ordinary metadata corrections may be allowed by service policy.

## 6. Decomposition semantics

Decomposition exists within a Plan, not as a permanent global parent-child field on Goal. A Plan defines its own direct sub-goals. A Goal may be included in different Plans, including Plans belonging to different parent Goals, without duplicating the Goal record.

A Plan's direct sub-goals are not automatically copied into a new Plan. The user independently selects the sub-goals required by the new approach. A sub-goal may already be `ACHIEVED` because it was achieved in an earlier Plan or elsewhere in life; it can still be included in a new Plan as a completed requirement.

The system must prevent a Goal from becoming its own descendant in recursive decomposition. Exact validation strategy belongs to the domain/application layer.

## 7. Phases

A Phase is an optional ordered organizational label belonging to one Plan. It is not a workflow state, progress measure, dependency, or execution gate. A Plan can have no Phases. A sub-goal may optionally be assigned to a Phase within the Plan that includes it. The Phase assignment is contextual to that Plan membership; it is not a permanent property of the Goal.

## 8. Actions

An Action is a minimal executable item belonging to a Plan. Actions are optional and Plan-specific. They describe work in the owning Goal's Plan; work for a sub-goal belongs to that sub-goal's own Plan. Action status remains simple and manually controlled. V1 does not add schedules, recurrence, due dates, priorities, dependencies, or a full task-management engine; richer execution belongs to the wider Execution Management System.

Existing Action statuses remain `PLANNED`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`, and `CANCELLED`.

## 9. Explicit conceptual boundaries

- Goal identity is stable; Plans represent approaches, not new Goal versions.
- Sub-goal is not a separate entity type.
- Decomposition, Phases and Actions are Plan-specific and optional.
- Goal status is global and user-controlled.
- Plan status is independent of Goal status.
- No automatic Goal achievement or progress calculation is performed.
- A new Plan does not inherit the previous Plan's structure.
- Child Goals own their Plans independently; parent Plans include Goal references, not child Plans.
- Dashboard, AI analysis, scheduling and richer execution remain outside the core semantics.

## 10. Worked examples

### Fitness goal

Goal: Perform 100 continuous push-ups. Plan 1 contains only daily Actions. After a long interruption, the original progression is no longer feasible. The user creates Plan 2 with easier initial Actions and a revised progression. No decomposition or Phases are required. Plan 1 remains historical; the Goal identity and Goal status remain independent.

### Capability/job goal

Goal: Get a good job. Plan 1 includes a set of sub-goals. Some are achieved and others are not. Plan 2 independently defines a clearer or different set of requirements. It may include previously achieved Goals as completed, introduce new Goals, and omit irrelevant ones. It does not need to reference Plan 1.

### Nested goal

Goal A's Plan includes Goal B. Goal B owns its own Plan(s). Replanning Goal A does not automatically replan Goal B. Replanning Goal B does not automatically change Goal A's Plans.

## 11. Future AI direction

Historical Plans provide context for later analysis. AI may compare approaches, identify repeated failures, detect omitted requirements, and suggest a new decomposition. AI recommendations do not define domain truth; the user remains responsible for Goal status and for accepting a Plan.

## 12. Revision to the previous V1 boundary

The earlier specification deliberately deferred Goal versioning/history and used a global Goal hierarchy. The newly validated real-world requirement is narrower and more concrete: preserve multiple independent planning attempts for the same Goal. V1 therefore introduces Plan history and Plan-specific decomposition, without introducing full Goal versioning, event sourcing, detailed audit history, or automatic progress mathematics.

## 13. Conceptual contract

```text
Goal = desired outcome
Plan = independent approach to one Goal
Sub-goal = Goal included in a Plan
Phase = optional organizational label within a Plan
Action = optional executable work within a Plan
```

A Goal may have zero or many Plans; at most one is active. Each Plan independently owns zero or many direct sub-goal memberships, Phases and Actions. Each sub-goal remains a Goal and may own its own Plans. Goal achievement is always explicit user input in V1.
