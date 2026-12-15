/**
 * 261213-canvas-fidelity U5 (step 2; NFR15.7, NFR15.11): characterization of the LGPD controls of the detail of a
 * request. Written and run green on the code of the starting commit (2eb035a), before any change of markup; from
 * then on no expectation of this table changes. Each row says, written by hand as a literal (never computed by the
 * functions of the screen), which controls are mounted and which of them are disabled, each list in alphabetical
 * order of the short names (the screen moves the controls the artboard does not draw after its own; the
 * characterization is about which controls exist in each combination, not about where they sit).
 */
import { render, screen } from '@testing-library/react';
import type { AccessSummary, AdminDataRequest } from '@/lib/api/admin-api';
import { tokenStore } from '@/lib/auth/token-store';
import { Providers, fakeAdminApi } from '@/test-support';
import { AdminDataRequestDetail } from '@/features/data-requests/AdminDataRequestDetail';
import { AdminSessionGate } from '@/features/layout/AdminShell';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ push: jest.fn(), replace: jest.fn() }),
  useParams: () => ({ id: 'req-1' }),
  useSearchParams: () => new URLSearchParams(),
}));

const NOW = Date.parse('2026-11-10T12:00:00Z');

/** The controls the characterization watches, by a short name of the table. */
const CONTROLS: Readonly<Record<string, string>> = {
  vpanel: 'verification-panel',
  vstart: 'verification-start',
  preview: 'data-request-preview',
  released: 'data-request-released',
  corr: 'data-request-template-correction',
  ident: 'data-request-template-identity',
  wallet: 'data-request-template-wallet',
  resp: 'data-request-response',
  reason: 'data-request-reason',
  release: 'data-request-release',
  anon: 'anonymize-open',
  start: 'data-request-start',
  done: 'data-request-done',
  refuse: 'data-request-refuse',
  reply: 'reply-to-contact',
  mark: 'reply-mark-sent',
};

const SUMMARY: AccessSummary = {
  walletMasked: 'TestW…1111',
  provider: 'PHANTOM',
  accountCreatedAt: '2026-01-01T00:00:00Z',
  lastLoginAt: null,
  acceptedVersions: [],
  botCount: 2,
  paperOrderCount: 5,
  feedbackCount: 1,
  requests: [],
};

type Extra = {
  userId?: null;
  anonymized?: boolean;
  verified?: boolean;
  preview?: boolean;
  released?: boolean;
};

type Row = [
  AdminDataRequest['type'],
  AdminDataRequest['status'],
  AdminDataRequest['origin'],
  Extra,
  string, // mounted controls, in alphabetical order
  string, // disabled controls among them, in alphabetical order
];

