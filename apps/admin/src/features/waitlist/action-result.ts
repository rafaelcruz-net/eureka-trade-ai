import { ApiError } from '@/lib/api/client';

/** What the failure of an action on a request means (BR4.2, BR4.3; decision R-02 of the code plan). */
export type ActionFailure =
  /** The request already left the list. */
  | 'gone'
  /** Nobody knows whether the action happened: no answer, or an answer of a server that failed on the way. */
  | 'uncertain'
  /** The previous attempt with the same key is still running; also uncertain. */
  | 'in-progress'
  /** The key was already used with other content: the action happened if a previous attempt had no answer. */
  | 'different-content'
  /** Refused, and nothing changed. */
  | 'refused';

const UNCERTAIN_STATUS = new Set([0, 500, 502, 503, 504]);

export function actionFailure(failure: unknown): ActionFailure {
  // Anything that is not an answer of the API (a body cut halfway, for example) leaves the result unknown.
  if (!(failure instanceof ApiError) || UNCERTAIN_STATUS.has(failure.status)) {
    return 'uncertain';
  }
  if (failure.code === 'WAITLIST_REQUEST_NOT_FOUND') {
    return 'gone';
  }
  if (failure.code === 'IDEMPOTENCY_CONFLICT') {
    return failure.reason === 'IN_PROGRESS' ? 'in-progress' : 'different-content';
  }
  return 'refused';
}
