import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { messages } from '@/lib/i18n/messages';
import { tokenStore } from '@/lib/auth/token-store';
import { AdminShell } from '@/features/layout/AdminShell';
import { SystemStatusPage } from '@/features/status/SystemStatusPage';
import { Providers, STATUS, fakeAdminApi, screenCalls } from '@/test-support';

const text = messages.status;

/** The seven parts, in the order of the artboard: four cards, then three groups. */
const PARTS = [
  'status-guests',
  'status-kill-switch',
  'status-rejected',
  'status-audit-outbox',
  'status-invites',
  'status-bots',
  'status-sources',
] as const;

/** The number of the line with this label inside a group. */
function countLine(group: string, label: string): string | null | undefined {
  const term = within(screen.getByTestId(group)).getByText(label);
  return term.nextElementSibling?.textContent;
}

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
    // 261213-canvas-fidelity U5 (BR3.2; BR12.1 table): one line per count, the label and the number in the same group.
    expect(countLine('status-invites', 'Pendentes')).toBe('3');
    expect(countLine('status-bots', 'Ativo')).toBe('12');
    expect(countLine('status-bots', 'Encerramento pendente')).toBe('0');
    expect(screen.getByTestId('status-kill-switch')).toHaveTextContent(text.switchOff);
    expect(screen.getByTestId('status-rejected')).toHaveTextContent('7');
    expect(screen.getByTestId('status-audit-outbox')).toHaveTextContent('0');
  });

  it('shows each source with its state in text and the time of its last collection', async () => {
    renderStatus();

    // 261213-canvas-fidelity U5 (BR3.4; BR12.1 table): the name, the line "simulada · última coleta às" and the badge.
    const simA = await screen.findByTestId('status-source-sim-a');
    expect(within(simA).getByText('Simulada A')).toBeInTheDocument();
    expect(within(simA).getByText(`simulada · ${text.sourceUpdated('12:29')}`)).toBeInTheDocument();
    expect(screen.getByTestId('status-source-sim-a-badge')).toHaveTextContent('OK');
    expect(screen.getByTestId('status-source-sim-b')).toHaveTextContent(
      `simulada · ${text.sourceNever}`,
    );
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
    // 261213-canvas-fidelity U5 (BR3.4; BR12.1 table): the name, the line of the collection and the badge "Falhou".
    const simD = screen.getByTestId('status-source-sim-d');
    expect(within(simD).getByText('Simulada D')).toBeInTheDocument();
    expect(within(simD).getByText(text.sourceNever)).toBeInTheDocument();
    expect(screen.getByTestId('status-source-sim-d-badge')).toHaveTextContent('Falhou');
  });

  it('shows the counts in JetBrains Mono and keeps an unknown value as text, never in a badge (BR3.8)', async () => {
    const api = fakeAdminApi();
    api.getSystemStatus.mockResolvedValue({
      ...STATUS,
      auditOutboxPending: { status: 'UNKNOWN', reason: 'TIMEOUT' },
    });
    renderStatus(api);

    const guests = await screen.findByTestId('status-guests');
    expect(within(guests).getByText('42')).toHaveClass('font-mono');
    const unknown = screen.getByTestId('status-audit-outbox');
    expect(unknown.querySelector('[data-slot="badge"]')).toBeNull();
    // 261213-canvas-fidelity U5 (BR3.3; BR12.1 table): "desconhecido" and the reason on two lines, no "?" nor brackets.
    expect(within(unknown).getByText(text.unknown)).toHaveClass('text-xl', 'text-muted-foreground');
    expect(within(unknown).getByText(text.unknownReason.TIMEOUT as string)).toBeInTheDocument();
    expect(unknown).not.toHaveTextContent('?');
    expect(unknown).not.toHaveTextContent('(');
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
    // 261213-canvas-fidelity U5 (BR3.3; BR12.1 table): "desconhecido" and its reason on two lines.
    expect(within(rejected).getByText(text.unknown)).toBeInTheDocument();
    expect(within(rejected).getByText(text.unknownReason.TIMEOUT as string)).toBeInTheDocument();
    // The value itself (the h2 mentions "00:00 UTC") never shows a number in place of the unknown count.
    const heading = within(rejected).getByRole('heading', { level: 2 });
    expect(rejected.textContent?.replace(heading.textContent ?? '', '')).not.toMatch(/\d/);
    expect(rejected).toHaveAttribute('data-state', 'unknown');
    expect(screen.getByTestId('status-guests')).toHaveTextContent(
      text.unknownReason.UNAVAILABLE as string,
    );
    expect(screen.getByTestId('status-bots')).toHaveAttribute('data-state', 'known');
  });

  // 261206-frontend-redesign U4 (BR4.13; AC4.3.2): the state cards are plain elements, never Radix components, so the
  // data-state the u8 smoke reads is always the known/unknown of the screen.
  // 261213-canvas-fidelity U5 (BR3.5, BR12.9; NFR1.5; BR12.1 table): the seven parts are plain HTML sections now,
  // known and unknown, with no attribute of Radix.
  it.each(['known', 'unknown'] as const)(
    'keeps data-state="known|unknown" on a plain <section> in the seven parts, never a Radix component (%s)',
    async (state) => {
      const unknown = { status: 'UNKNOWN' as const, reason: 'TIMEOUT' as const };
      renderStatus(
        fakeAdminApi({
          getSystemStatus: jest.fn(async () =>
            state === 'known'
              ? STATUS
              : {
                  ...STATUS,
                  guestCount: unknown,
                  inviteCounts: unknown,
                  botCountsByState: unknown,
                  killSwitch: unknown,
                  sources: unknown,
                  auditOutboxPending: unknown,
                  rejectedOrdersToday: unknown,
                },
          ),
        }),
      );

      await screen.findByTestId('status-guests');
      for (const testId of PARTS) {
        const part = screen.getByTestId(testId);
        expect(part.tagName).toBe('SECTION');
        expect(part).toHaveAttribute('data-state', state);
        expect(part).not.toHaveAttribute('data-slot');
        expect(part).not.toHaveAttribute('role');
        expect(
          Array.from(part.attributes).filter((attribute) =>
            attribute.name.startsWith('data-radix'),
          ),
        ).toEqual([]);
        expect(part).toHaveClass('bg-card', 'rounded-lg');
      }
    },
  );

  // 261213-canvas-fidelity U5 (BR3.1, BR3.2; artboard AdminEstado; NFR12.2, NFR13.2).
  it('draws the four cards in the order of the artboard, each named by its h2, then the three groups', async () => {
    renderStatus();
    await screen.findByTestId('status-guests');

    const order = PARTS.map((testId) => screen.getByTestId(testId));
    for (let index = 1; index < order.length; index += 1) {
      expect(
        (order[index - 1] as HTMLElement).compareDocumentPosition(order[index] as HTMLElement) &
          Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
    }
    expect(screen.getByRole('region', { name: text.guests })).toBe(order[0]);
    expect(screen.getByRole('region', { name: text.killSwitch })).toBe(order[1]);
    expect(screen.getByRole('region', { name: text.rejectedToday })).toBe(order[2]);
    expect(screen.getByRole('region', { name: text.auditOutbox })).toBe(order[3]);
  });

  it('names the three groups by their own h2', async () => {
    renderStatus();
    await screen.findByTestId('status-guests');

    for (const [testId, name] of [
      ['status-invites', text.invites],
      ['status-bots', text.bots],
      ['status-sources', text.sources],
    ] as const) {
      const group = screen.getByTestId(testId);
      const heading = within(group).getByRole('heading', { level: 2, name });
      expect(group).toHaveAttribute('aria-labelledby', heading.id);
    }
  });

  it('puts the time of the reading before "Atualizar" on the first line', async () => {
    renderStatus();
    const updated = await screen.findByTestId('system-status-updated');

    expect(
      updated.compareDocumentPosition(screen.getByTestId('system-status-refresh')) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });

  it('reads only the status on opening, and once more after "Atualizar", with no style attribute', async () => {
    const api = renderStatus();
    await screen.findByTestId('status-guests');
    await waitFor(() => expect(api.getKillSwitch).toHaveBeenCalled());

    expect(screenCalls(api, { inShell: true })).toEqual(['getSystemStatus']);
    expect(api.getSystemStatus).toHaveBeenCalledTimes(1);

    await userEvent.click(screen.getByTestId('system-status-refresh'));
    await waitFor(() => expect(api.getSystemStatus).toHaveBeenCalledTimes(2));
    expect(screenCalls(api, { inShell: true })).toEqual(['getSystemStatus']);
    expect(screen.getByTestId('system-status').querySelectorAll('[style]')).toHaveLength(0);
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
