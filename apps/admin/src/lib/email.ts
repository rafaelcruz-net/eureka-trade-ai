/**
 * 261229-cadastro-usuario U2 (BR5.1): the e-mail of an invitation, normalized and checked in the browser. The api has
 * the same function (shared/email/EmailAddress.java) and trusts nothing from here; both read the same table of cases
 * in their tests (waitlist/email-cases.json), as the form of apps/site does.
 */
export const MAX_EMAIL_LENGTH = 254;

/** Spaces of any kind and control, format, surrogate, private and unassigned characters. */
const FORBIDDEN = /[\p{Cc}\p{Cf}\p{Zs}\p{Zl}\p{Zp}\p{Cs}\p{Co}\p{Cn}]/u;

/** The e-mail without the common spaces of the ends and in lower case, or null when the text is not an e-mail. */
export function parseEmail(raw: string): string | null {
  const email = raw.replace(/^ +| +$/g, '').toLowerCase();
  if (email.length > MAX_EMAIL_LENGTH || FORBIDDEN.test(email)) {
    return null;
  }
  const [user, domain, ...rest] = email.split('@');
  if (!user || !domain || rest.length > 0) {
    return null;
  }
  const parts = domain.split('.');
  return parts.length >= 2 && parts.every((part) => part !== '') ? email : null;
}
