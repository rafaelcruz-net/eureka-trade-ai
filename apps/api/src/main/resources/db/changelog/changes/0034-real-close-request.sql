--liquibase formatted sql

-- 261201-bot-delete-discovery U4 (reliability-design.md RD-2, RD-3, RD-5; security-design.md SD-1, SD-3; NFR10.1):
-- expand only, every changeset with its rollback.
--   * bot_position_close_request (module bots): the request of the person to close the REAL positions of a stopped
--     bot; append-only, it leaves only with its bot (cascade of the hard deletion of a draft, which never has one).
--   * real_close_item (module realexecution): one row per mint of the request, with the wait, the end and the lease of
--     the job (RD-2). No foreign key to the bots: tenant, person and bot are copied from the request (SD-1).
--   * real_close_outcome (module realexecution): the receipt that a request finished, so REAL_CLOSE_FINISHED and its
--     metric go out once (RD-2); it decides nothing (the situation is computed, BR1.9).
--   * real_order.close_request_id, and the four checks of the origin with the new origin CLOSE_REQUEST (RD-5). The
--     branches of BOT and USER_LIQUIDATION accept exactly the rows of today (close_request_id is NULL in all of them).

--changeset memetrade:0034-bot-position-close-request
CREATE TABLE bot_position_close_request (
    request_id   uuid         PRIMARY KEY,
    bot_id       uuid         NOT NULL REFERENCES bot (bot_id) ON DELETE CASCADE,
    tenant_id    uuid         NOT NULL,
    user_id      uuid         NOT NULL,
    requested_at timestamptz  NOT NULL
);
CREATE INDEX bot_position_close_request_bot_idx ON bot_position_close_request (bot_id, requested_at DESC);
--rollback DROP TABLE bot_position_close_request;

--changeset memetrade:0034-real-close-item
CREATE TABLE real_close_item (
    request_id         uuid         NOT NULL,
    mint               varchar(44)  NOT NULL,
    tenant_id          uuid         NOT NULL,
    user_id            uuid         NOT NULL,
    bot_id             uuid         NOT NULL,
    planned_base_units bigint       NOT NULL,
    created_at         timestamptz  NOT NULL,
    wait_started_at    timestamptz  NULL,
    last_wait_reason   varchar(32)  NULL,
    ended_at           timestamptz  NULL,
    end_reason         varchar(32)  NULL,
    lease_owner        varchar(64)  NULL,
    lease_until        timestamptz  NULL,
    CONSTRAINT real_close_item_pk PRIMARY KEY (request_id, mint),
    CONSTRAINT real_close_item_planned_ck CHECK (planned_base_units > 0),
    CONSTRAINT real_close_item_end_ck CHECK ((ended_at IS NULL) = (end_reason IS NULL)),
    CONSTRAINT real_close_item_end_reason_ck CHECK (end_reason IS NULL OR end_reason IN ('NOTHING_TO_SELL',
        'OTHER_SALE_IN_PROGRESS', 'BOT_ORDER_IN_PROGRESS', 'REAL_DISABLED', 'EXIT_GUARD_WAIT',
        'POSITIONS_UNAVAILABLE')),
    CONSTRAINT real_close_item_wait_reason_ck CHECK (last_wait_reason IS NULL OR last_wait_reason IN (
        'OTHER_SALE_IN_PROGRESS', 'BOT_ORDER_IN_PROGRESS', 'REAL_DISABLED', 'EXIT_GUARD_WAIT',
        'POSITIONS_UNAVAILABLE')),
    CONSTRAINT real_close_item_wait_ck CHECK ((wait_started_at IS NULL) = (last_wait_reason IS NULL))
);
-- PD-4: the open item of a bot (hasOpen, the deletion and the commands) and the scan of the job.
CREATE INDEX real_close_item_open_bot_idx ON real_close_item (bot_id) WHERE ended_at IS NULL;
CREATE INDEX real_close_item_open_idx ON real_close_item (created_at) WHERE ended_at IS NULL;
--rollback DROP TABLE real_close_item;

--changeset memetrade:0034-real-close-outcome
CREATE TABLE real_close_outcome (
    request_id  uuid         PRIMARY KEY,
    tenant_id   uuid         NOT NULL,
    result      varchar(20)  NOT NULL,
    finished_at timestamptz  NOT NULL,
    CONSTRAINT real_close_outcome_result_ck CHECK (result IN ('COMPLETED', 'PARTIALLY_FAILED'))
);
--rollback DROP TABLE real_close_outcome;

--changeset memetrade:0034-real-order-close-request-id
-- No foreign key: the purge of real_order goes on as today (RD-5).
ALTER TABLE real_order ADD COLUMN close_request_id uuid NULL;
CREATE INDEX real_order_close_request_idx ON real_order (close_request_id) WHERE close_request_id IS NOT NULL;
--rollback DROP INDEX real_order_close_request_idx; ALTER TABLE real_order DROP COLUMN close_request_id;

--changeset memetrade:0034-real-order-origin-checks
-- RD-5: the origin CLOSE_REQUEST is a SELL of a bot with its request; the old rows satisfy the new shape.
ALTER TABLE real_order DROP CONSTRAINT real_order_origin_ck;
ALTER TABLE real_order ADD CONSTRAINT real_order_origin_ck
    CHECK (origin IN ('BOT', 'USER_LIQUIDATION', 'CLOSE_REQUEST'));