// prettier-ignore
const ROWS: Row[] = [
  // The 40 combinations of type, situation and origin, with a linked account.
  ['ACCESS', 'RECEIVED', 'ACCOUNT', {}, 'corr ident reason resp start wallet', ''],
  ['ACCESS', 'AWAITING_VERIFICATION', 'ACCOUNT', {}, 'corr ident reason refuse resp wallet', ''],
  ['ACCESS', 'IN_PROGRESS', 'ACCOUNT', {}, 'corr done ident reason refuse release resp wallet', ''],
  ['ACCESS', 'DONE', 'ACCOUNT', {}, '', ''],
  ['ACCESS', 'REFUSED', 'ACCOUNT', {}, '', ''],
  ['CORRECTION', 'RECEIVED', 'ACCOUNT', {}, 'corr ident reason resp start wallet', ''],
  ['CORRECTION', 'AWAITING_VERIFICATION', 'ACCOUNT', {}, 'corr ident reason refuse resp wallet', ''],
  ['CORRECTION', 'IN_PROGRESS', 'ACCOUNT', {}, 'corr done ident reason refuse resp wallet', ''],
  ['CORRECTION', 'DONE', 'ACCOUNT', {}, '', ''],
  ['CORRECTION', 'REFUSED', 'ACCOUNT', {}, '', ''],
  ['DELETION', 'RECEIVED', 'ACCOUNT', {}, 'corr ident reason resp start wallet', ''],
  ['DELETION', 'AWAITING_VERIFICATION', 'ACCOUNT', {}, 'corr ident reason refuse resp wallet', ''],
  ['DELETION', 'IN_PROGRESS', 'ACCOUNT', {}, 'anon corr done ident reason refuse resp wallet', ''],
  ['DELETION', 'DONE', 'ACCOUNT', {}, '', ''],
  ['DELETION', 'REFUSED', 'ACCOUNT', {}, '', ''],
  ['OTHER', 'RECEIVED', 'ACCOUNT', {}, 'corr ident reason resp start wallet', ''],
  ['OTHER', 'AWAITING_VERIFICATION', 'ACCOUNT', {}, 'corr ident reason refuse resp wallet', ''],
  ['OTHER', 'IN_PROGRESS', 'ACCOUNT', {}, 'corr done ident reason refuse resp wallet', ''],
  ['OTHER', 'DONE', 'ACCOUNT', {}, '', ''],
  ['OTHER', 'REFUSED', 'ACCOUNT', {}, '', ''],
  ['ACCESS', 'RECEIVED', 'EMAIL', {}, 'corr ident reason resp vpanel vstart wallet', ''],
  ['ACCESS', 'AWAITING_VERIFICATION', 'EMAIL', {}, 'corr ident reason refuse resp vpanel wallet', ''],
  ['ACCESS', 'IN_PROGRESS', 'EMAIL', {}, 'corr done ident reason refuse release resp vpanel wallet', ''],
  ['ACCESS', 'DONE', 'EMAIL', {}, 'mark reply vpanel', ''],
  ['ACCESS', 'REFUSED', 'EMAIL', {}, 'mark reply vpanel', ''],
  ['CORRECTION', 'RECEIVED', 'EMAIL', {}, 'corr ident reason resp start wallet', ''],
  ['CORRECTION', 'AWAITING_VERIFICATION', 'EMAIL', {}, 'corr ident reason refuse resp wallet', ''],
  ['CORRECTION', 'IN_PROGRESS', 'EMAIL', {}, 'corr done ident reason refuse resp wallet', ''],
  ['CORRECTION', 'DONE', 'EMAIL', {}, 'mark reply', ''],
  ['CORRECTION', 'REFUSED', 'EMAIL', {}, 'mark reply', ''],
  ['DELETION', 'RECEIVED', 'EMAIL', {}, 'corr ident reason resp vpanel vstart wallet', ''],
  ['DELETION', 'AWAITING_VERIFICATION', 'EMAIL', {}, 'corr ident reason refuse resp vpanel wallet', ''],
  ['DELETION', 'IN_PROGRESS', 'EMAIL', {}, 'anon corr done ident reason refuse resp vpanel wallet', ''],
  ['DELETION', 'DONE', 'EMAIL', {}, 'mark reply vpanel', ''],
  ['DELETION', 'REFUSED', 'EMAIL', {}, 'mark reply vpanel', ''],
  ['OTHER', 'RECEIVED', 'EMAIL', {}, 'corr ident reason resp start wallet', ''],
  ['OTHER', 'AWAITING_VERIFICATION', 'EMAIL', {}, 'corr ident reason refuse resp wallet', ''],
  ['OTHER', 'IN_PROGRESS', 'EMAIL', {}, 'corr done ident reason refuse resp wallet', ''],
  ['OTHER', 'DONE', 'EMAIL', {}, 'mark reply', ''],
  ['OTHER', 'REFUSED', 'EMAIL', {}, 'mark reply', ''],
  // Variations of the fields the conditions read: no account, anonymized account, verified identity, preview, released.
  ['ACCESS', 'RECEIVED', 'EMAIL', { userId: null }, 'corr ident reason resp start wallet', ''],
  ['DELETION', 'RECEIVED', 'EMAIL', { userId: null }, 'corr ident reason resp start wallet', ''],
  ['DELETION', 'IN_PROGRESS', 'EMAIL', { userId: null }, 'corr done ident reason refuse resp wallet', ''],
  ['DELETION', 'IN_PROGRESS', 'ACCOUNT', { userId: null }, 'corr done ident reason refuse resp wallet', ''],
  ['DELETION', 'IN_PROGRESS', 'ACCOUNT', { anonymized: true }, 'corr done ident reason refuse resp wallet', ''],
  ['DELETION', 'IN_PROGRESS', 'EMAIL', { anonymized: true }, 'corr done ident reason refuse resp vpanel wallet', ''],
  ['ACCESS', 'IN_PROGRESS', 'EMAIL', { verified: true }, 'corr done ident reason refuse release resp vpanel wallet', ''],
  ['DELETION', 'AWAITING_VERIFICATION', 'EMAIL', { verified: true }, 'corr ident reason refuse resp vpanel wallet', ''],
  ['ACCESS', 'IN_PROGRESS', 'ACCOUNT', { preview: true }, 'corr done ident preview reason refuse release resp wallet', ''],
  ['ACCESS', 'IN_PROGRESS', 'EMAIL', { preview: true, verified: true }, 'corr done ident preview reason refuse release resp vpanel wallet', ''],
  ['ACCESS', 'DONE', 'ACCOUNT', { released: true }, 'released', ''],
  ['ACCESS', 'DONE', 'EMAIL', { released: true }, 'mark released reply vpanel', ''],
];

