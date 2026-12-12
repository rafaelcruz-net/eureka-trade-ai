--liquibase formatted sql

-- 261211-canvas-charts U1 (BR1.4, BR3.1, BR4.1; ADR-001, ADR-004; NFR5.1, NFR13.1): the hourly snapshots of the P&L
-- PAPER of an account, owned by the pnl module. One row per (tenant, person, whole UTC hour), written once by the hourly
-- pass of the worker and never updated; the pass deletes the rows older than 31 days (PAPER_HISTORY of the retention
-- catalog). Only the internal identifiers link a row to a person; no wallet, no name. PAPER only, by a CHECK. No foreign
-- key: the write must never lock the ledger, the bots or the accounts. Expand only: the rollback of an image keeps it.

--changeset memetrade:0035-pnl-snapshot
CREATE TABLE pnl_snapshot (
    tenant_id      uuid           NOT NULL,
    user_id        uuid           NOT NULL,
    hour_start     timestamptz    NOT NULL,
    mode           varchar(8)     NOT NULL DEFAULT 'PAPER',
    status         varchar(8)     NOT NULL,
    amount         numeric        NULL,
    unknown_reason varchar(16)    NULL,
    recorded_at    timestamptz    NOT NULL,
    CONSTRAINT pnl_snapshot_pk PRIMARY KEY (tenant_id, user_id, hour_start),
    CONSTRAINT pnl_snapshot_mode_ck CHECK (mode = 'PAPER'),
    CONSTRAINT pnl_snapshot_status_ck CHECK (
        (status = 'KNOWN' AND amount IS NOT NULL AND unknown_reason IS NULL)
        OR (status = 'UNKNOWN' AND amount IS NULL AND unknown_reason IS NOT DISTINCT FROM 'PRICE_UNKNOWN')),
    CONSTRAINT pnl_snapshot_whole_hour_ck CHECK (hour_start = date_trunc('hour', hour_start AT TIME ZONE 'UTC') AT TIME ZONE 'UTC')
);
-- BR3.1: the purge reads the old hours across accounts.
CREATE INDEX pnl_snapshot_hour_idx ON pnl_snapshot (hour_start);
--rollback DROP TABLE pnl_snapshot;

--changeset memetrade:0035-pnl-snapshot-privileges splitStatements:false
-- BR1.4: a snapshot never changes. The default privileges of db-bootstrap give the application login SELECT, INSERT,
-- UPDATE and DELETE on every new table; whatever its name (it comes from .env), every non-owner grantee keeps only
-- SELECT, INSERT and DELETE (the purge of 31 days); nobody but the owner updates or truncates.
REVOKE ALL ON pnl_snapshot FROM PUBLIC;
DO $$
DECLARE
    grantee_name text;
BEGIN
    FOR grantee_name IN
        SELECT DISTINCT r.rolname
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid = 'pnl_snapshot'::regclass AND a.grantee <> c.relowner
    LOOP
        EXECUTE format('REVOKE UPDATE, TRUNCATE, REFERENCES, TRIGGER ON pnl_snapshot FROM %I', grantee_name);
    END LOOP;
END
$$;
--rollback SELECT 1;
