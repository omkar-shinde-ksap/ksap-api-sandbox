CREATE TABLE profile (
    id                      UUID PRIMARY KEY,
    code                    VARCHAR(50)  NOT NULL,
    name                    VARCHAR(150) NOT NULL,
    enabled                 BOOLEAN      NOT NULL DEFAULT TRUE,
    override_mode           VARCHAR(30),
    target_base_url         VARCHAR(500) NOT NULL,
    target_auth_type        VARCHAR(30)  NOT NULL DEFAULT 'NONE',
    target_auth_config      TEXT,
    target_secret_id        UUID,
    repeat_key_source       VARCHAR(30)  NOT NULL DEFAULT 'HEADER',
    repeat_key_name         VARCHAR(255) DEFAULT 'Idempotency-Key',
    token_receiver_enabled  BOOLEAN      NOT NULL DEFAULT FALSE,
    token_client_id         VARCHAR(150),
    token_secret_id         UUID,
    token_ttl_seconds       INT          DEFAULT 3600,
    seq_counter             BIGINT       NOT NULL DEFAULT 0,
    status_template_id      UUID,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_profile_code UNIQUE (code)
);

CREATE TABLE profile_variable (
    id          UUID PRIMARY KEY,
    profile_id  UUID         NOT NULL,
    var_key     VARCHAR(100) NOT NULL,
    var_value   TEXT         NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_profile_var_profile FOREIGN KEY (profile_id) REFERENCES profile (id) ON DELETE CASCADE,
    CONSTRAINT uk_profile_var_key UNIQUE (profile_id, var_key)
);

CREATE TABLE secret (
    id               UUID PRIMARY KEY,
    profile_id       UUID         NOT NULL,
    name             VARCHAR(100) NOT NULL,
    source_type      VARCHAR(20)  NOT NULL,
    reference_value  VARCHAR(500) NOT NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_secret_profile FOREIGN KEY (profile_id) REFERENCES profile (id) ON DELETE CASCADE,
    CONSTRAINT uk_secret_profile_name UNIQUE (profile_id, name)
);

ALTER TABLE profile
    ADD CONSTRAINT fk_profile_target_secret FOREIGN KEY (target_secret_id) REFERENCES secret (id) ON DELETE SET NULL;

ALTER TABLE profile
    ADD CONSTRAINT fk_profile_token_secret FOREIGN KEY (token_secret_id) REFERENCES secret (id) ON DELETE SET NULL;

CREATE TABLE receiver (
    id                    UUID PRIMARY KEY,
    profile_id            UUID         NOT NULL,
    code                  VARCHAR(80)  NOT NULL,
    name                  VARCHAR(150) NOT NULL,
    enabled               BOOLEAN      NOT NULL DEFAULT TRUE,
    is_default            BOOLEAN      NOT NULL DEFAULT FALSE,
    priority              INT          NOT NULL DEFAULT 100,
    http_method           VARCHAR(10)  NOT NULL,
    path_pattern          VARCHAR(300) NOT NULL,
    header_conditions     TEXT,
    body_conditions       TEXT,
    require_token         BOOLEAN      NOT NULL DEFAULT FALSE,
    mode                  VARCHAR(30)  NOT NULL DEFAULT 'NORMAL',
    fail_count_target     INT          NOT NULL DEFAULT 0,
    fail_count_used       INT          NOT NULL DEFAULT 0,
    slow_delay_ms         INT          NOT NULL DEFAULT 0,
    response_status       INT          NOT NULL DEFAULT 200,
    response_headers      TEXT,
    response_body         TEXT,
    response_delay_ms     INT          NOT NULL DEFAULT 0,
    replay_first_response BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_receiver_profile FOREIGN KEY (profile_id) REFERENCES profile (id) ON DELETE CASCADE,
    CONSTRAINT uk_receiver_profile_code UNIQUE (profile_id, code)
);

CREATE TABLE template (
    id            UUID PRIMARY KEY,
    profile_id    UUID         NOT NULL,
    code          VARCHAR(80)  NOT NULL,
    name          VARCHAR(150) NOT NULL,
    http_method   VARCHAR(10)  NOT NULL,
    path_template VARCHAR(500) NOT NULL,
    headers       TEXT,
    body_template TEXT,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_template_profile FOREIGN KEY (profile_id) REFERENCES profile (id) ON DELETE CASCADE,
    CONSTRAINT uk_template_profile_code UNIQUE (profile_id, code)
);

ALTER TABLE profile
    ADD CONSTRAINT fk_profile_status_template FOREIGN KEY (status_template_id) REFERENCES template (id) ON DELETE SET NULL;

CREATE TABLE template_extract (
    id          UUID PRIMARY KEY,
    template_id UUID         NOT NULL,
    source      VARCHAR(20)  NOT NULL DEFAULT 'RESPONSE',
    var_name    VARCHAR(100) NOT NULL,
    json_path   VARCHAR(300) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_template_extract_template FOREIGN KEY (template_id) REFERENCES template (id) ON DELETE CASCADE
);

