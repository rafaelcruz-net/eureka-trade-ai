--liquibase formatted sql

-- 261229-cadastro-usuario U4 (FR4.6, FR4.8; BR2.3, BR5.1, BR5.3; C12, RD-4): the mark of a refused registration, owned by
-- the identity module, and the reason ACCOUNT_RESTRICTED in every closed list a refused buy is written to. The mark holds
-- the account, the code and the instant, and nothing the person typed; it leaves the database with a valid registration
-- and with the anonymization of the account. Expand only: the previous image writes the same values as before and never
-- reads the new table. It cannot read a row that already holds ACCOUNT_RESTRICTED, which docs/runbooks says.

--changeset memetrade:0041-registration-refusal
CREATE TABLE registration_refusal (
    user_id    uuid        NOT NULL,
    tenant_id  uuid        NOT NULL,
    reason     varchar(16) NOT NULL,
    refused_at timestamptz NOT NULL,
    -- At most one per account: a new refusal replaces the reason and the instant (BR2.3).
    CONSTRAINT registration_refusal_pk PRIMARY KEY (user_id),
    CONSTRAINT registration_refusal_user_fk FOREIGN KEY (user_id) REFERENCES app_user (user_id),
    CONSTRAINT registration_refusal_reason_ck CHECK (reason IN ('UNDERAGE', 'CPF_IN_USE'))
);
--rollback DROP TABLE registration_refusal;

--changeset memetrade:0041-account-restricted-reason
-- BR5.1, BR5.3: each list is replaced by a wider one in the same step. The rollback of the lists only works while no row
-- holds the new values (ACCOUNT_RESTRICTED, RESTRICTED): with one, PostgreSQL refuses the narrower list and nothing
-- changes. In production a migration is never rolled back, only the image.
ALTER TABLE order_rejection DROP CONSTRAINT order_rejection_reasons_ck;
ALTER TABLE order_rejection ADD CONSTRAINT order_rejection_reasons_ck CHECK (
    reasons ~ ('^(ORDER_SIZE|TOKEN_EXPOSURE|TOTAL_EXPOSURE|SLIPPAGE'
        || '|MIN_LIQUIDITY|STALE_DATA|INTERVAL|DUPLICATE|INSUFFICIENT_PAPER_BALANCE|DAILY_LOSS|DRAWDOWN'
        || '|ACCOUNT_RESTRICTED)'
        || '(,(ORDER_SIZE|TOKEN_EXPOSURE|TOTAL_EXPOSURE|SLIPPAGE|MIN_LIQUIDITY|STALE_DATA|INTERVAL|DUPLICATE'
        || '|INSUFFICIENT_PAPER_BALANCE|DAILY_LOSS|DRAWDOWN|ACCOUNT_RESTRICTED))*$'));
ALTER TABLE rejection_reason_detail DROP CONSTRAINT rejection_reason_detail_reason_ck;
ALTER TABLE rejection_reason_detail ADD CONSTRAINT rejection_reason_detail_reason_ck CHECK (
    reason IN ('ORDER_SIZE', 'TOKEN_EXPOSURE', 'TOTAL_EXPOSURE', 'SLIPPAGE', 'MIN_LIQUIDITY', 'STALE_DATA', 'INTERVAL',
        'DUPLICATE', 'INSUFFICIENT_PAPER_BALANCE', 'DAILY_LOSS', 'DRAWDOWN', 'ACCOUNT_RESTRICTED'));
