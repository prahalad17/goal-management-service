# Goal Decomposition System — V1
## Phase 3A: Database / Persistence Model (Revised)

**Status:** Revised database baseline, 27 December 2026  
**Supersedes:** Earlier Phase 3A schema where it conflicts with this revision.  
**Database:** MySQL / InnoDB  
**Identity:** Existing application `BaseEntity` / `Long` (`BIGINT`) strategy.

## 1. Purpose and database entities

The database implements the revised domain semantics. The V1 domain tables are:

```text
goals
plans
plan_goal_memberships
phases
actions
```

The existing application `User` and `BaseEntity` remain authoritative. Every domain record carries the existing user ownership relationship and inherits common identity/audit fields as defined by the host application.

## 2. Relationship model

```text
goals 1 ─── 0..N plans
plans 1 ─── 0..N plan_goal_memberships N..1 goals
plans 1 ─── 0..N phases
plans 1 ─── 0..N actions
plan_goal_memberships 0..1 ─── phase (same plan)
```

`plan_goal_memberships` is the plan-specific decomposition relationship. It is not a separate SubGoal entity. It references an existing Goal. There is no `goals.parent_id` and no `goals.phase_id`.

## 3. Table definitions

The following is the logical schema. Adapt the referenced User table name and inherited BaseEntity columns to the host application.

### 3.1 `goals`

| Column | Type | Rules |
|---|---|---|
| `id` | BIGINT | PK; inherited identity |
| `user_id` | BIGINT | NOT NULL; FK to User |
| `name` | VARCHAR(255) | NOT NULL |
| `description` | TEXT | NULL |
| `status` | VARCHAR(20) | NOT NULL; GoalStatus |

Goal status values: `DRAFT`, `ACTIVE`, `PAUSED`, `ACHIEVED`, `ABANDONED`.

A Goal has no global parent, child collection, assigned Phase, or direct Action collection. It may have zero or many Plans and may be referenced by memberships in multiple Plans.

### 3.2 `plans`

| Column | Type | Rules |
|---|---|---|
| `id` | BIGINT | PK; inherited identity |
| `user_id` | BIGINT | NOT NULL; FK to User |
| `goal_id` | BIGINT | NOT NULL; FK to `goals.id` |
| `name` | VARCHAR(255) | NOT NULL (working label for the approach) |
| `description` | TEXT | NULL |
| `status` | VARCHAR(20) | NOT NULL; PlanStatus |

Plan status values: `DRAFT`, `ACTIVE`, `COMPLETED`, `SUPERSEDED`, `ABANDONED`.

A Plan belongs to exactly one Goal. A Goal may have zero or many Plans. At most one Plan per Goal may be `ACTIVE`; enforce this transactionally in the application because MySQL does not provide a portable partial unique constraint for this rule.

### 3.3 `plan_goal_memberships`

| Column | Type | Rules |
|---|---|---|
| `id` | BIGINT | PK; inherited identity |
| `user_id` | BIGINT | NOT NULL; FK to User |
| `plan_id` | BIGINT | NOT NULL; FK to `plans.id` |
| `child_goal_id` | BIGINT | NOT NULL; FK to `goals.id` |
| `phase_id` | BIGINT | NULL; FK to `phases.id`, constrained to same Plan |
| `display_order` | INT | NULL; optional ordering |

This row means: “this existing Goal is a direct sub-goal in this particular Plan.” A Goal may be referenced by memberships in multiple Plans. Enforce `UNIQUE(plan_id, child_goal_id)` so the same Goal cannot appear twice in one Plan.

The optional Phase assignment belongs to the membership context, not to the Goal globally. Enforce same-Plan Phase assignment in the application/domain service or through a composite FK strategy (for example, a unique `(id, plan_id)` key on `phases` and a matching composite FK from membership).

### 3.4 `phases`

| Column | Type | Rules |
|---|---|---|
| `id` | BIGINT | PK; inherited identity |
| `user_id` | BIGINT | NOT NULL; FK to User |
| `plan_id` | BIGINT | NOT NULL; FK to `plans.id` |
| `name` | VARCHAR(255) | NOT NULL |
| `display_order` | INT UNSIGNED | NULL; optional order |

A Phase belongs to exactly one Plan. `UNIQUE(plan_id, name)` prevents duplicate Phase names within one Plan. Phase order is organizational only.

### 3.5 `actions`

