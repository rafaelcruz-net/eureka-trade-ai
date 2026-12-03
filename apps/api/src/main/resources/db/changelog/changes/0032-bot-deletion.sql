--liquibase formatted sql

-- 261201-bot-delete-discovery U2 (ADR-002; SD-5, RD-4; NFR3.10, NFR4.6, NFR10.5): the deletion mark of a bot, the ONLY
-- source of the mark. One row per marked bot (the primary key is the bot), no column of bot changes and no row of bot
-- is touched. A row lives while its bot lives: the cascade takes it with the bot (the account flow, NFR3.10). Expand
-- only: a new table, its index and its privileges; the previous image never reads it (its marked bots come back
-- STOPPED, VALIDATED or DRAFT, runbook bot-deletion.md).

--changeset memetrade:0032-bot-deletion
CREATE TABLE bot_deletion (
    bot_id                uuid         PRIMARY KEY REFERENCES bot (bot_id) ON DELETE CASCADE,
    tenant_id             uuid         NOT NULL,
    deleted_at            timestamptz  NOT NULL,
    undo_deadline         timestamptz  NOT NULL,
    state_before_deletion varchar(16)  NOT NULL,
    market                varchar(8)   NOT NULL,
    actor_user_id         uuid         NOT NULL,
    CONSTRAINT bot_deletion_state_ck CHECK (state_before_deletion IN ('DRAFT', 'VALIDATED', 'STOPPED')),
    CONSTRAINT bot_deletion_market_ck CHECK (market IN ('PAPER', 'REAL')),
    CONSTRAINT bot_deletion_deadline_ck CHECK (undo_deadline > deleted_at)
);
--rollback DROP TABLE bot_deletion;

--changeset memetrade:0032-bot-deletion-tenant-idx
CREATE INDEX bot_deletion_tenant_idx ON bot_deletion (tenant_id);
--rollback DROP INDEX bot_deletion_tenant_idx;

--changeset memetrade:0032-bot-deletion-privileges splitStatements:false
-- Privilege matrix in the pattern of 0018, 0019, 0023 and 0025. The default privileges of db-bootstrap give the
-- application login SELECT, INSERT, UPDATE and DELETE on every new table; whatever its name (it comes from .env), every
-- non-owner grantee other than risk_retention loses every privilege and the INSERT holders (the application) get back
-- exactly SELECT, INSERT and DELETE: a mark is written, read and removed by the undo, never updated (SD-5). TRUNCATE is
-- revoked from the owner too.
REVOKE ALL ON bot_deletion FROM PUBLIC;
DO $$
DECLARE
    spec record;
    grantee_name text;
    writers text[];
BEGIN
    FOR spec IN
        SELECT * FROM (VALUES
            ('bot_deletion', 'SELECT, INSERT, DELETE')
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
