--liquibase formatted sql

-- 261201-bot-delete-discovery U1 (BR1.4, BR4.4, OD-2, NFR10.1). Expand only:
--   * bot.active_since: when the bot last became ACTIVE (start or resume), for the 24-hour starvation gauge; filled
--     with activated_at for the bots ACTIVE today. The previous image does not write it (it stays as it was).
--   * bot_creation_fact: the selection kind of a bot at its creation, for the goals of the beta; erased with the
--     account (NFR3.9).
-- The kind of the selection is NOT written into token_selection here: it is derived on read (BR4.4).

--changeset memetrade:0029-bot-active-since
ALTER TABLE bot ADD COLUMN active_since timestamptz NULL;
UPDATE bot SET active_since = activated_at WHERE state = 'ACTIVE';
--rollback ALTER TABLE bot DROP COLUMN active_since;

--changeset memetrade:0029-bot-creation-fact
CREATE TABLE bot_creation_fact (
    bot_id                     uuid         PRIMARY KEY REFERENCES bot (bot_id) ON DELETE CASCADE,
    tenant_id                  uuid         NOT NULL REFERENCES tenant (tenant_id),
    selection_kind_at_creation varchar(16)  NOT NULL,
    created_at                 timestamptz  NOT NULL,
    CONSTRAINT bot_creation_fact_kind_ck
        CHECK (selection_kind_at_creation IN ('DISCOVERY', 'CUSTOM_RULES', 'TOKENS'))
);
CREATE INDEX bot_creation_fact_tenant_idx ON bot_creation_fact (tenant_id);
--rollback DROP TABLE bot_creation_fact;
