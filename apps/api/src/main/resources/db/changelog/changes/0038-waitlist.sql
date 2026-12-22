--liquibase formatted sql

-- 261221-site-comercial U1 (FR2.5, FR2.7, FR5.5; BR1.3, BR1.4, BR1.6; PD-1, PD-2, SD-7): the invitation requests of the
-- commercial site and the count of new requests per UTC day, owned by the waitlist module. A request holds only its
-- identifier, the normalized e-mail and the instant; one e-mail has at most one request. A request leaves the table 90
-- days after it was made (the hourly purge of the api) or when it becomes an invitation. The daily total has no
-- personal data and never goes down. No foreign key and no other table of the application involved. Expand only: the
-- rollback of an image keeps both tables.

--changeset memetrade:0038-waitlist-request
CREATE TABLE waitlist_request (
    request_id   uuid         NOT NULL,
    email        varchar(254) NOT NULL,
    requested_at timestamptz  NOT NULL,
    CONSTRAINT waitlist_request_pk PRIMARY KEY (request_id),
    CONSTRAINT waitlist_request_email_uq UNIQUE (email)
);
-- PD-2: the list by cursor and the purge read from the oldest request on.
CREATE INDEX waitlist_request_requested_idx ON waitlist_request (requested_at, request_id);
--rollback DROP TABLE waitlist_request;

--changeset memetrade:0038-waitlist-daily-total
CREATE TABLE waitlist_daily_total (
    day          date    NOT NULL,
    new_requests integer NOT NULL,
    CONSTRAINT waitlist_daily_total_pk PRIMARY KEY (day),
    CONSTRAINT waitlist_daily_total_ck CHECK (new_requests >= 0)
);
--rollback DROP TABLE waitlist_daily_total;

--changeset memetrade:0038-waitlist-privileges splitStatements:false
-- SD-7: the default privileges of db-bootstrap give the application login SELECT, INSERT, UPDATE and DELETE on every new
-- table; whatever its name (it comes from .env), every non-owner grantee keeps those four on the requests and only
-- SELECT, INSERT and UPDATE on the totals; nobody but the owner truncates.
REVOKE ALL ON waitlist_request, waitlist_daily_total FROM PUBLIC;
DO $$
DECLARE
    grantee_name text;
BEGIN
    FOR grantee_name IN
        SELECT DISTINCT r.rolname
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid IN ('waitlist_request'::regclass, 'waitlist_daily_total'::regclass) AND a.grantee <> c.relowner
    LOOP
        EXECUTE format('REVOKE TRUNCATE, REFERENCES, TRIGGER ON waitlist_request FROM %I', grantee_name);
        EXECUTE format('REVOKE DELETE, TRUNCATE, REFERENCES, TRIGGER ON waitlist_daily_total FROM %I', grantee_name);
    END LOOP;
END
$$;
--rollback SELECT 1;
