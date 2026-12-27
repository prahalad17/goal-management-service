# Revised V1 Documentation Package

This package updates every supplied Goal Decomposition System source document to the Plan-based model agreed on 27 December 2026.

## Included files

1. `Goal_Decomposition_System_V1_Phase_1_Conceptual_Specification_REVISED.md`
2. `Goal_Decomposition_System_V1_Phase_2_Domain_Specification_REVISED.md`
3. `Goal_Decomposition_System_V1_Phase_3A_Database_Design_REVISED.md`
4. `Goal_Decomposition_System_V1_Phase_3B_Java_JPA_Entity_Design_REVISED.md`
5. `Goal_Decomposition_System_V1_Consolidated_Design_Source_of_Truth_REVISED.md`

## Phase 0

No separate Phase 0 source document was present among the supplied project files. The supplied sources begin at Phase 1. No Phase 0 document has been invented or modified.

## Key model changes

- Introduces Plan as a first-class entity.
- A Goal can exist without a Plan and can own multiple Plans; at most one is active.
- Every Plan independently contains optional direct sub-goals, Phases and Actions.
- A sub-goal is an ordinary Goal referenced through `PlanGoalMembership`, not a separate entity type.
- Goals retain one global, user-controlled lifecycle status.
- Goal completion is never inferred from Plan, Action or sub-goal completion.
- Plan-specific decomposition replaces the former global `Goal.parent_id` hierarchy.
- Phases and Actions are owned by Plans; Phase assignment is contextual to a Plan membership.
- A child Goal independently owns its own Plans.
- New Plans do not automatically inherit or reference prior Plans.

## Important implementation note

These are revised design documents, not an applied migration to a running database or Java repository. The previous database/JPA design is structurally superseded. Before implementation, reconcile the new five-table model with the actual repository and decide how existing data should be migrated.
