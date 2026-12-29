CREATE TABLE app_user (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'VIEWER'))
);

CREATE TABLE machine (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(100) NOT NULL UNIQUE,
    hostname     VARCHAR(255) NOT NULL,
    api_key_hash VARCHAR(64)  NOT NULL UNIQUE,
    last_seen_at TIMESTAMPTZ
);

CREATE TABLE measurement (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    machine_id  BIGINT           NOT NULL REFERENCES machine (id) ON DELETE CASCADE,
    metric_type VARCHAR(20)      NOT NULL CHECK (metric_type IN ('CPU', 'MEMORY', 'DISK')),
    value       DOUBLE PRECISION NOT NULL CHECK (value >= 0 AND value <= 100),
    recorded_at TIMESTAMPTZ      NOT NULL
);

CREATE INDEX idx_measurement_machine_metric_time ON measurement (machine_id, metric_type, recorded_at);

CREATE TABLE alert_rule (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    machine_id  BIGINT           NOT NULL REFERENCES machine (id) ON DELETE CASCADE,
    metric_type VARCHAR(20)      NOT NULL CHECK (metric_type IN ('CPU', 'MEMORY', 'DISK')),
    operator    VARCHAR(20)      NOT NULL CHECK (operator IN ('GREATER_THAN', 'LESS_THAN')),
    threshold   DOUBLE PRECISION NOT NULL CHECK (threshold >= 0 AND threshold <= 100),
    enabled     BOOLEAN          NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_alert_rule_machine ON alert_rule (machine_id);

CREATE TABLE alert (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    rule_id         BIGINT           NOT NULL REFERENCES alert_rule (id) ON DELETE CASCADE,
    status          VARCHAR(20)      NOT NULL CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'RESOLVED')),
    value           DOUBLE PRECISION NOT NULL,
    opened_at       TIMESTAMPTZ      NOT NULL,
    acknowledged_at TIMESTAMPTZ,
    resolved_at     TIMESTAMPTZ
);

CREATE INDEX idx_alert_status_opened ON alert (status, opened_at);
CREATE INDEX idx_alert_rule_id ON alert (rule_id);
CREATE UNIQUE INDEX uq_alert_active_per_rule ON alert (rule_id) WHERE status <> 'RESOLVED';
