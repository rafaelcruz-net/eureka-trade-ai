import type { BadgeVariant } from '@/components/ui/badge';
import type {
  DataRequestStatus,
  GoalIndicator,
  Invite,
  SourceState,
  UserState,
} from '@/lib/api/admin-api';

/**
 * 261210-restyle-v2 U4 (BR3.1 to BR3.7; Q1 of functional-design-questions.md; US4.2, US4.3; security-design.md "Selo e
 * estados"): the variant of the six-variant Badge that each state of the admin takes. Pure functions, one per family,
 * of the value the screen already receives; no side effect, no text of their own (the text stays the one of the
 * catalog of today). Each color keeps its single meaning of the whole site: `success` working or done, `warning` asks
 * for a look, `error` went wrong or is on, `neutral` without urgency.
 *
 * A value outside a map, a state the API adds before the catalog and the map know it, is ALWAYS `neutral`, never
 * `success`: an unknown state never looks fine.
 *
 * - Invite, LGPD request, data source and goal have a generated union in lib/api/schema.d.ts: their maps are a
 *   `Record<union, BadgeVariant>`, so `tsc` refuses a missing or a stray key.
 * - The REAL release and the REAL divergence have `state: string` in the schema: the keys are declared here and
 *   status-variants.test.ts checks them against the catalogs `release` and `divergences.states` of
 *   features/real/messages.ts.
 */

export type InviteStatus = Invite['status'];
export type SourceStatus = SourceState['status'];
export type GoalStatus = GoalIndicator['status'];

/** A value outside the map of its family. */
export const FALLBACK_VARIANT: BadgeVariant = 'neutral';

function pick<K extends string>(map: Record<K, BadgeVariant>, value: string): BadgeVariant {
  return Object.prototype.hasOwnProperty.call(map, value) ? map[value as K] : FALLBACK_VARIANT;
}

/** BR3.1: the invites (A2). */
export const INVITE_VARIANTS: Record<InviteStatus, BadgeVariant> = {
  PENDING: 'warning',
  USED: 'success',
  EXPIRED: 'neutral',
  REVOKED: 'neutral',
};

export function inviteVariant(status: string): BadgeVariant {
  return pick(INVITE_VARIANTS, status);
}

/** BR3.2: the LGPD requests (A7, A9). */
export const DATA_REQUEST_VARIANTS: Record<DataRequestStatus, BadgeVariant> = {
  RECEIVED: 'neutral',
  AWAITING_VERIFICATION: 'warning',
  IN_PROGRESS: 'warning',
  DONE: 'success',
  REFUSED: 'error',
};

export function dataRequestVariant(status: string): BadgeVariant {
  return pick(DATA_REQUEST_VARIANTS, status);
}

/**
 * BR3.2: the due date of an open LGPD request, decided by the server. Overdue is `error`, due soon is `warning`; a
 * request with neither shows no due-date badge (null).
 */
export function deadlineVariant(deadline: {
  overdue: boolean;
  dueSoon: boolean;
}): Extract<BadgeVariant, 'error' | 'warning'> | null {
  if (deadline.overdue) return 'error';
  if (deadline.dueSoon) return 'warning';
  return null;
}

/** 261229-cadastro-usuario U6 (board 14): the standing of an account. */
export const USER_VARIANTS: Record<UserState, BadgeVariant> = {
  ACTIVE: 'success',
  REGISTRATION_PENDING: 'warning',
  REGISTRATION_REFUSED: 'error',
  BLOCKED: 'error',
};

export function userVariant(state: string): BadgeVariant {
  return pick(USER_VARIANTS, state);
}

/** BR3.6: the data sources of the system status (A1). */
export const SOURCE_VARIANTS: Record<SourceStatus, BadgeVariant> = {
  OK: 'success',
  DEGRADED: 'warning',
  PENDING: 'warning',
  FAILED: 'error',
};

export function sourceVariant(status: string): BadgeVariant {
  return pick(SOURCE_VARIANTS, status);
}

/** BR3.7: the result of a goal of the beta (A5). */
export const GOAL_VARIANTS: Record<GoalStatus, BadgeVariant> = {
  MET: 'success',
  NOT_MET: 'error',
  NO_DATA: 'neutral',
  NO_THRESHOLD: 'neutral',
};

export function goalVariant(status: string): BadgeVariant {
  return pick(GOAL_VARIANTS, status);
}

/** BR3.4: the keys of the REAL release of a person (A10, A11), the same as the catalog `release` of the REAL. */
export const RELEASE_STATES = ['NONE', 'QUARANTINE', 'ACTIVE', 'BLOCKED', 'REVOKED'] as const;
export type ReleaseState = (typeof RELEASE_STATES)[number];

export const RELEASE_VARIANTS: Record<ReleaseState, BadgeVariant> = {
  NONE: 'neutral',
  QUARANTINE: 'warning',
  ACTIVE: 'success',
  BLOCKED: 'error',
  REVOKED: 'error',
};

export function releaseVariant(state: string): BadgeVariant {
  return pick(RELEASE_VARIANTS, state);
}

/** BR3.5: the keys of a REAL divergence (A12), the same as the catalog `divergences.states` of the REAL. */
export const DIVERGENCE_STATES = ['OPEN', 'COMPENSATED', 'RESOLVED'] as const;
export type DivergenceState = (typeof DIVERGENCE_STATES)[number];

export const DIVERGENCE_VARIANTS: Record<DivergenceState, BadgeVariant> = {
  OPEN: 'error',
  COMPENSATED: 'neutral',
  RESOLVED: 'success',
};

export function divergenceVariant(state: string): BadgeVariant {
  return pick(DIVERGENCE_VARIANTS, state);
}

/**
 * BR3.3: the kill switch, PAPER (A6), REAL (A13) and in the system status (A1), always in the highlight size. On
 * (triggered) is `error`; off is `success`.
 */
export const KILL_SWITCH_BADGE_SIZE = 'highlight' as const;

export function killSwitchVariant(active: boolean): Extract<BadgeVariant, 'error' | 'success'> {
  return active ? 'error' : 'success';
}
