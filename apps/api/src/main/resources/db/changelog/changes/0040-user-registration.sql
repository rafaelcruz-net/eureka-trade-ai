--liquibase formatted sql

-- 261229-cadastro-usuario U1 (FR1.1, FR2.2, FR3.1; BR2.5, BR3.1, BR3.2, BR5.6; C12, RD-4): the registration of a person,
-- owned by the identity module, and the e-mail an invitation is tied to. The CPF is stored only encrypted
-- (cpf_encrypted, bound to the account and to the version of its key) and as a keyed fingerprint (cpf_fingerprint, one
-- account per CPF); a person who lives outside Brazil has none of the three. The row leaves the database with the
-- anonymization of the account. Expand only: the previous image keeps creating invitations and accounts without these
-- data, and the rollback of an image keeps both.

--changeset memetrade:0040-user-registration
CREATE TABLE user_registration (
    user_id         uuid         NOT NULL,
    tenant_id       uuid         NOT NULL,
    full_name       varchar(120) NOT NULL,
    email           varchar(254) NOT NULL,
    country         varchar(2)   NOT NULL,
    birth_date      date         NOT NULL,
    cpf_encrypted   bytea        NULL,
    cpf_key_version integer      NULL,
    cpf_fingerprint text         NULL,
    version         integer      NOT NULL DEFAULT 1,
    created_at      timestamptz  NOT NULL,
    updated_at      timestamptz  NOT NULL,
    CONSTRAINT user_registration_pk PRIMARY KEY (user_id),
    CONSTRAINT user_registration_user_fk FOREIGN KEY (user_id) REFERENCES app_user (user_id),
    CONSTRAINT user_registration_key_version_ck CHECK (cpf_key_version >= 1),
    -- The three fields of the CPF exist together or not at all.
    CONSTRAINT user_registration_cpf_ck CHECK (
        (cpf_encrypted IS NULL) = (cpf_key_version IS NULL) AND (cpf_encrypted IS NULL) = (cpf_fingerprint IS NULL))
);
-- BR2.5: the index decides which of two registrations with the same CPF stays; rows without a CPF never collide.
CREATE UNIQUE INDEX uq_user_registration_cpf_fingerprint ON user_registration (cpf_fingerprint);
--rollback DROP TABLE user_registration;

--changeset memetrade:0040-invite-email
-- FR1.1: optional, normalized by the application; erased when the invitation is used (BR4.7).
ALTER TABLE invite ADD COLUMN email varchar(254) NULL;
--rollback ALTER TABLE invite DROP COLUMN email;

--changeset memetrade:0040-user-registration-privileges splitStatements:false
-- RD-4: the default privileges of db-bootstrap give the application login SELECT, INSERT, UPDATE and DELETE on every new
-- table; whatever its name (it comes from .env), every non-owner grantee keeps only those four.
REVOKE ALL ON user_registration FROM PUBLIC;
DO $$
DECLARE
    grantee_name text;
BEGIN
    FOR grantee_name IN
        SELECT DISTINCT r.rolname
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid = 'user_registration'::regclass AND a.grantee <> c.relowner
    LOOP
        EXECUTE format('REVOKE TRUNCATE, REFERENCES, TRIGGER ON user_registration FROM %I', grantee_name);
    END LOOP;
END
$$;
--rollback SELECT 1;
