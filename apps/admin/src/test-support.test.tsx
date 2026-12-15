/**
 * 261213-canvas-fidelity U5 (step 2, NFR13.2): the helper that counts the reads of a screen. It drops the
 * methods of the session (renewal and idempotency key) and, only with `inShell`, the read of the frame.
 */
import { FRAME_METHODS, SESSION_METHODS, fakeAdminApi, screenCalls } from '@/test-support';

describe('screenCalls', () => {
  it('names only methods of the fake API in SESSION_METHODS and FRAME_METHODS', () => {
    const api = fakeAdminApi();
    for (const name of [...SESSION_METHODS, ...FRAME_METHODS]) {
      expect(typeof (api as unknown as Record<string, unknown>)[name]).toBe('function');
    }
  });

  it('returns an empty list when nothing was called', () => {
    expect(screenCalls(fakeAdminApi())).toEqual([]);
  });

  it('ignores the renewal of the session and the idempotency key', async () => {
    const api = fakeAdminApi();
    await api.refreshSession();
    api.newKey();
    expect(screenCalls(api)).toEqual([]);
    expect(screenCalls(api, { inShell: true })).toEqual([]);
  });

  it('ignores the read of the frame only with inShell', async () => {
    const api = fakeAdminApi();
    await api.getKillSwitch();
    expect(screenCalls(api)).toEqual(['getKillSwitch']);
    expect(screenCalls(api, { inShell: true })).toEqual([]);
  });

  it('returns the names in alphabetical order, without repetition', async () => {
    const api = fakeAdminApi();
    await api.listRealUsers(null);
    await api.getSystemStatus();
    await api.getSystemStatus();
    await api.listInvites(null);
    expect(screenCalls(api)).toEqual(['getSystemStatus', 'listInvites', 'listRealUsers']);
  });

  it('counts a call that failed', async () => {
    const api = fakeAdminApi();
    await expect(api.getBetaGoals()).rejects.toThrow();
    expect(screenCalls(api)).toEqual(['getBetaGoals']);
  });
});
