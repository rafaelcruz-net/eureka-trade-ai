import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { messages } from '@/lib/i18n/messages';
import { tokenStore } from '@/lib/auth/token-store';
import { AdminShell } from '@/features/layout/AdminShell';
import { SystemStatusPage } from '@/features/status/SystemStatusPage';
import { Providers, STATUS, fakeAdminApi } from '@/test-support';

const text = messages.status;

function renderStatus(api = fakeAdminApi(), timeZone = 'America/Sao_Paulo') {
  render(
    <Providers api={api}>
      <AdminShell title={messages.status.title} titleId="status-title">
        <SystemStatusPage timeZone={timeZone} />
      </AdminShell>
    </Providers>,
  );
  return api;
}

describe('A1 system status (BR3.1 to BR3.3, AC7.4.1)', () => {
  beforeEach(() => tokenStore.clear());

  it('shows the loading state and then every count', async () => {
    const api = fakeAdminApi();
    let release: (value: typeof STATUS) => void = () => undefined;
    api.getSystemStatus.mockImplementation(() => new Promise((resolve) => (release = resolve)));
    renderStatus(api);

    expect(await screen.findByTestId('system-status-loading')).toHaveTextContent(text.loading);
    release(STATUS);

    expect(await screen.findByTestId('status-guests')).toHaveTextContent('42');
    expect(screen.getByTestId('status-invites')).toHaveTextContent('Pendentes: 3');
    expect(screen.getByTestId('status-bots')).toHaveTextContent('Ativo: 12');
    expect(screen.getByTestId('status-bots')).toHaveTextContent('Encerramento pendente: 0');
    expect(screen.getByTestId('status-kill-switch')).toHaveTextContent(text.switchOff);
    expect(screen.getByTestId('status-rejected')).toHaveTextContent('7');
    expect(screen.getByTestId('status-audit-outbox')).toHaveTextContent('0');
  });

  it('shows each source with its state in text and the time of its last collection', async () => {
    renderStatus();

    expect(await screen.findByTestId('status-source-sim-a')).toHaveTextContent(
      'Simulada A (simulada): OK',
    );
    expect(screen.getByTestId('status-source-sim-a')).toHaveTextContent(
      text.sourceUpdated('12:29'),
    );
    expect(screen.getByTestId('status-source-sim-b')).toHaveTextContent(text.sourceNever);
  });

  // 261210-restyle-v2 U4 (BR3.3, BR3.6; Q1; AC4.2.1): the states of A1 in the six-variant badge, text of today.
  it('shows the kill switch off in the highlight badge, success', async () => {
    renderStatus();

    const off = await screen.findByTestId('status-kill-switch-badge');
    expect(off).toHaveTextContent(text.switchOff);
    expect(off).toHaveClass('bg-badge-success-bg', 'text-base');
    expect(off).toHaveAttribute('data-slot', 'badge');
    expect(screen.getByTestId('status-kill-switch')).toHaveAttribute('data-state', 'known');
  });

  it('shows the kill switch on in the highlight badge, error', async () => {
    const api = fakeAdminApi();
    api.getSystemStatus.mockResolvedValue({
      ...STATUS,
      killSwitch: { status: 'OK', value: { state: 'ON', pendingBots: 0, reconcileNeeded: false } },
    });
    renderStatus(api);

    const on = await screen.findByTestId('status-kill-switch-badge');
    expect(on).toHaveTextContent(text.switchOn);
    expect(on).toHaveClass('bg-badge-error-bg', 'text-base');
  });

  it('shows the state of each source in its badge: OK success, waiting for the first collection warning', async () => {
    const api = fakeAdminApi();
    api.getSystemStatus.mockResolvedValue({
      ...STATUS,
      sources: {
        status: 'OK',
        value: [
          ...(STATUS.sources.value ?? []),
          { sourceId: 'sim-c', name: 'Simulada C', simulated: false, status: 'DEGRADED' },
          { sourceId: 'sim-d', name: 'Simulada D', simulated: false, status: 'FAILED' },
        ],
      },
    });
    renderStatus(api);

    expect(await screen.findByTestId('status-source-sim-a-badge')).toHaveClass(
      'bg-badge-success-bg',
    );
    expect(screen.getByTestId('status-source-sim-b-badge')).toHaveTextContent(
      text.sourceStatus.PENDING as string,
    );
    expect(screen.getByTestId('status-source-sim-b-badge')).toHaveClass('bg-badge-warning-bg');
    expect(screen.getByTestId('status-source-sim-c-badge')).toHaveClass('bg-badge-warning-bg');
    expect(screen.getByTestId('status-source-sim-d-badge')).toHaveClass('bg-badge-error-bg');
    expect(screen.getByTestId('status-source-sim-d')).toHaveTextContent('Simulada D: Falhou');
  });

  it('shows the counts in JetBrains Mono and keeps an unknown value as text, never in a badge (BR3.8)', async () => {
    const api = fakeAdminApi();
    api.getSystemStatus.mockResolvedValue({
      ...STATUS,
      auditOutboxPending: { status: 'UNKNOWN', reason: 'TIMEOUT' },
    });
    renderStatus(api);

    const guests = await screen.findByTestId('status-guests');
    expect(guests.querySelector('dd > span')).toHaveClass('font-mono');
    const unknown = screen.getByTestId('status-audit-outbox');
    expect(unknown.querySelector('[data-slot="badge"]')).toBeNull();
    expect(unknown.querySelector('.text-unknown')).toHaveTextContent(
      `${text.unknown} (${text.unknownReason.TIMEOUT})`,
    );
  });

  it('shows the time of the reading in the time zone of the browser', async () => {
    renderStatus(fakeAdminApi(), 'UTC');

    expect(await screen.findByTestId('system-status-updated')).toHaveTextContent(
      text.updated('15:30'),
    );
  });

  it('shows an UNKNOWN part as "desconhecido" with its reason, never zero, and the others normally', async () => {
    renderStatus(
      fakeAdminApi({
        getSystemStatus: jest.fn(async () => ({
          ...STATUS,
          rejectedOrdersToday: { status: 'UNKNOWN' as const, reason: 'TIMEOUT' as const },
          guestCount: { status: 'UNKNOWN' as const, reason: 'UNAVAILABLE' as const },
        })),
      }),
    );

    const rejected = await screen.findByTestId('status-rejected');
    expect(rejected).toHaveTextContent(`${text.unknown} (${text.unknownReason.TIMEOUT})`);
    // The value itself (the label mentions "00:00 UTC") never shows a number in place of the unknown count.
    expect(rejected.querySelector('dd')?.textContent).not.toMatch(/\d/);
    expect(rejected).toHaveAttribute('data-state', 'unknown');
    expect(screen.getByTestId('status-guests')).toHaveTextContent(
      text.unknownReason.UNAVAILABLE as string,
    );
    expect(screen.getByTestId('status-bots')).toHaveAttribute('data-state', 'known');
  });

  // 261206-frontend-redesign U4 (BR4.13; AC4.3.2): the state cards are plain elements, never Radix components, so the
  // data-state the u8 smoke reads is always the known/unknown of the screen.
  it('keeps data-state="known|unknown" on a plain <div> card, never a Radix component', async () => {
    renderStatus(
      fakeAdminApi({
        getSystemStatus: jest.fn(async () => ({
          ...STATUS,
          guestCount: { status: 'UNKNOWN' as const, reason: 'TIMEOUT' as const },
        })),
      }),
    );

    const guests = await screen.findByTestId('status-guests');
    const bots = screen.getByTestId('status-bots');
    for (const [card, state] of [
      [guests, 'unknown'],
      [bots, 'known'],
    ] as const) {
      expect(card.tagName).toBe('DIV');
      expect(card).toHaveAttribute('data-state', state);
      expect(card).not.toHaveAttribute('data-slot');
      expect(card).not.toHaveAttribute('role');
      expect(card).toHaveClass('bg-card', 'rounded-lg');
    }
  });

  it('shows an error state different from loading and from unknown, and reloads', async () => {
    const api = fakeAdminApi({
      getSystemStatus: jest
        .fn()
        .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
        .mockResolvedValueOnce(STATUS),
    });
    renderStatus(api);

    expect(await screen.findByTestId('system-status-error')).toHaveTextContent(text.error);
    await userEvent.click(screen.getByTestId('system-status-refresh'));

    expect(await screen.findByTestId('status-guests')).toHaveTextContent('42');
    expect(screen.queryByTestId('system-status-error')).toBeNull();
  });

  it('shows "Acesso restrito" on a 403 and the entry on a 401', async () => {
    renderStatus(
      fakeAdminApi({
        getSystemStatus: jest.fn(async () => {
          throw new ApiError(403, 'FORBIDDEN_ROLE');
        }),
      }),
    );
    expect(await screen.findByTestId('admin-restricted')).toBeInTheDocument();
  });

  it('goes back to the entry when the session ended', async () => {
    renderStatus(
      fakeAdminApi({
        getSystemStatus: jest.fn(async () => {
          throw new ApiError(401, 'UNAUTHENTICATED');
        }),
      }),
    );

    await waitFor(() => expect(screen.getByTestId('admin-sign-in')).toBeInTheDocument());
    expect(tokenStore.get()).toBeNull();
  });
});
