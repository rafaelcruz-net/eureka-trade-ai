--liquibase formatted sql

-- 261201-bot-delete-discovery U1 (performance-design.md PD-1, NFR4.3, NFR4.7, NFR10.1): the read model of the cycle
-- selection, one row per token with the value the FieldResolver shows (NULL when UNKNOWN or divergent), written only
-- by MarketTokenResolvedRefresher in the worker. Expand only: new tables and a new column with a default, so the
-- previous image keeps writing market_observation (INSERT takes the default; its DO UPDATE keeps the old value, which
-- the 15-minute sweep covers). The table starts empty; the first run of the refresher fills it.

--changeset memetrade:0031-market-observation-recorded-at
ALTER TABLE market_observation ADD COLUMN recorded_at timestamptz NOT NULL DEFAULT clock_timestamp();
CREATE INDEX market_observation_recorded_at_idx ON market_observation (recorded_at);
--rollback DROP INDEX market_observation_recorded_at_idx;
--rollback ALTER TABLE market_observation DROP COLUMN recorded_at;

--changeset memetrade:0031-market-token-resolved
CREATE TABLE market_token_resolved (
    chain               varchar(64)  NOT NULL,
    mint                varchar(44)  NOT NULL,
    liquidity           numeric      NULL,
    liquidity_at        timestamptz  NULL,
    volume_24h          numeric      NULL,
    volume_24h_at       timestamptz  NULL,
    holders             numeric      NULL,
    holders_at          timestamptz  NULL,
    token_created_at    timestamptz  NULL,
    token_created_at_at timestamptz  NULL,
    resolved_at         timestamptz  NOT NULL,
    CONSTRAINT market_token_resolved_pk PRIMARY KEY (chain, mint),
    CONSTRAINT market_token_resolved_token_fk FOREIGN KEY (chain, mint) REFERENCES token (chain, mint),
    CONSTRAINT market_token_resolved_pairs_ck CHECK ((liquidity IS NULL) = (liquidity_at IS NULL)
        AND (volume_24h IS NULL) = (volume_24h_at IS NULL) AND (holders IS NULL) = (holders_at IS NULL)
        AND (token_created_at IS NULL) = (token_created_at_at IS NULL))
);
CREATE INDEX market_token_resolved_liq_idx
    ON market_token_resolved (liquidity DESC, mint COLLATE "C", chain COLLATE "C") WHERE liquidity IS NOT NULL;
--rollback DROP TABLE market_token_resolved;

--changeset memetrade:0031-market-resolved-refresh-state
CREATE TABLE market_resolved_refresh_state (
    id           smallint     PRIMARY KEY,
    watermark    timestamptz  NOT NULL,
    live_sources jsonb        NOT NULL,
    last_sweep_at timestamptz NOT NULL,
    CONSTRAINT market_resolved_refresh_state_single_ck CHECK (id = 1)
);
--rollback DROP TABLE market_resolved_refresh_state;
