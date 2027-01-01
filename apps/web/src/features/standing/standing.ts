import type { AccountStanding, RefusalReason } from '@/lib/api/guest-api';

/**
 * 261229-cadastro-usuario U5 (R1, R6; SD-1): the standing of the account as the app keeps it. It comes only from the API
 * (`GET /account-standing` or the answer of the registration itself); the app never works it out.
 *
 * - `acceptance`: the API answered that the new acceptance is missing; each screen goes on as today;
 * - `unread`: nothing was ever known (failure or 3 s); the app stays complete, with a notice.
 *
 * This folder knows no bot, no order and no withdrawal: the screens ask it.
 */
export type Standing =
  | { kind: 'active' }
  | { kind: 'acceptance' }
  | { kind: 'unread' }
  | { kind: 'pending' }
  | { kind: 'refused'; reason: RefusalReason }
  | { kind: 'blocked' };

/** The page where a person without a registration finishes it, or reads why it was refused. */
export const REGISTRATION_PATH = '/cadastro';

/** 261229-cadastro-usuario U7 (BR7.1): the page where the person of a blocked account sees what is still available. */
export const BLOCKED_PATH = '/conta-bloqueada';

export const ACTIVE: Standing = { kind: 'active' };

/** The answer of the API as a standing; a reason the app does not know is the neutral one (SD-4). */
export function toStanding(answer: AccountStanding): Standing {
  switch (answer.state) {
    case 'ACTIVE':
      return ACTIVE;
    case 'REGISTRATION_PENDING':
      return { kind: 'pending' };
    case 'REGISTRATION_REFUSED':
      return {
        kind: 'refused',
        reason: answer.refusalReason === 'UNDERAGE' ? 'UNDERAGE' : 'NOT_ACCEPTED',
      };
    case 'BLOCKED':
      return { kind: 'blocked' };
    default:
      return { kind: 'unread' };
  }
}

/** Of who can only leave: the page that says why and lists everything available. */
export function exitHome(standing: Standing | null): string {
  return standing?.kind === 'blocked' ? BLOCKED_PATH : REGISTRATION_PATH;
}

/** The three standings where the person can only leave: stop, sell, withdraw and ask about the data. */
export function isExitsOnly(standing: Standing | null): boolean {
  return (
    standing !== null &&
    (standing.kind === 'pending' || standing.kind === 'refused' || standing.kind === 'blocked')
  );
}
