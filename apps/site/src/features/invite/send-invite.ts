/**
 * 261221-site-comercial U1 (F2, BR4.4 to BR4.6; contract C1): one send of a request for an invite. It has two results:
 * the api accepted the request (202, new or repeated alike) or it did not, whatever the reason (limit, refusal, any
 * other answer, no network, 10 seconds without an answer). The reason never matters to the person and is not logged,
 * because the page must keep the e-mail out of every record. It never sends again by itself.
 */
export type InviteResult = 'accepted' | 'failed';

export const INVITE_PATH = '/api/v1/waitlist/requests';
export const SEND_TIMEOUT_MS = 10_000;

export async function sendInvite(apiOrigin: string, email: string): Promise<InviteResult> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), SEND_TIMEOUT_MS);
  try {
    const response = await fetch(`${apiOrigin}${INVITE_PATH}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        // A new key for each send: a new try after a failure is a new request for the api (BR4.4).
        'Idempotency-Key': crypto.randomUUID(),
      },
      body: JSON.stringify({ email }),
      cache: 'no-store',
      credentials: 'omit',
      redirect: 'error',
      referrerPolicy: 'no-referrer',
      signal: controller.signal,
    });
    return response.status === 202 ? 'accepted' : 'failed';
  } catch {
    // No network, a blocked answer or the timeout: the form shows the failure (BR4.6).
    return 'failed';
  } finally {
    clearTimeout(timer);
  }
}
