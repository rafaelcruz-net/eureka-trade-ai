--liquibase formatted sql

-- 261229-cadastro-usuario U6 (BR3.5, BR5.2; C12, RD-4, ED-3): why an administrator corrected the registration of a
-- person or unblocked an account, owned by the administration module. The text is free, so it lives here, readable and
-- outside the audit trail, and leaves the database with the anonymization of the account. Expand only: the previous
-- image never reads nor writes this table, and an anonymization made by it is found and repeated with the query of
-- docs/runbooks/cadastro-publicacao.md.

--changeset memetrade:0042-admin-action-reason
CREATE TABLE admin_action_reason (
    reason_id  uuid         NOT NULL,
    tenant_id  uuid         NOT NULL,
    user_id    uuid         NOT NULL,
    -- U7 writes ACCOUNT_UNBLOCKED; the list is born complete so that U7 changes no table (C12).
    action     varchar(32)  NOT NULL,
    reason     varchar(500) NOT NULL,
    admin_id   uuid         NOT NULL,
    created_at timestamptz  NOT NULL,
    CONSTRAINT admin_action_reason_pk PRIMARY KEY (reason_id),
    CONSTRAINT admin_action_reason_user_fk FOREIGN KEY (user_id) REFERENCES app_user (user_id),
    CONSTRAINT admin_action_reason_admin_fk FOREIGN KEY (admin_id) REFERENCES app_user (user_id),
    CONSTRAINT admin_action_reason_action_ck CHECK (action IN ('REGISTRATION_CORRECTED', 'ACCOUNT_UNBLOCKED')),
    CONSTRAINT admin_action_reason_text_ck CHECK (length(reason) BETWEEN 1 AND 500)
);
-- The only search is the one of the deletion, by account.
CREATE INDEX admin_action_reason_account_idx ON admin_action_reason (tenant_id, user_id);
--rollback DROP TABLE admin_action_reason;

--changeset memetrade:0042-admin-action-reason-privileges splitStatements:false
-- ED-3: the default privileges of db-bootstrap give the application login SELECT, INSERT, UPDATE and DELETE on every new
-- table. A reason is written once and erased with the account, never changed, so UPDATE goes too, whatever the name of
-- the login (it comes from .env).
REVOKE ALL ON admin_action_reason FROM PUBLIC;
DO $$
DECLARE
    grantee_name text;
BEGIN
    FOR grantee_name IN
        SELECT DISTINCT r.rolname
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid = 'admin_action_reason'::regclass AND a.grantee <> c.relowner
    LOOP
        EXECUTE format('REVOKE UPDATE, TRUNCATE, REFERENCES, TRIGGER ON admin_action_reason FROM %I', grantee_name);
    END LOOP;
END
$$;
--rollback SELECT 1;