CREATE TABLE rule (
    id              UUID PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    enabled         BOOLEAN      NOT NULL DEFAULT FALSE,
    receiver_id     UUID         NOT NULL,
    body_conditions TEXT,
    delay_seconds   INT          NOT NULL DEFAULT 0,
    template_id     UUID         NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rule_receiver FOREIGN KEY (receiver_id) REFERENCES receiver (id) ON DELETE CASCADE,
    CONSTRAINT fk_rule_template FOREIGN KEY (template_id) REFERENCES template (id) ON DELETE CASCADE
);

CREATE TABLE scenario (
    id          UUID PRIMARY KEY,
    profile_id  UUID         NOT NULL,
    code        VARCHAR(80)  NOT NULL,
    name        VARCHAR(200) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_scenario_profile FOREIGN KEY (profile_id) REFERENCES profile (id) ON DELETE CASCADE,
    CONSTRAINT uk_scenario_profile_code UNIQUE (profile_id, code)
);

CREATE TABLE scenario_step (
    id                  UUID PRIMARY KEY,
    scenario_id         UUID         NOT NULL,
    seq                 INT          NOT NULL,
    step_type           VARCHAR(30)  NOT NULL,
    name                VARCHAR(200) NOT NULL,
    config_json         TEXT,
    continue_on_failure BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_scenario_step_scenario FOREIGN KEY (scenario_id) REFERENCES scenario (id) ON DELETE CASCADE
);

CREATE TABLE scenario_run (
    id            UUID PRIMARY KEY,
    scenario_id   UUID        NOT NULL,
    status        VARCHAR(20) NOT NULL,
    run_variables TEXT,
    started_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at   TIMESTAMP,
    error_message TEXT,
    created_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_scenario_run_scenario FOREIGN KEY (scenario_id) REFERENCES scenario (id) ON DELETE CASCADE
);

CREATE TABLE scenario_run_step (
    id           UUID PRIMARY KEY,
    run_id       UUID        NOT NULL,
    step_id      UUID        NOT NULL,
    status       VARCHAR(20) NOT NULL,
    duration_ms  BIGINT      NOT NULL DEFAULT 0,
    exchange_ids TEXT,
    message      TEXT,
    created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_scenario_run_step_run  FOREIGN KEY (run_id)  REFERENCES scenario_run (id)  ON DELETE CASCADE,
    CONSTRAINT fk_scenario_run_step_step FOREIGN KEY (step_id) REFERENCES scenario_step (id) ON DELETE CASCADE
);

CREATE TABLE exchange (
    id                 UUID PRIMARY KEY,
    profile_id         UUID          NOT NULL,
    direction          VARCHAR(10)   NOT NULL,
    method             VARCHAR(10)   NOT NULL,
    url                VARCHAR(1000) NOT NULL,
    status_code        INT           NOT NULL,
    duration_ms        BIGINT        NOT NULL DEFAULT 0,
    request_headers    TEXT,
    request_body       TEXT,
    request_truncated  BOOLEAN       NOT NULL DEFAULT FALSE,
    request_bytes      BIGINT        NOT NULL DEFAULT 0,
    response_headers   TEXT,
    response_body      TEXT,
    response_truncated BOOLEAN       NOT NULL DEFAULT FALSE,
    response_bytes     BIGINT        NOT NULL DEFAULT 0,
    repeat_key         VARCHAR(200),
    repeat_number      INT           NOT NULL DEFAULT 1,
    receiver_id        UUID,
    template_id        UUID,
    rule_id            UUID,
    scenario_run_id    UUID,
    occurred_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_exchange_profile      FOREIGN KEY (profile_id)      REFERENCES profile (id)      ON DELETE CASCADE,
    CONSTRAINT fk_exchange_receiver     FOREIGN KEY (receiver_id)     REFERENCES receiver (id)     ON DELETE SET NULL,
    CONSTRAINT fk_exchange_template     FOREIGN KEY (template_id)     REFERENCES template (id)     ON DELETE SET NULL,
    CONSTRAINT fk_exchange_rule         FOREIGN KEY (rule_id)         REFERENCES rule (id)         ON DELETE SET NULL,
    CONSTRAINT fk_exchange_scenario_run FOREIGN KEY (scenario_run_id) REFERENCES scenario_run (id) ON DELETE SET NULL
);

CREATE INDEX idx_exchange_profile_time ON exchange (profile_id, occurred_at DESC);
CREATE INDEX idx_exchange_repeat ON exchange (profile_id, repeat_key, occurred_at ASC);
CREATE INDEX idx_receiver_profile_enabled ON receiver (profile_id, enabled, priority DESC);
CREATE INDEX idx_scenario_run_active ON scenario_run (scenario_id, status);
