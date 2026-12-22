/**
 * 261221-site-comercial U1 (BR1.1, BR1.2, SD-4): the e-mail of a request for an invite, normalized and checked in the
 * browser. The api has the same function (waitlist/domain/EmailAddress.java) and trusts nothing from here; both read
 * the same table of cases in their tests (waitlist/email-cases.json).
 */
export const MAX_EMAIL_LENGTH = 254;

/** Spaces of any kind and control, format, surrogate, private and unassigned characters. */
const FORBIDDEN = /[\p{Cc}\p{Cf}\p{Zs}\p{Zl}\p{Zp}\p{Cs}\p{Co}\p{Cn}]/u;

function isValid(email: string): boolean {
  if (email.length === 0 || email.length > MAX_EMAIL_LENGTH) {
    return false;
  }
  const at = email.indexOf('@');
  if (at < 1 || at !== email.lastIndexOf('@')) {
    return false;
  }
  const domain = email.slice(at + 1);
  if (
    !domain.includes('.') ||
    domain.startsWith('.') ||
    domain.endsWith('.') ||
    domain.includes('..')
  ) {
    return false;
  }
  return !FORBIDDEN.test(email);
}

/** The e-mail without the common spaces of the ends and in lower case, or null when the text is not an e-mail. */
export function parseEmail(raw: string): string | null {
  const normalized = raw.replace(/^ +| +$/g, '').toLowerCase();
  return isValid(normalized) ? normalized : null;
}
