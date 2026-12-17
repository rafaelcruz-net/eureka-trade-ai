--liquibase formatted sql

-- 261216-web-canvas-fidelity U2 (US2.2; BR2.1, BR2.3; NFR8.6, NFR8.13; performance-design.md "Última ordem na lista de
-- bots"): the last CONFIRMED order of each REAL bot of the list, read in one statement per page (unnest of the bot ids
-- and a lateral "order by updated_at desc limit 1"). CONFIRMED is a final state: no write changes the row after it
-- (every transition is a compare-and-set on a non-final state), so updated_at is the instant of the confirmation.
-- Partial and additive: no column nor index is removed, the order table gets no new write. Expand only: the rollback of
-- an image keeps it.

--changeset memetrade:0037-real-order-bot-confirmed-idx
CREATE INDEX real_order_bot_confirmed_idx ON real_order (bot_id, updated_at DESC) WHERE state = 'CONFIRMED';
--rollback DROP INDEX real_order_bot_confirmed_idx;
