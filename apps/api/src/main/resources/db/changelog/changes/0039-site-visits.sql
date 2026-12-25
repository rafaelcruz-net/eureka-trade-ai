--liquibase formatted sql

-- 261221-site-comercial U6 (FR5.1; BR1.1, BR1.2; SD-4, SD-7): how many times the page of the commercial site was opened
-- in each UTC day, owned by the sitevisits module. It holds only the day and a number: no address, browser, key or
-- instant of anyone, so it is not personal data, has no retention and grows one row a day. No foreign key and no other
-- table of the application involved. Expand only: the rollback of an image keeps the table.

--changeset memetrade:0039-site-visit-day
CREATE TABLE site_visit_day (
    day    date   NOT NULL,
    visits bigint NOT NULL,
    CONSTRAINT site_visit_day_pk PRIMARY KEY (day),
    CONSTRAINT site_visit_day_ck CHECK (visits >= 0)
);
--rollback DROP TABLE site_visit_day;

--changeset memetrade:0039-site-visits-privileges splitStatements:false
-- SD-7: the default privileges of db-bootstrap give the application login SELECT, INSERT, UPDATE and DELETE on every new
-- table; whatever its name (it comes from .env), every non-owner grantee keeps only SELECT, INSERT and UPDATE here.
REVOKE ALL ON site_visit_day FROM PUBLIC;
DO $$
DECLARE
    grantee_name text;
BEGIN
    FOR grantee_name IN
        SELECT DISTINCT r.rolname
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        JOIN pg_roles r ON r.oid = a.grantee
        WHERE c.oid = 'site_visit_day'::regclass AND a.grantee <> c.relowner
    LOOP
        EXECUTE format('REVOKE DELETE, TRUNCATE, REFERENCES, TRIGGER ON site_visit_day FROM %I', grantee_name);
    END LOOP;
END
$$;
--rollback SELECT 1;