ALTER TABLE real_order DROP CONSTRAINT real_order_origin_shape_ck;
ALTER TABLE real_order ADD CONSTRAINT real_order_origin_shape_ck CHECK (
    (origin = 'BOT' AND bot_id IS NOT NULL AND liquidation_id IS NULL AND close_request_id IS NULL)
    OR (origin = 'USER_LIQUIDATION' AND liquidation_id IS NOT NULL AND bot_id IS NULL AND close_request_id IS NULL
        AND side = 'SELL')
    OR (origin = 'CLOSE_REQUEST' AND bot_id IS NOT NULL AND close_request_id IS NOT NULL AND liquidation_id IS NULL
        AND side = 'SELL'));
--rollback ALTER TABLE real_order DROP CONSTRAINT real_order_origin_shape_ck; ALTER TABLE real_order ADD CONSTRAINT real_order_origin_shape_ck CHECK ((origin = 'BOT' AND bot_id IS NOT NULL AND liquidation_id IS NULL) OR (origin = 'USER_LIQUIDATION' AND liquidation_id IS NOT NULL AND bot_id IS NULL AND side = 'SELL')); ALTER TABLE real_order DROP CONSTRAINT real_order_origin_ck; ALTER TABLE real_order ADD CONSTRAINT real_order_origin_ck CHECK (origin IN ('BOT', 'USER_LIQUIDATION'));

--changeset memetrade:0034-real-risk-evaluation-origin-checks
-- RD-5: the evaluation of a CLOSE_REQUEST sale carries its bot and its deterministic decision (SD-3).
ALTER TABLE real_risk_evaluation DROP CONSTRAINT real_risk_evaluation_origin_ck;
ALTER TABLE real_risk_evaluation ADD CONSTRAINT real_risk_evaluation_origin_ck
    CHECK (origin IN ('BOT', 'USER_LIQUIDATION', 'CLOSE_REQUEST'));
ALTER TABLE real_risk_evaluation DROP CONSTRAINT real_risk_evaluation_bot_ck;
ALTER TABLE real_risk_evaluation ADD CONSTRAINT real_risk_evaluation_bot_ck
    CHECK (origin = 'USER_LIQUIDATION' OR (bot_id IS NOT NULL AND decision_id IS NOT NULL));
--rollback ALTER TABLE real_risk_evaluation DROP CONSTRAINT real_risk_evaluation_bot_ck; ALTER TABLE real_risk_evaluation ADD CONSTRAINT real_risk_evaluation_bot_ck CHECK (origin <> 'BOT' OR (bot_id IS NOT NULL AND decision_id IS NOT NULL)); ALTER TABLE real_risk_evaluation DROP CONSTRAINT real_risk_evaluation_origin_ck; ALTER TABLE real_risk_evaluation ADD CONSTRAINT real_risk_evaluation_origin_ck CHECK (origin IN ('BOT', 'USER_LIQUIDATION'));

--changeset memetrade:0034-close-request-triggers splitStatements:false
-- Append-only for EVERY login, in the pattern of 0018 and 0033 (the function of 0018 is reused: its message names the
-- table and the operation, never a value). The request and the receipt never change; the cascade of the bot deletes
-- the request with the rights of the owner, and the application has no DELETE privilege (changeset below).
CREATE TRIGGER bot_position_close_request_no_update BEFORE UPDATE ON bot_position_close_request
    FOR EACH ROW EXECUTE FUNCTION real_risk_reject_change();
CREATE TRIGGER bot_position_close_request_no_truncate BEFORE TRUNCATE ON bot_position_close_request
    FOR EACH STATEMENT EXECUTE FUNCTION real_risk_reject_change();
CREATE TRIGGER real_close_outcome_no_update BEFORE UPDATE ON real_close_outcome
    FOR EACH ROW EXECUTE FUNCTION real_risk_reject_change();
CREATE TRIGGER real_close_outcome_no_truncate BEFORE TRUNCATE ON real_close_outcome
    FOR EACH STATEMENT EXECUTE FUNCTION real_risk_reject_change();
--rollback DROP TRIGGER real_close_outcome_no_truncate ON real_close_outcome; DROP TRIGGER real_close_outcome_no_update ON real_close_outcome; DROP TRIGGER bot_position_close_request_no_truncate ON bot_position_close_request; DROP TRIGGER bot_position_close_request_no_update ON bot_position_close_request;

--changeset memetrade:0034-close-request-privileges splitStatements:false
-- Privilege matrix in the pattern of 0018, 0032 and 0033. The default privileges of db-bootstrap give the application
-- login SELECT, INSERT, UPDATE and DELETE on every new table; whatever its name (it comes from .env), every non-owner
-- grantee other than risk_retention loses every privilege and the INSERT holders (the application) get back exactly:
-- SELECT and INSERT on the request and on the receipt; SELECT, INSERT and UPDATE on the items (the wait, the end and the
-- lease change). TRUNCATE is revoked from the owner too.
REVOKE ALL ON bot_position_close_request, real_close_item, real_close_outcome FROM PUBLIC;
DO $$
DECLARE
    spec record;
    grantee_name text;
    writers text[];
BEGIN
    FOR spec IN
        SELECT * FROM (VALUES
            ('bot_position_close_request', 'SELECT, INSERT'),
            ('real_close_item', 'SELECT, INSERT, UPDATE'),
            ('real_close_outcome', 'SELECT, INSERT')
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