function request(
  type: AdminDataRequest['type'],
  status: AdminDataRequest['status'],
  origin: AdminDataRequest['origin'],
  extra: Extra,
): AdminDataRequest {
  return {
    requestId: 'req-1',
    type,
    status,
    origin,
    receivedAt: '2026-11-01T12:00:00Z',
    dueAt: '2026-11-16T12:00:00Z',
    details: 'Texto do pedido',
    userId: extra.userId === null ? null : 'user-1',
    contact: origin === 'EMAIL' ? 'titular@example.test' : null,
    response: null,
    refusalReason: null,
    identityVerified: extra.verified ?? false,
    verification: null,
    accessSummary: extra.released ? SUMMARY : null,
    accessSummaryPreview: extra.preview ? SUMMARY : null,
    replySentAt: null,
    overdue: false,
    dueSoon: false,
    accountAnonymized: extra.anonymized ?? false,
  };
}

/** The short names of the mounted controls, in alphabetical order. */
function mounted(): string[] {
  return Object.entries(CONTROLS)
    .map(([name, testId]) => [name, screen.queryByTestId(testId)] as const)
    .filter((entry): entry is readonly [string, HTMLElement] => entry[1] !== null)
    .map(([name]) => name)
    .sort();
}

describe('LGPD controls of the detail of a request (characterization, NFR15.7)', () => {
  beforeEach(() => tokenStore.clear());

  it.each(ROWS)(
    '%s · %s · %s · %o mounts exactly the controls of the table',
    async (type, status, origin, extra, expected, disabled) => {
      const api = fakeAdminApi({
        getDataRequest: jest.fn(async () => request(type, status, origin, extra)),
      });
      render(
        <Providers api={api}>
          <AdminSessionGate>
            <AdminDataRequestDetail
              requestId="req-1"
              timeZone="UTC"
              now={() => NOW}
              newKey={() => 'key-1'}
            />
          </AdminSessionGate>
        </Providers>,
      );
      await screen.findByTestId('data-request-detail');

      const names = mounted();
      expect(names.join(' ')).toBe(expected);
      const off = names.filter((name) =>
        screen.getByTestId(CONTROLS[name] as string).matches(':disabled'),
      );
      expect(off.join(' ')).toBe(disabled);
    },
  );
});
