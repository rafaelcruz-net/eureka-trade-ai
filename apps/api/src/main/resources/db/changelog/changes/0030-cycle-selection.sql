--liquibase formatted sql

-- 261201-bot-delete-discovery U1 (BR2.5, ADR-003, OD-2, NFR10.1): what the selection of one cycle used and chose, owned
-- by the decision module, written in the cycle transaction, purged after 30 days (CYCLE_SELECTION_RECORDS) and erased
-- with the account. Only tenant_id links a row to a person. Expand only.

--changeset memetrade:0030-cycle-selection-record
CREATE TABLE cycle_selection_record (
    record_id          uuid         PRIMARY KEY,
    bot_id             uuid         NOT NULL REFERENCES bot (bot_id),
    tenant_id          uuid         NOT NULL REFERENCES tenant (tenant_id),
    mode               varchar(8)   NOT NULL,
    cycle_at           timestamptz  NOT NULL,
    filter_kind        varchar(16)  NOT NULL,
    filter_version     integer      NULL REFERENCES default_filter_version (version),
    risk_score_max     smallint     NULL,
    outcome            varchar(24)  NOT NULL,
    selected_count     smallint     NOT NULL,
    selected           jsonb        NOT NULL,
    open_position_mints jsonb       NOT NULL,
    CONSTRAINT cycle_selection_kind_ck CHECK (filter_kind IN ('DEFAULT', 'CUSTOM_RULES', 'TOKENS')),
    CONSTRAINT cycle_selection_mode_ck CHECK (mode IN ('PAPER', 'REAL')),
    CONSTRAINT cycle_selection_outcome_ck CHECK (outcome IN ('SELECTED', 'FILTER_UNAVAILABLE', 'LISTING_UNAVAILABLE',
        'SELECTION_CHANGED')),
    CONSTRAINT cycle_selection_count_ck CHECK (selected_count BETWEEN 0 AND 10),
    CONSTRAINT cycle_selection_version_ck CHECK ((filter_kind = 'DEFAULT') = (filter_version IS NOT NULL)
        OR outcome <> 'SELECTED')
);
CREATE INDEX cycle_selection_record_bot_idx ON cycle_selection_record (bot_id, cycle_at DESC);
CREATE INDEX cycle_selection_record_hit_idx ON cycle_selection_record (bot_id, cycle_at DESC) WHERE selected_count > 0;
CREATE INDEX cycle_selection_record_cycle_at_idx ON cycle_selection_record (cycle_at);
CREATE INDEX cycle_selection_record_tenant_idx ON cycle_selection_record (tenant_id);
--rollback DROP TABLE cycle_selection_record;
