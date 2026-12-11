import { adminRealMessages } from '@/features/real/messages';
import {
  DATA_REQUEST_VARIANTS,
  DIVERGENCE_STATES,
  FALLBACK_VARIANT,
  GOAL_VARIANTS,
  INVITE_VARIANTS,
  KILL_SWITCH_BADGE_SIZE,
  RELEASE_STATES,
  SOURCE_VARIANTS,
  dataRequestVariant,
  deadlineVariant,
  divergenceVariant,
  goalVariant,
  inviteVariant,
  killSwitchVariant,
  releaseVariant,
  sourceVariant,
} from '@/lib/status-variants';
import { messages } from '@/lib/i18n/messages';

/**
 * 261210-restyle-v2 U4 (BR3.1 to BR3.7; Q1; US4.2, US4.3; NFR8.1): one row per key of each family, from the table of
 * Q1 in functional-spec.md "Selos de estado", and the value outside the map, which is always `neutral` and never
 * `success`. The release and divergence keys are checked against the REAL catalogs, the others against the catalogs
 * the screens print, so a key the screen knows never falls to the fallback by a typo.
 */
describe('the variant of each state of the admin (Q1)', () => {
  it.each([
    ['PENDING', 'warning'],
    ['USED', 'success'],
    ['EXPIRED', 'neutral'],
    ['REVOKED', 'neutral'],
  ])('invite %s is %s (BR3.1)', (status, variant) => {
    expect(inviteVariant(status)).toBe(variant);
  });

  it.each([
    ['RECEIVED', 'neutral'],
    ['AWAITING_VERIFICATION', 'warning'],
    ['IN_PROGRESS', 'warning'],
    ['DONE', 'success'],
    ['REFUSED', 'error'],
  ])('LGPD request %s is %s (BR3.2)', (status, variant) => {
    expect(dataRequestVariant(status)).toBe(variant);
  });

  it.each([
    [{ overdue: true, dueSoon: false }, 'error'],
    [{ overdue: true, dueSoon: true }, 'error'],
    [{ overdue: false, dueSoon: true }, 'warning'],
    [{ overdue: false, dueSoon: false }, null],
  ])('the due date %p is %p (BR3.2)', (deadline, variant) => {
    expect(deadlineVariant(deadline)).toBe(variant);
  });

  it.each([
    ['OK', 'success'],
    ['DEGRADED', 'warning'],
    ['PENDING', 'warning'],
    ['FAILED', 'error'],
  ])('data source %s is %s (BR3.6)', (status, variant) => {
    expect(sourceVariant(status)).toBe(variant);
  });

  it.each([
    ['MET', 'success'],
    ['NOT_MET', 'error'],
    ['NO_DATA', 'neutral'],
    ['NO_THRESHOLD', 'neutral'],
  ])('goal %s is %s (BR3.7)', (status, variant) => {
    expect(goalVariant(status)).toBe(variant);
  });

  it.each([
    ['ACTIVE', 'success'],
    ['QUARANTINE', 'warning'],
    ['NONE', 'neutral'],
    ['BLOCKED', 'error'],
    ['REVOKED', 'error'],
  ])('REAL release %s is %s (BR3.4)', (state, variant) => {
    expect(releaseVariant(state)).toBe(variant);
  });

  it.each([
    ['OPEN', 'error'],
    ['COMPENSATED', 'neutral'],
    ['RESOLVED', 'success'],
  ])('REAL divergence %s is %s (BR3.5)', (state, variant) => {
    expect(divergenceVariant(state)).toBe(variant);
  });

  it('the kill switch is error when on and success when off, always in the highlight size (BR3.3)', () => {
    expect(killSwitchVariant(true)).toBe('error');
    expect(killSwitchVariant(false)).toBe('success');
    expect(KILL_SWITCH_BADGE_SIZE).toBe('highlight');
  });

  it.each([
    inviteVariant,
    dataRequestVariant,
    sourceVariant,
    goalVariant,
    releaseVariant,
    divergenceVariant,
  ])('a value outside the map is neutral, never success (%#)', (variantOf) => {
    expect(FALLBACK_VARIANT).toBe('neutral');
    for (const value of [
      'NEW_STATE_OF_THE_API',
      '',
      'ok',
      'toString',
      '__proto__',
      'constructor',
    ]) {
      expect(variantOf(value)).toBe('neutral');
    }
  });

  it('the release keys are the keys of the catalog release of the REAL', () => {
    expect([...RELEASE_STATES].sort()).toEqual(Object.keys(adminRealMessages.release).sort());
  });

  it('the divergence keys are the keys of the catalog divergences.states of the REAL', () => {
    expect([...DIVERGENCE_STATES].sort()).toEqual(
      Object.keys(adminRealMessages.divergences.states).sort(),
    );
  });

  it('the invite, request, source and goal keys are those the catalogs of the screens print', () => {
    expect(Object.keys(INVITE_VARIANTS).sort()).toEqual(
      Object.keys(messages.status.inviteStatus).sort(),
    );
    expect(Object.keys(DATA_REQUEST_VARIANTS).sort()).toEqual(
      Object.keys(messages.dataRequests.status).sort(),
    );
    expect(Object.keys(SOURCE_VARIANTS).sort()).toEqual(
      Object.keys(messages.status.sourceStatus).sort(),
    );
    expect(Object.keys(GOAL_VARIANTS).sort()).toEqual(
      Object.keys(messages.betaGoals.status).sort(),
    );
  });
});
