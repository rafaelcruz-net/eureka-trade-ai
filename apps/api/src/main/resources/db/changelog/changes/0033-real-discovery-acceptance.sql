--liquibase formatted sql

-- 261201-bot-delete-discovery U3 (reliability-design.md RD-4, security-design.md SD-4; NFR10.1, NFR3.5): expand only.
--   * bot_real_discovery_acceptance: one row per accepted write that leaves a REAL bot in discovery (BR1.3), never
--     changed (BR1.5); it leaves only with its bot, by the cascade of the hard deletion of a draft (U2 BR1.3).
--   * cycle_selection_record gains blocked_removed (how many tokens that passed the filter were blocked, 0 for the
--     records of before the U3) and unavailable_detail. The outcome check does NOT change: BLOCKLIST_UNAVAILABLE is
--     written as outcome LISTING_UNAVAILABLE with unavailable_detail BLOCKLIST, so an image of before the U3, which
--     reads the outcome with SelectionStatus.valueOf, still reads every row (rolling update and rollback).

--changeset memetrade:0033-real-discovery-acceptance
CREATE TABLE bot_real_discovery_acceptance (
    acceptance_id uuid         PRIMARY KEY,
    bot_id        uuid         NOT NULL REFERENCES bot (bot_id) ON DELETE CASCADE,
    tenant_id     uuid         NOT NULL,
    user_id       uuid         NOT NULL,
    accepted_at   timestamptz  NOT NULL,
    origin        varchar(16)  NOT NULL,
    CONSTRAINT bot_real_discovery_acceptance_origin_ck CHECK (origin IN ('WIZARD_VALIDATE', 'EDIT_SELECTION'))
);
CREATE INDEX bot_real_discovery_acceptance_bot_idx ON bot_real_discovery_acceptance (bot_id);
CREATE INDEX bot_real_discovery_acceptance_tenant_idx ON bot_real_discovery_acceptance (tenant_id);
--rollback DROP TABLE bot_real_discovery_acceptance;

--changeset memetrade:0033-cycle-selection-blocked
ALTER TABLE cycle_selection_record
    ADD COLUMN blocked_removed integer NOT NULL DEFAULT 0,
    ADD COLUMN unavailable_detail text NULL,
    ADD CONSTRAINT cycle_selection_blocked_removed_ck CHECK (blocked_removed >= 0),
    ADD CONSTRAINT cycle_selection_unavailable_detail_ck CHECK (unavailable_detail IN ('BLOCKLIST'));
--rollback ALTER TABLE cycle_selection_record DROP CONSTRAINT cycle_selection_unavailable_detail_ck, DROP CONSTRAINT cycle_selection_blocked_removed_ck, DROP COLUMN unavailable_detail, DROP COLUMN blocked_removed;

--changeset memetrade:0033-real-discovery-acceptance-triggers splitStatements:false
-- BR1.5: append-only for EVERY login, in the pattern of 0005, 0007 and 0018 (the function of 0018 is reused: its
-- message names the table and the operation, never a value). DELETE has no trigger: the cascade of the bot runs it with
-- the rights of the owner, and the application has no DELETE privilege (changeset below).
CREATE TRIGGER bot_real_discovery_acceptance_no_update BEFORE UPDATE ON bot_real_discovery_acceptance
    FOR EACH ROW EXECUTE FUNCTION real_risk_reject_change();
CREATE TRIGGER bot_real_discovery_acceptance_no_truncate BEFORE TRUNCATE ON bot_real_discovery_acceptance
    FOR EACH STATEMENT EXECUTE FUNCTION real_risk_reject_change();
--rollback DROP TRIGGER bot_real_discovery_acceptance_no_truncate ON bot_real_discovery_acceptance; DROP TRIGGER bot_real_discovery_acceptance_no_update ON bot_real_discovery_acceptance;

--changeset memetrade:0033-real-discovery-acceptance-privileges splitStatements:false
-- Privilege matrix in the pattern of 0018 and 0032. The default privileges of db-bootstrap give the application login
-- SELECT, INSERT, UPDATE and DELETE on every new table; whatever its name (it comes from .env), every non-owner grantee
-- other than risk_retention loses every privilege and the INSERT holders (the application) get back exactly SELECT and
-- INSERT (SD-4). TRUNCATE is revoked from the owner too.
REVOKE ALL ON bot_real_discovery_acceptance FROM PUBLIC;
DO $$
DECLARE
    spec record;
    grantee_name text;
    writers text[];
BEGIN
    FOR spec IN
        SELECT * FROM (VALUES
            ('bot_real_discovery_acceptance', 'SELECT, INSERT')
        ) AS s(table_name, app_privileges)
    LOOP
        SELECT array_agg(DISTINCT r.rolname) INTO writers
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid = spec.table_name::regclass AND a.privilege_type = 'INSERT' AND a.grantee <> c.relowner;

        FOR grantee_name IN
            SELECT DISTINCT r.rolname
            FROM pg_class c
            CROSS JOIN LATERAL aclexplode(c.relacl) a
            JOIN pg_roles r ON r.oid = a.grantee
            WHERE c.oid = spec.table_name::regclass AND a.grantee <> c.relowner AND r.rolname <> 'risk_retention'
        LOOP
            EXECUTE format('REVOKE ALL ON %I FROM %I', spec.table_name, grantee_name);
            IF spec.app_privileges <> '' AND writers IS NOT NULL AND grantee_name = ANY (writers) THEN
                EXECUTE format('GRANT %s ON %I TO %I', spec.app_privileges, spec.table_name, grantee_name);
            END IF;
        END LOOP;
        EXECUTE format('REVOKE TRUNCATE ON %I FROM CURRENT_USER', spec.table_name);
    END LOOP;
END;
$$;
--rollback SELECT 1;
