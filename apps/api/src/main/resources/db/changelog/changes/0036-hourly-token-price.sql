--liquibase formatted sql

-- 261211-canvas-charts U3 (BR1.3, BR1.6, BR2.1 to BR2.3; ADR-002; NFR5.1, NFR5.2, NFR13.1): the closing price of each
-- whole UTC hour of the tokens of the scanner list, owned by the marketdata module (MarketPriceHistory). One row per
-- (chain, mint, hour), written once by the hourly price pass of the worker, in one statement per hour, and never
-- updated; the pass deletes the rows older than 7 days. Market data only: no account, no personal data, outside the
-- retention catalog of personal data. UNKNOWN means "the hour had no valid sample" (read as NO_SAMPLE) and carries no
-- price; KNOWN carries the exact price of the sample, never rounded. No foreign key: the write must never lock the token
-- registry. Expand only: the rollback of an image keeps it.

--changeset memetrade:0036-hourly-token-price
CREATE TABLE hourly_token_price (
    chain       varchar(64)  NOT NULL,
    mint        varchar(44)  NOT NULL,
    hour_start  timestamptz  NOT NULL,
    status      varchar(8)   NOT NULL,
    price       numeric      NULL,
    recorded_at timestamptz  NOT NULL,
    CONSTRAINT hourly_token_price_pk PRIMARY KEY (chain, mint, hour_start),
    CONSTRAINT hourly_token_price_status_ck CHECK (
        (status = 'KNOWN' AND price IS NOT NULL)
        OR (status = 'UNKNOWN' AND price IS NULL)),
    -- The same domain as the samples it comes from: never negative, at most 18 decimal places.
    CONSTRAINT hourly_token_price_price_ck CHECK (price IS NULL OR (price >= 0 AND scale(price) <= 18)),
    CONSTRAINT hourly_token_price_whole_hour_ck
        CHECK (hour_start = date_trunc('hour', hour_start AT TIME ZONE 'UTC') AT TIME ZONE 'UTC'),
    CONSTRAINT hourly_token_price_recorded_ck CHECK (recorded_at >= hour_start + interval '65 minutes')
);
-- BR3.4: the latest hour of the table (L) and the purge of 7 days read the hours across tokens.
CREATE INDEX hourly_token_price_hour_idx ON hourly_token_price (hour_start);
--rollback DROP TABLE hourly_token_price;

--changeset memetrade:0036-hourly-token-price-privileges splitStatements:false
-- BR1.6: a point never changes. The default privileges of db-bootstrap give the application login SELECT, INSERT,
-- UPDATE and DELETE on every new table; whatever its name (it comes from .env), every non-owner grantee keeps only
-- SELECT, INSERT and DELETE (the purge of 7 days); nobody but the owner updates or truncates.
REVOKE ALL ON hourly_token_price FROM PUBLIC;
DO $$
DECLARE
    grantee_name text;
BEGIN
    FOR grantee_name IN
        SELECT DISTINCT r.rolname
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid = 'hourly_token_price'::regclass AND a.grantee <> c.relowner
    LOOP
        EXECUTE format('REVOKE UPDATE, TRUNCATE, REFERENCES, TRIGGER ON hourly_token_price FROM %I', grantee_name);
    END LOOP;
END
$$;
--rollback SELECT 1;
