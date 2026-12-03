// 261201-bot-delete-discovery U2 (performance-design.md PD-2; NFR4.1, NFR4.2, NFR4.7): the scenarios pnl-by-mode and u5
// run with 30% of the bots of each person marked as deleted, half of them with history and half without, marked by the
// real route DELETE /api/v1/bots/{botId} (never by SQL). The limits of the scenarios (PNL_LIMITS, U5_LIMITS) do not
// change. Pure planning plus one function that drives the routes through an injected io, so the node:test files check
// the fraction without a server.
import { randomUUID } from 'node:crypto';

/** The share of the bots of each person marked as deleted (NFR4.1, NFR4.2; never lowered). */
export const DELETED_SHARE = 0.3;

/**
 * How many bots of one person to mark. The deletion of a REAL bot is refused until the U4, so the marks are PAPER bots:
 * `existing` bots of the seed that have history (stopped, then deleted) and `created` new PAPER bots (validated, half
 * of them started and stopped so they have a ledger history too). With `fromExisting` false (u5, whose 3 ACTIVE bots
 * per person carry the cycles of the measure) every mark is a new bot.
 *
 * @param {{ total: number, share?: number, fromExisting?: boolean, existingAvailable?: number }} input
 * @returns {{ marked: number, existing: number, created: number, total: number }}
 */
export function deletionPlan({ total, share = DELETED_SHARE, fromExisting = true, existingAvailable = total }) {
  if (!Number.isInteger(total) || total < 0) throw new Error('total must be a whole number of bots');
  if (!(share > 0 && share < 1)) throw new Error('share must be between 0 and 1');
  for (let created = 0; created <= 1_000; created++) {
    const all = total + created;
    const marked = Math.max(0, Math.ceil(share * all - 1e-9));
    const existing = fromExisting ? Math.min(existingAvailable, marked - created) : 0;
    if (existing < 0) continue;
    if (existing + created === marked && created >= (fromExisting ? Math.floor(marked / 2) : marked)) {
      return { marked, existing, created, total: all };
    }
  }
  throw new Error('no plan of deletions for this person');
}

/** The share of marked bots a plan reaches. */
export function markedShare(plan) {
  return plan.total === 0 ? 0 : plan.marked / plan.total;
}

const PARAMETERS = {
  windowMinutes: '15',
  volumeGrowthMinPct: '20.0000',
  priceRiseMinPct: '2.0000',
  takeProfitPct: '10.0000',
  stopLossPct: '5.0000',
  maxHoldMinutes: '240',
  buyFractionPct: '10.0000',
};

const LIMITS = {
  maxOrderSize: '100.000000',
  maxTokenExposure: '200.000000',
  maxTotalExposure: '500.000000',
  maxDailyLoss: '50.000000',
  maxDrawdown: '10.0000',
  maxSlippage: '2.0000',
  minLiquidity: '10000.000000',
  minIntervalSeconds: 240,
};

/**
 * Marks the bots of one person by the routes of the api, following `plan`.
 *
 * @param {{ person: object, plan: ReturnType<typeof deletionPlan>, existingIds: string[], io: { request: Function } }} input
 *   `io.request(person, method, route, body?)` answers `{ status, body }` with the Idempotency-Key already sent
 * @returns {Promise<{ marked: number, refused: number, withHistory: number }>}
 */
export async function seedDeletions({ person, plan, existingIds, io }) {
  let marked = 0;
  let refused = 0;
  let withHistory = 0;
  const remove = async (botId) => {
    const answer = await io.request(person, 'DELETE', `/api/v1/bots/${botId}`);
    if (answer.status === 200 && answer.body?.outcome === 'MARKED') {
      marked++;
      return true;
    }
    refused++;
    return false;
  };
  for (const botId of existingIds.slice(0, plan.existing)) {
    await io.request(person, 'POST', `/api/v1/bots/${botId}/commands/stop`);
    if (await remove(botId)) withHistory++;
  }
  for (let i = 0; i < plan.created; i++) {
    const created = await io.request(person, 'POST', '/api/v1/bots', {
      templateId: 'MOMENTUM_VOLUME',
      name: `Excluido carga ${i + 1}`,
    });
    if (created.status !== 201) throw new Error(`a bot to delete was not created (${created.status})`);
    const botId = created.body.botId;
    const draft = `/api/v1/bots/${botId}/draft`;
    await io.request(person, 'PUT', draft, {
      step: 1,
      parameters: PARAMETERS,
      tokenSelection: { kind: 'DISCOVERY', tokens: [], rules: [] },
    });
    await io.request(person, 'PUT', draft, { step: 2, virtualBalance: '1000.000000', limits: LIMITS });
    await io.request(person, 'PUT', draft, { step: 3 });
    // Half of the new bots get a history: started (the PAPER account is funded) and stopped at once.
    // A start refused (the limit of 3 ACTIVE bots of the person, for one) leaves the bot VALIDATED, without history.
    let history = false;
    if (i % 2 === 0 && plan.existing === 0) {
      const started = await io.request(person, 'POST', `/api/v1/bots/${botId}/commands/start`);
      if (started.status === 200) {
        await io.request(person, 'POST', `/api/v1/bots/${botId}/commands/stop`);
        history = true;
      }
    }
    if ((await remove(botId)) && history) withHistory++;
  }
  return { marked, refused, withHistory };
}

/** The io of the scripts: authenticated fetch with a fresh Idempotency-Key on every state change. */
export function deletionIo(api, signIn) {
  return {
    request: async (person, method, route, body) => {
      const send = () =>
        fetch(`${api}${route}`, {
          method,
          headers: {
            Authorization: `Bearer ${person.token}`,
            'Idempotency-Key': randomUUID(),
            ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
          },
          body: body === undefined ? undefined : JSON.stringify(body),
        });
      let response = await send();
      if (response.status === 401) {
        await signIn(person);
        response = await send();
      }
      return { status: response.status, body: await response.json().catch(() => null) };
    },
  };
}
