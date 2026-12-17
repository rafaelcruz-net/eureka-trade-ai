import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { GuestApi, LastCycleSelection } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { LastCycleTokens } from '@/features/bots/LastCycleTokens';
import { BOT_ID, MINT, OTHER_MINT } from '@/features/bots/fixtures';
import { botMessages } from '@/features/bots/messages';

const text = botMessages.discovery;
const ZONE = 'America/Sao_Paulo';

const CYCLE: LastCycleSelection = {
  filterKind: 'DEFAULT',
  filterVersion: 1,
  cycleAt: '2026-10-28T15:05:00Z',
  outcome: 'SELECTED',
  tokens: [
    {
      chain: 'solana',
      mint: MINT,
      symbol: 'DISC',
      fields: [
        // The API order is shuffled on purpose: the table keeps the fixed order of the five fields.
        { field: 'RISK_SCORE', status: 'KNOWN', value: '40' },
        {
          field: 'LIQUIDITY',
          status: 'KNOWN',
          value: '80000.5',
          source: 'Simulada',
          observedAt: '2026-10-28T15:04:00Z',
        },
        { field: 'VOLUME_24H', status: 'KNOWN', value: '150000', source: 'Simulada' },
        { field: 'HOLDERS', status: 'KNOWN', value: '350' },
        { field: 'AGE_MINUTES', status: 'KNOWN', value: '90' },
      ],
    },
    {
      chain: 'solana',
      mint: OTHER_MINT,
      fields: [
        { field: 'LIQUIDITY', status: 'KNOWN', value: '60000' },
        { field: 'HOLDERS', status: 'UNKNOWN' },
      ],
    },
  ],
};

function renderWith(api: jest.Mocked<GuestApi>) {
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <LastCycleTokens botId={BOT_ID} timeZone={ZONE} />
    </Providers>,
  );
  return api;
}

