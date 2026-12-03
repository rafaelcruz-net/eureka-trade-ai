import { ApiError, createApiClient } from '@/lib/api/client';
import { guestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';

/**
 * 261201-bot-delete-discovery U2, Step 20 (C2): the deletion is a DELETE on the bot and the undo a POST on its
 * deletion, both with the Idempotency-Key the dialog chose; a refused deletion carries its state and its open
 * positions in the error.
 */
describe('the routes of the deletion of a bot', () => {
  function apiAnswering(status: number, body: unknown) {
    const calls: Array<[string, RequestInit]> = [];
    const fetchImpl = jest.fn(async (url: string, init: RequestInit) => {
      calls.push([url, init]);
      return {
        ok: status < 400,
        status,
        json: async () => body,
        headers: { get: () => null },
      } as unknown as Response;
    });
    tokenStore.set('access-token-value');
    const api = guestApi(
      createApiClient({ baseUrl: 'http://api', fetchImpl: fetchImpl as unknown as typeof fetch }),
    );
    return { api, calls };
  }

  it('deletes with DELETE and undoes with POST, each with the key of the screen', async () => {
    const { api, calls } = apiAnswering(200, {
      outcome: 'MARKED',
      undoDeadline: '2026-12-03T12:00:15Z',
    });

    await api.deleteBot('bot-1', 'key-1');
    await api.undoBotDeletion('bot-1', 'key-2');

    expect(calls.map(([url, init]) => `${init.method} ${url}`)).toEqual([
      'DELETE http://api/api/v1/bots/bot-1',
      'POST http://api/api/v1/bots/bot-1/deletion/undo',
    ]);
    const header = (i: number, name: string) =>
      (calls[i]?.[1].headers as Record<string, string>)[name];
    expect(header(0, 'Idempotency-Key')).toBe('key-1');
    expect(header(1, 'Idempotency-Key')).toBe('key-2');
    expect(header(0, 'Authorization')).toBe('Bearer access-token-value');
  });

  it('a refused deletion carries the reason, the state and the open positions', async () => {
    const { api } = apiAnswering(409, {
      code: 'BOT_DELETE_NOT_ALLOWED',
      reason: 'OPEN_POSITION',
      state: 'STOPPED',
      openPositions: 2,
      correlationId: 'c-1',
    });

    const failure = await api.deleteBot('bot-1', 'key-1').catch((error: unknown) => error);

    expect(failure).toBeInstanceOf(ApiError);
    expect((failure as ApiError).code).toBe('BOT_DELETE_NOT_ALLOWED');
    expect((failure as ApiError).reason).toBe('OPEN_POSITION');
    expect((failure as ApiError).deletion).toEqual({ state: 'STOPPED', openPositions: 2 });
  });

  it('any other problem has no extension of the deletion', async () => {
    const { api } = apiAnswering(409, { code: 'BOT_CONFLICT', correlationId: 'c-2' });

    const failure = (await api
      .deleteBot('bot-1', 'key-1')
      .catch((error: unknown) => error)) as ApiError;

    expect(failure.code).toBe('BOT_CONFLICT');
    expect(failure.deletion).toBeUndefined();
  });
});
