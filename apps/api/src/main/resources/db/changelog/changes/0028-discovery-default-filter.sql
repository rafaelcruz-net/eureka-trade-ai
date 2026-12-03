--liquibase formatted sql

-- 261201-bot-delete-discovery U1 (BR3.1, NFR10.1): the immutable versions of the default filter of the automatic
-- discovery. Expand only: a new table and its first row. Version 1: liquidity >= 50000, 24 h volume >= 100000,
-- holders >= 200, age >= 60 minutes and risk <= 69 (the MEDIUM band limit of the risk weights version 1).

--changeset memetrade:0028-default-filter-version
CREATE TABLE default_filter_version (
    version                 integer        PRIMARY KEY,
    liquidity_min           numeric(38,6)  NOT NULL,
    volume_24h_min          numeric(38,6)  NOT NULL,
    holders_min             integer        NOT NULL,
    age_minutes_min         integer        NOT NULL,
    risk_score_max          smallint       NOT NULL,
    risk_weight_set_version integer        NOT NULL REFERENCES risk_weight_set (version),
    created_by              varchar(64)    NOT NULL,
    created_at              timestamptz    NOT NULL,
    CONSTRAINT default_filter_version_ck CHECK (version >= 1),
    CONSTRAINT default_filter_values_ck CHECK (liquidity_min >= 0 AND volume_24h_min >= 0 AND holders_min >= 0
        AND age_minutes_min >= 0 AND risk_score_max BETWEEN 0 AND 100)
);
--rollback DROP TABLE default_filter_version;

--changeset memetrade:0028-default-filter-v1
INSERT INTO default_filter_version (version, liquidity_min, volume_24h_min, holders_min, age_minutes_min,
    risk_score_max, risk_weight_set_version, created_by, created_at)
VALUES (1, 50000, 100000, 200, 60, 69, 1, 'migration', TIMESTAMPTZ '2026-12-02 00:00:00+00');
--rollback DELETE FROM default_filter_version WHERE version = 1;
