import { ApiError } from '@/lib/api/client';
import {
  isTermsReacceptance,
  STANDING_TIMEOUT_MS,
  type AccountStanding,
} from '@/lib/api/guest-api';
import { toStanding, type Standing } from '@/features/standing/standing';

/** The standing right after a failure when nothing was ever known. */
const UNREAD: Standing = { kind: 'unread' };

/** SD-2: how long another refusal is ignored after the API itself said that the account is active. */
const REFUSAL_PAUSE_MS = 5_000;

export interface StandingTrackerOptions {
  /** One attempt of `GET /account-standing`, through the API that sends nobody anywhere. */
  read: () => Promise<AccountStanding>;
  onChange: (standing: Standing | null) => void;
  /** The API answered 401: the path of the expired session of today. */
  onUnauthenticated: () => void;
}

/**
 * 261229-cadastro-usuario U5 (SD-1, PD-1): the readings of the standing of one session, in plain TypeScript.
 *
 * - Every reading has a number and only the newest one counts; none counts after `close` (sign-out, another account).
 * - Readings asked while one is in progress become that one, except a `fresh` one (after a sending or an acceptance),
 *   which abandons it: an old answer must not send the person back to the form.
 * - A reading waits 3 s at most, a renewal of the token included, and never repeats by itself.
 * - A failure keeps the last standing known; `unread` only exists when there was none, or only the missing acceptance.
 */
export function createStandingTracker(options: StandingTrackerOptions) {
  let opened = false;
  let known: Standing | null = null;
  let generation = 0;
  let inProgress: Promise<Standing | null> | null = null;
  let confirmedActiveAt: number | null = null;

  function set(next: Standing | null) {
    known = next;
    options.onChange(next);
  }

  /** "The new acceptance is missing" says nothing about the registration: after it, a failure is "not known" (F2 item 3). */
  function afterFailure(): Standing {
    return known === null || known.kind === 'acceptance' ? UNREAD : known;
  }

  function start(): Promise<Standing | null> {
    const mine = ++generation;
    const reading = new Promise<Standing | null>((resolve) => {
      let timer: ReturnType<typeof setTimeout> | null = null;
      const finish = (next: Standing | null) => {
        if (timer !== null) {
          clearTimeout(timer);
          timer = null;
        }
        if (mine === generation) {
          generation += 1;
          inProgress = null;
          if (next !== null) {
            set(next);
          }
        }
        resolve(known);
      };
      timer = setTimeout(() => finish(afterFailure()), STANDING_TIMEOUT_MS);
      options.read().then(
        (answer) => finish(toStanding(answer)),
        (failure: unknown) => {
          if (isTermsReacceptance(failure)) {
            finish({ kind: 'acceptance' });
            return;
          }
          if (failure instanceof ApiError && failure.status === 401) {
            const current = mine === generation;
            finish(null);
            if (current) {
              options.onUnauthenticated();
            }
            return;
          }
          finish(afterFailure());
        },
      );
    });
    inProgress = reading;
    return reading;
  }

  return {
    /** A session starts: nothing is known and the first reading begins. */
    open(): void {
      opened = true;
      set(null);
      void start();
    },
    /** The session ended: everything is forgotten and no answer in progress counts. */
    close(): void {
      opened = false;
      generation += 1;
      inProgress = null;
      confirmedActiveAt = null;
      set(null);
    },
    /** Reads again; answers with the standing that holds afterwards. */
    refresh({ fresh = false }: { fresh?: boolean } = {}): Promise<Standing | null> {
      if (!opened) {
        return Promise.resolve(known);
      }
      return inProgress !== null && !fresh ? inProgress : start();
    },
    /**
     * F9, SD-2: a call was refused because of the standing. One new reading for several refusals together. While the API
     * refuses and says "active" at the same time, only one reading every 5 s: nobody is sent back and forth.
     */
    refused(): void {
      const paused =
        confirmedActiveAt !== null && performance.now() - confirmedActiveAt < REFUSAL_PAUSE_MS;
      if (!opened || inProgress !== null || paused) {
        return;
      }
      const reading = start();
      const mine = generation;
      void reading.then((standing) => {
        // `finish` moved the number once; any other movement means this answer no longer counts.
        if (opened && generation === mine + 1 && standing?.kind === 'active') {
          confirmedActiveAt = performance.now();
        }
      });
    },
    /** The answer of the sending of the registration (R1): it counts at once and a new reading confirms it. */
    report(standing: Standing): void {
      if (!opened) {
        return;
      }
      set(standing);
      void start();
    },
  };
}

export type StandingTracker = ReturnType<typeof createStandingTracker>;
