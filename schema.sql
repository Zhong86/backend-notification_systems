-- Notification Service schema
-- Target: PostgreSQL 13+

BEGIN;

CREATE EXTENSION IF NOT EXISTS "pgcrypto"; -- for gen_random_uuid(), if you want UUID ids

-- =========================================================
-- notification_templates
-- =========================================================
CREATE TABLE IF NOT EXISTS notification_templates (
    id              BIGSERIAL PRIMARY KEY,
    event_type      VARCHAR(100)  NOT NULL,        -- e.g. 'user.registered'
    channel         VARCHAR(20)   NOT NULL,         -- e.g. 'email', 'in_app', 'sms'
    subject         VARCHAR(255),                   -- nullable, e.g. in-app has no subject
    body_template   TEXT          NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_template_event_channel UNIQUE (event_type, channel),
    CONSTRAINT chk_template_channel CHECK (channel IN ('email', 'in_app'))
);

-- =========================================================
-- notification_preferences
-- =========================================================
CREATE TABLE IF NOT EXISTS notification_preferences (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT        NOT NULL,
    event_type      VARCHAR(100)  NOT NULL,
    channel         VARCHAR(20)   NOT NULL,
    enabled         BOOLEAN       NOT NULL DEFAULT TRUE,

    CONSTRAINT uq_pref_user_event_channel UNIQUE (user_id, event_type, channel),
    CONSTRAINT chk_pref_channel CHECK (channel IN ('email', 'in_app'))
);

CREATE INDEX IF NOT EXISTS idx_preferences_user_id ON notification_preferences (user_id);

-- =========================================================
-- notification_log
-- =========================================================
CREATE TABLE IF NOT EXISTS notification_log (
    id              BIGSERIAL PRIMARY KEY,
    event_type      VARCHAR(100)  NOT NULL,
    user_id         BIGINT        NOT NULL,
    channel         VARCHAR(20)   NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    payload         JSONB,
    error_message   TEXT,
    attempts        INTEGER       NOT NULL DEFAULT 0,
    sent_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT chk_log_channel CHECK (channel IN ('email', 'in_app')),
    CONSTRAINT chk_log_status CHECK (status IN ('PENDING', 'SENT', 'FAILED', 'DEAD_LETTER'))
);

CREATE INDEX IF NOT EXISTS idx_log_user_id     ON notification_log (user_id);
CREATE INDEX IF NOT EXISTS idx_log_status      ON notification_log (status);
CREATE INDEX IF NOT EXISTS idx_log_event_type  ON notification_log (event_type);
CREATE INDEX IF NOT EXISTS idx_log_created_at  ON notification_log (created_at);

-- =========================================================
-- outbox_events
-- =========================================================
CREATE TABLE IF NOT EXISTS outbox_events (
    id              BIGSERIAL PRIMARY KEY,
    aggregate_id    VARCHAR(100)  NOT NULL,        -- e.g. the task/user id the event is about
    event_type      VARCHAR(100)  NOT NULL,
    payload         JSONB         NOT NULL,
    published       BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_outbox_published ON outbox_events (published);
CREATE INDEX IF NOT EXISTS idx_outbox_created_at ON outbox_events (created_at);

COMMIT;

-- =========================================================
-- Optional seed data (Phase 2)
-- =========================================================
-- INSERT INTO notification_templates (event_type, channel, subject, body_template) VALUES
-- ('user.registered', 'email', 'Welcome to TaskManager!', 'Hi {{name}}, welcome aboard!'),
-- ('task.due_soon',  'email', 'Task due soon', 'Your task "{{title}}" is due on {{due_date}}.'),
-- ('user.registered', 'in_app', NULL, 'Welcome, {{name}}!');
