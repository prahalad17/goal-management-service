CREATE TABLE goals (
    id UUID PRIMARY KEY,
    version BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255),
    updated_by VARCHAR(255),
    record_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    user_id VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT uq_goals_id_user UNIQUE (id, user_id),
    CONSTRAINT ck_goals_status CHECK (status IN ('DRAFT', 'ACTIVE', 'PAUSED', 'ACHIEVED', 'ABANDONED'))
);

CREATE TABLE plans (
    id UUID PRIMARY KEY,
    version BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255),
    updated_by VARCHAR(255),
    record_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    user_id VARCHAR(255) NOT NULL,
    goal_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT uq_plans_id_user UNIQUE (id, user_id),
    CONSTRAINT fk_plans_goal_owner FOREIGN KEY (goal_id, user_id) REFERENCES goals (id, user_id) ON DELETE RESTRICT,
    CONSTRAINT ck_plans_status CHECK (status IN ('DRAFT', 'ACTIVE', 'COMPLETED', 'SUPERSEDED', 'ABANDONED'))
);
CREATE INDEX ix_plans_goal_status ON plans (goal_id, status);
CREATE INDEX ix_plans_user ON plans (user_id);

CREATE TABLE phases (
    id UUID PRIMARY KEY,
    version BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255),
    updated_by VARCHAR(255),
    record_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    user_id VARCHAR(255) NOT NULL,
    plan_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    display_order INTEGER,
    CONSTRAINT uq_phases_plan_name UNIQUE (plan_id, name),
    CONSTRAINT uq_phases_id_plan_user UNIQUE (id, plan_id, user_id),
    CONSTRAINT fk_phases_plan_owner FOREIGN KEY (plan_id, user_id) REFERENCES plans (id, user_id),
    CONSTRAINT ck_phases_display_order CHECK (display_order IS NULL OR display_order >= 0)
);
CREATE INDEX ix_phases_plan ON phases (plan_id);
CREATE INDEX ix_phases_user ON phases (user_id);

CREATE TABLE actions (
    id UUID PRIMARY KEY,
    version BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255),
    updated_by VARCHAR(255),
    record_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    user_id VARCHAR(255) NOT NULL,
    plan_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT fk_actions_plan_owner FOREIGN KEY (plan_id, user_id) REFERENCES plans (id, user_id),
    CONSTRAINT ck_actions_status CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX ix_actions_plan ON actions (plan_id);
CREATE INDEX ix_actions_user ON actions (user_id);

CREATE TABLE plan_goal_memberships (
    id UUID PRIMARY KEY,
    version BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255),
    updated_by VARCHAR(255),
    record_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    user_id VARCHAR(255) NOT NULL,
    plan_id UUID NOT NULL,
    child_goal_id UUID NOT NULL,
    phase_id UUID,
    display_order INTEGER,
    CONSTRAINT uq_membership_plan_child UNIQUE (plan_id, child_goal_id),
    CONSTRAINT fk_memberships_plan_owner FOREIGN KEY (plan_id, user_id) REFERENCES plans (id, user_id),
    CONSTRAINT fk_memberships_goal_owner FOREIGN KEY (child_goal_id, user_id) REFERENCES goals (id, user_id) ON DELETE RESTRICT,
    CONSTRAINT fk_memberships_phase_same_plan FOREIGN KEY (phase_id, plan_id, user_id) REFERENCES phases (id, plan_id, user_id),
    CONSTRAINT ck_memberships_display_order CHECK (display_order IS NULL OR display_order >= 0)
);
CREATE INDEX ix_memberships_plan ON plan_goal_memberships (plan_id);
CREATE INDEX ix_memberships_child_goal ON plan_goal_memberships (child_goal_id);
CREATE INDEX ix_memberships_user ON plan_goal_memberships (user_id);