| Column | Type | Rules |
|---|---|---|
| `id` | BIGINT | PK; inherited identity |
| `user_id` | BIGINT | NOT NULL; FK to User |
| `plan_id` | BIGINT | NOT NULL; FK to `plans.id` |
| `name` | VARCHAR(255) | NOT NULL |
| `status` | VARCHAR(20) | NOT NULL; ActionStatus |

Action status values: `PLANNED`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`, `CANCELLED`. Actions belong to the Plan's owning Goal; Actions for a child Goal are stored in that child's own Plan.

## 4. Constraints and indexes

Recommended constraints:

- PK on each table.
- FK `plans.goal_id → goals.id`.
- FK `plan_goal_memberships.plan_id → plans.id`.
- FK `plan_goal_memberships.child_goal_id → goals.id`.
- FK `phases.plan_id → plans.id`.
- FK `actions.plan_id → plans.id`.
- FK all `user_id` columns to the existing User table.
- `UNIQUE(plan_id, child_goal_id)` on memberships.
- `UNIQUE(plan_id, name)` on phases.
- Index `plans(goal_id, status)`.
- Index `plan_goal_memberships(plan_id)` and `(child_goal_id)`.
- Index `phases(plan_id)`.
- Index `actions(plan_id)`.
- Index user ownership columns as needed by query patterns.

Use `ON DELETE RESTRICT` for Goal references from memberships so a Goal used in retained Plan history cannot disappear silently. A deliberate Goal deletion operation must first resolve its memberships. Deleting a Plan may cascade-delete its membership rows, Phases and Actions, but must never delete the referenced child Goal records. Deleting a Goal may delete its own Plans only through an explicit application operation; it must not delete Goals referenced by those Plans.

## 5. Referential and domain integrity

Database FKs enforce record existence. The application/domain service additionally enforces:

1. Every related record belongs to the same User.
2. At most one active Plan per Goal.
3. A membership's assigned Phase belongs to the same Plan as the membership.
4. A Goal is not included more than once in the same Plan.
5. Recursive Goal decomposition is acyclic.
6. Plan replacement transitions the prior active Plan to `SUPERSEDED` and the new Plan to `ACTIVE` atomically.
7. Goal status is never derived from Plan, Phase, Action or sub-goal status.

## 6. Goal and Plan status semantics

Goal lifecycle remains global and user-controlled: `DRAFT`, `ACTIVE`, `PAUSED`, `ACHIEVED`, `ABANDONED`.

Plan lifecycle is independent: `DRAFT`, `ACTIVE`, `COMPLETED`, `SUPERSEDED`, `ABANDONED`.

A Goal may exist without a Plan. Plan completion does not set Goal status. Completing Actions or all sub-goals does not set Goal status.

## 7. Deletion and retention policy

- **Plan deletion:** remove that Plan's memberships, Phases and Actions; do not delete referenced Goals.
- **Phase deletion:** clear membership assignments to that Phase; do not delete memberships or Goals.
- **Action deletion:** delete only the Action.
- **Goal deletion:** protect Goals referenced by any retained membership. The application must explicitly resolve references and the Goal's own Plans before deletion. Do not cascade from a parent Plan to its child Goals.
- **Historical Plans:** normal replanning uses `SUPERSEDED`/`ABANDONED`, not deletion.

## 8. Removed structures from previous schema

The following previous structures are no longer valid:

- `goals.parent_id` as the authoritative decomposition relationship;
- `goals.phase_id` as a global Phase assignment;
- `phases.goal_id` as Phase ownership;
- `actions.goal_id` as Action ownership;
- cascade deletion of a Goal subtree.

Their replacements are `plans.goal_id`, `plan_goal_memberships`, `phases.plan_id`, and `actions.plan_id`.

## 9. Final schema summary

```text
goals
  id, user_id, name, description, status

plans
  id, user_id, goal_id, name, description, status

plan_goal_memberships
  id, user_id, plan_id, child_goal_id, phase_id, display_order

phases
  id, user_id, plan_id, name, display_order

actions
  id, user_id, plan_id, name, status
```

The exact inherited `BaseEntity` columns are omitted from the domain field lists and must follow the host application's established mapping.

## 10. Scope exclusions

No Plan feasibility score, automatic Plan comparison, Goal progress percentage, Action scheduling, recurrence, dependencies, event sourcing, full audit log, or automatic carry-forward is introduced. These can be considered separately without changing the meanings of Goal and Plan.