ALTER TABLE rejection_reason_detail DROP CONSTRAINT rejection_reason_detail_measured_ck;
ALTER TABLE rejection_reason_detail ADD CONSTRAINT rejection_reason_detail_measured_ck CHECK (
    measured IN ('UNKNOWN', 'RESTRICTED') OR measured ~ '^-?[0-9]+(\.[0-9]+)?$'
    OR measured ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$');
ALTER TABLE real_risk_evaluation DROP CONSTRAINT real_risk_evaluation_code_value_ck;
ALTER TABLE real_risk_evaluation ADD CONSTRAINT real_risk_evaluation_code_value_ck CHECK (
    code IS NULL OR code IN ('REAL_PAUSED', 'SIMULATED_SOURCE_ACTIVE', 'TOKEN_NOT_ELIGIBLE', 'STALE_DATA',
        'REAL_LIMIT_EXCEEDED', 'REAL_CAP_EXCEEDED', 'ACCOUNT_RESTRICTED'));
ALTER TABLE real_decision_request DROP CONSTRAINT real_decision_request_discard_value_ck;
ALTER TABLE real_decision_request ADD CONSTRAINT real_decision_request_discard_value_ck CHECK (
    discard_reason IS NULL OR discard_reason IN ('RESERVATION_EXPIRED', 'BOT_NOT_OWNED', 'ORDER_IN_PROGRESS',
        'STATE_CHANGED', 'LIQUIDATION_ACTIVE', 'REAL_DISABLED', 'EXIT_CANCEL_TIMEOUT', 'NOTHING_TO_SELL',
        'ACCOUNT_RESTRICTED'));
ALTER TABLE real_order DROP CONSTRAINT real_order_failure_value_ck;
ALTER TABLE real_order ADD CONSTRAINT real_order_failure_value_ck CHECK (
    failure_code IS NULL OR failure_code IN ('QUOTE_EXPIRED', 'UPSTREAM_UNAVAILABLE', 'SIGNING_REFUSED',
        'SLIPPAGE_EXCEEDED', 'BLOCKHASH_EXPIRED', 'CHAIN_REJECTED', 'SIGNING_DEADLINE_EXPIRED', 'USER_REJECTED',
        'MODE_LOWERED', 'REAL_DISABLED', 'PAUSED', 'KILL_SWITCH', 'RISK_REJECTED', 'ROUTE_TOO_LARGE', 'LIQUIDATION',
        'NO_ROUTE', 'ACCOUNT_RESTRICTED'));
--rollback ALTER TABLE order_rejection DROP CONSTRAINT order_rejection_reasons_ck;
--rollback ALTER TABLE order_rejection ADD CONSTRAINT order_rejection_reasons_ck CHECK (
--rollback     reasons ~ ('^(ORDER_SIZE|TOKEN_EXPOSURE|TOTAL_EXPOSURE|SLIPPAGE'
--rollback         || '|MIN_LIQUIDITY|STALE_DATA|INTERVAL|DUPLICATE|INSUFFICIENT_PAPER_BALANCE|DAILY_LOSS|DRAWDOWN)'
--rollback         || '(,(ORDER_SIZE|TOKEN_EXPOSURE|TOTAL_EXPOSURE|SLIPPAGE|MIN_LIQUIDITY|STALE_DATA|INTERVAL|DUPLICATE'
--rollback         || '|INSUFFICIENT_PAPER_BALANCE|DAILY_LOSS|DRAWDOWN))*$'));
--rollback ALTER TABLE rejection_reason_detail DROP CONSTRAINT rejection_reason_detail_reason_ck;
--rollback ALTER TABLE rejection_reason_detail ADD CONSTRAINT rejection_reason_detail_reason_ck CHECK (
--rollback     reason IN ('ORDER_SIZE', 'TOKEN_EXPOSURE', 'TOTAL_EXPOSURE', 'SLIPPAGE', 'MIN_LIQUIDITY', 'STALE_DATA',
--rollback         'INTERVAL', 'DUPLICATE', 'INSUFFICIENT_PAPER_BALANCE', 'DAILY_LOSS', 'DRAWDOWN'));
--rollback ALTER TABLE rejection_reason_detail DROP CONSTRAINT rejection_reason_detail_measured_ck;
--rollback ALTER TABLE rejection_reason_detail ADD CONSTRAINT rejection_reason_detail_measured_ck CHECK (
--rollback     measured = 'UNKNOWN' OR measured ~ '^-?[0-9]+(\.[0-9]+)?$'
--rollback     OR measured ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$');
--rollback ALTER TABLE real_risk_evaluation DROP CONSTRAINT real_risk_evaluation_code_value_ck;
--rollback ALTER TABLE real_risk_evaluation ADD CONSTRAINT real_risk_evaluation_code_value_ck CHECK (
--rollback     code IS NULL OR code IN ('REAL_PAUSED', 'SIMULATED_SOURCE_ACTIVE', 'TOKEN_NOT_ELIGIBLE', 'STALE_DATA',
--rollback         'REAL_LIMIT_EXCEEDED', 'REAL_CAP_EXCEEDED'));
--rollback ALTER TABLE real_decision_request DROP CONSTRAINT real_decision_request_discard_value_ck;
--rollback ALTER TABLE real_decision_request ADD CONSTRAINT real_decision_request_discard_value_ck CHECK (
--rollback     discard_reason IS NULL OR discard_reason IN ('RESERVATION_EXPIRED', 'BOT_NOT_OWNED', 'ORDER_IN_PROGRESS',
--rollback         'STATE_CHANGED', 'LIQUIDATION_ACTIVE', 'REAL_DISABLED', 'EXIT_CANCEL_TIMEOUT', 'NOTHING_TO_SELL'));
--rollback ALTER TABLE real_order DROP CONSTRAINT real_order_failure_value_ck;
--rollback ALTER TABLE real_order ADD CONSTRAINT real_order_failure_value_ck CHECK (
--rollback     failure_code IS NULL OR failure_code IN ('QUOTE_EXPIRED', 'UPSTREAM_UNAVAILABLE', 'SIGNING_REFUSED',
--rollback         'SLIPPAGE_EXCEEDED', 'BLOCKHASH_EXPIRED', 'CHAIN_REJECTED', 'SIGNING_DEADLINE_EXPIRED', 'USER_REJECTED',
--rollback         'MODE_LOWERED', 'REAL_DISABLED', 'PAUSED', 'KILL_SWITCH', 'RISK_REJECTED', 'ROUTE_TOO_LARGE',
--rollback         'LIQUIDATION', 'NO_ROUTE'));

--changeset memetrade:0041-registration-refusal-privileges splitStatements:false
-- RD-4: the default privileges of db-bootstrap give the application login SELECT, INSERT, UPDATE and DELETE on every new
-- table; whatever its name (it comes from .env), every non-owner grantee keeps only those four.
REVOKE ALL ON registration_refusal FROM PUBLIC;
DO $$
DECLARE
    grantee_name text;
BEGIN
    FOR grantee_name IN
        SELECT DISTINCT r.rolname
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid = 'registration_refusal'::regclass AND a.grantee <> c.relowner
    LOOP
        EXECUTE format('REVOKE TRUNCATE, REFERENCES, TRIGGER ON registration_refusal FROM %I', grantee_name);
    END LOOP;
END
$$;
--rollback SELECT 1;
