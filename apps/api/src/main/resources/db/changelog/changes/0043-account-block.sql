--liquibase formatted sql

-- 261229-cadastro-usuario U7 (BR1.4, BR1.5, BR5.1; C12, RD-4, ED-1): the block in force of the account of a guest, owned
-- by the identity module. At most one row for an account, found by its key; it is born with the block and leaves with the
-- unblock or with the anonymization of the account. The text is free, so no answer, log nor audit event has it. Expand
-- only: the previous image never reads nor writes this table, so with it nobody is blocked until the new one is back; an
-- anonymization made by it is found and repeated with the query of docs/runbooks/cadastro-publicacao.md.

--changeset memetrade:0043-account-block
CREATE TABLE account_block (
    user_id    uuid         NOT NULL,
    tenant_id  uuid         NOT NULL,
    reason     varchar(500) NOT NULL,
    admin_id   uuid         NOT NULL,
    blocked_at timestamptz  NOT NULL,
    CONSTRAINT account_block_pk PRIMARY KEY (user_id),
    CONSTRAINT account_block_user_fk FOREIGN KEY (user_id) REFERENCES app_user (user_id),
    CONSTRAINT account_block_admin_fk FOREIGN KEY (admin_id) REFERENCES app_user (user_id),
    CONSTRAINT account_block_reason_ck CHECK (length(reason) BETWEEN 1 AND 500)
);
--rollback DROP TABLE account_block;

--changeset memetrade:0043-account-block-privileges splitStatements:false
-- RD-4: the default privileges of db-bootstrap give the application login SELECT, INSERT, UPDATE and DELETE on every new
-- table. A block is written once and erased, never changed, so UPDATE goes too, whatever the name of the login (it comes
-- from .env).
REVOKE ALL ON account_block FROM PUBLIC;
DO $$
DECLARE
    grantee_name text;
BEGIN
    FOR grantee_name IN
        SELECT DISTINCT r.rolname
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid = 'account_block'::regclass AND a.grantee <> c.relowner
    LOOP
        EXECUTE format('REVOKE UPDATE, TRUNCATE, REFERENCES, TRIGGER ON account_block FROM %I', grantee_name);
    END LOOP;
END
$$;
--rollback SELECT 1;