describe('LastCycleTokens (261201-bot-delete-discovery U1, US1.2)', () => {
  it('before the first cycle says it is still searching', async () => {
    const api = renderWith(fakeApi());

    expect(screen.getByRole('status')).toHaveTextContent(text.lastCycleLoading);
    expect(await screen.findByTestId('bot-last-cycle-searching')).toHaveTextContent(text.searching);
    expect(api.getBotLastCycle).toHaveBeenCalledWith(BOT_ID);
  });

  it('an empty cycle says no token passed, with the reason when it only evaluated exits', async () => {
    renderWith(
      fakeApi({
        getBotLastCycle: jest.fn(async () => ({
          ...CYCLE,
          outcome: 'LISTING_UNAVAILABLE' as const,
          tokens: [],
        })),
      }),
    );

    expect(await screen.findByTestId('bot-last-cycle-empty')).toHaveTextContent(text.emptyCycle);
    expect(screen.getByTestId('bot-last-cycle-only-exits')).toHaveTextContent(
      text.onlyExits.LISTING_UNAVAILABLE as string,
    );
    // 261216-web-canvas-fidelity U3 (BR3.12; WebBot): "Ciclo das HH:MM" in the zone of the person (15:05 UTC is 12:05).
    expect(screen.getByTestId('bot-last-cycle-at')).toHaveTextContent('Ciclo das 12:05');
  });

  // 261216-web-canvas-fidelity U3 (BR3.7, BR3.12; Q4, Q13, D3-12; WebBot): Token, Liquidez and Holders; the columns
  // Volume 24 h, Idade and Risco left the screen and there is no column "Decisão".
  it('shows the tokens with Token, Liquidez and Holders, source and time in the zone of the person', async () => {
    renderWith(fakeApi({ getBotLastCycle: jest.fn(async () => CYCLE) }));

    const table = await screen.findByTestId('bot-last-cycle-table');
    const heads = within(table)
      .getAllByRole('columnheader')
      .map((head) => head.textContent);
    expect(heads).toEqual([text.token, 'Liquidez', 'Holders']);
    expect(table).not.toHaveTextContent('Decisão');
    expect(table).toHaveClass('min-w-[480px]');
    expect(screen.getAllByTestId('bot-last-cycle-row')).toHaveLength(2);
    expect(screen.getAllByTestId('bot-last-cycle-row')[0]).toHaveTextContent(/^DISC/);
    const liquidity = screen.getByTestId(`bot-last-cycle-${MINT}-LIQUIDITY`);
    expect(liquidity).toHaveTextContent('80.000,5');
    expect(liquidity).toHaveTextContent('Simulada');
    expect(liquidity).toHaveClass('text-right');
    // 15:04 UTC is 12:04 in São Paulo.
    expect(liquidity).toHaveTextContent('12:04');
    expect(screen.queryByTestId(`bot-last-cycle-${MINT}-AGE_MINUTES`)).toBeNull();
    expect(screen.queryByTestId(`bot-last-cycle-${MINT}-RISK_SCORE`)).toBeNull();
  });

  it('writes unknown, never 0, for a missing field', async () => {
    renderWith(
      fakeApi({
        getBotLastCycle: jest.fn(async () => ({
          ...CYCLE,
          tokens: [
            {
              chain: 'solana',
              mint: OTHER_MINT,
              fields: [{ field: 'HOLDERS' as const, status: 'UNKNOWN' as const }],
            },
          ],
        })),
      }),
    );

    const holders = await screen.findByTestId(`bot-last-cycle-${OTHER_MINT}-HOLDERS`);
    expect(holders).toHaveTextContent(text.unknown);
    expect(holders).not.toHaveTextContent('0');
    // A field absent from the answer is unknown too.
    expect(screen.getByTestId(`bot-last-cycle-${OTHER_MINT}-LIQUIDITY`)).toHaveTextContent(
      text.unknown,
    );
  });

  // 261210-restyle-v2 U2 (BR4.1): the unknown in the neutral badge; the test id stays on the cell, no data-status.
  // 261216-web-canvas-fidelity U3: the text of the board, "desconhecido", without the "?".
  it('shows an unknown field in the neutral badge, with the test id on the cell and no data-status', async () => {
    renderWith(fakeApi({ getBotLastCycle: jest.fn(async () => CYCLE) }));

    const cell = await screen.findByTestId(`bot-last-cycle-${OTHER_MINT}-HOLDERS`);
    expect(cell.tagName).toBe('TD');
    const badge = cell.querySelector('[data-slot="badge"]');
    expect(badge).not.toBeNull();
    expect(badge?.textContent).toBe(text.unknown);
    expect(badge).toHaveClass(
      'bg-badge-neutral-bg',
      'whitespace-normal',
      '[overflow-wrap:anywhere]',
    );
    expect(badge).not.toHaveAttribute('data-status');
    expect(cell).not.toHaveAttribute('data-status');
  });

  it('keeps the wide table in its own region reachable by the keyboard', async () => {
    renderWith(fakeApi({ getBotLastCycle: jest.fn(async () => CYCLE) }));

    // 261216-web-canvas-fidelity U3 (WebBot): the region is named "Tokens do último ciclo", as on the board (the card
    // carries the same name by its h2).
    const region = await screen.findByTestId('bot-last-cycle-scroll');
    expect(region).toHaveAttribute('role', 'region');
    expect(region).toHaveAccessibleName(text.lastCycleTitle);
    expect(region).toHaveAttribute('tabindex', '0');
  });

  it('an error offers "Tentar de novo" and reads again', async () => {
    const user = userEvent.setup();
    const getBotLastCycle = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValueOnce(CYCLE);
    renderWith(fakeApi({ getBotLastCycle }));

    expect(await screen.findByRole('alert')).toHaveTextContent(text.lastCycleError);
    await user.click(screen.getByRole('button', { name: botMessages.retry }));
    expect(await screen.findByTestId('bot-last-cycle-table')).toBeInTheDocument();
    expect(getBotLastCycle).toHaveBeenCalledTimes(2);
  });

  // 261213-canvas-fidelity U3 (BR4.6): the limit of the cycle is said only for a bot in the automatic discovery; the
  // title is the h2 of the section and the six columns stay.
  it('says "no máximo 10 por ciclo, nunca com dado desconhecido" only in the discovery', async () => {
    tokenStore.set('access-token-value');
    const api = fakeApi({ getBotLastCycle: jest.fn(async () => CYCLE) });
    const { unmount } = render(
      <Providers api={api}>
        <LastCycleTokens botId={BOT_ID} timeZone={ZONE} discovery />
      </Providers>,
    );

    const at = await screen.findByTestId('bot-last-cycle-at');
    expect(at).toHaveTextContent(
      /^Ciclo das \d{2}:\d{2} · no máximo 10 por ciclo, nunca com dado desconhecido$/,
    );
    expect(
      screen.getByRole('heading', { level: 2, name: text.lastCycleTitle }),
    ).toBeInTheDocument();
    expect(
      within(screen.getByTestId('bot-last-cycle-table')).getAllByRole('columnheader'),
    ).toHaveLength(3);
    unmount();

    renderWith(fakeApi({ getBotLastCycle: jest.fn(async () => CYCLE) }));
    const plain = await screen.findByTestId('bot-last-cycle-at');
    expect(plain).toHaveTextContent(/^Ciclo das /);
    expect(plain).not.toHaveTextContent('no máximo 10');
  });
});
