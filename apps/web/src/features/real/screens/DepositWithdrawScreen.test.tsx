import { act, fireEvent, render, screen, within } from '@testing-library/react';
import type { GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { settle } from '@/features/dashboard/test-support';
import {
  abbreviateAddress,
  DepositWithdrawScreen,
} from '@/features/real/screens/DepositWithdrawScreen';
import { realMessages as text } from '@/features/real/messages';
import { resetSessionReal, updateSessionReal } from '@/features/real/session-real';
import { TRACKING_INTERVAL_MS, TRACKING_LIMIT_MS } from '@/features/real/hooks/useTracking';
import {
  BOT_ADDRESS,
  browserStorageText,
  MAIN_ADDRESS,
  MINT,
  pnlDto,
  problem,
  RealProviders,
  realApi,
  walletDto,
  withdrawalDto,
} from '@/features/real/test-support';
import RealDepositWithdrawPage from '@/app/real/deposito-saque/page';

/**
 * 261113-trading-real-bot U6, Step 14, written after the code (R6; US2.2, US5.1, US5.2; BR1.4, BR6; S21 to S25, S42,
 * S44; U6-NFR3.4, U6-NFR4.4, U6-NFR4.6, U6-NFR7.4, U6-NFR7.6; team.md "saque só para a carteira principal" and "novo
 * aceite dos termos"): the deposit address and the withdrawal, always visible and enabled.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/real/deposito-saque',
}));

const MAIN_SHORT = abbreviateAddress(MAIN_ADDRESS);

async function renderScreen(api: jest.Mocked<GuestApi> = realApi(), newKey?: () => string) {
  tokenStore.set('access-token-value');
  render(
    <RealProviders api={api}>
      <DepositWithdrawScreen newKey={newKey} />
    </RealProviders>,
  );
  await act(async () => settle(20));
  return api;
}

async function click(testId: string) {
  await act(async () => {
    fireEvent.click(screen.getByTestId(testId));
  });
  await act(async () => settle(20));
}

beforeEach(() => resetSessionReal());
afterEach(() => {
  jest.useRealTimers();
  tokenStore.clear();
});

describe('R6 deposit', () => {
  it('the page shows the deposit address with "Copiar" and the note of the cap', async () => {
    tokenStore.set('access-token-value');
    render(
      <RealProviders api={realApi()}>
        <RealDepositWithdrawPage />
      </RealProviders>,
    );
    await act(async () => settle(20));

    expect(screen.getByTestId('real-deposit-address')).toHaveTextContent(BOT_ADDRESS);
    expect(screen.getByTestId('real-deposit')).toHaveTextContent(text.depositWithdraw.depositNote);
    expect(screen.getByTestId('real-deposit-copy')).toHaveTextContent('Copiar');
  });

  it('works with the REAL off and without any release: the release is never needed here (BR6.4)', async () => {
    const api = await renderScreen(
      realApi({
        getRealRelease: jest.fn(async () => {
          throw problem(403, 'REAL_DISABLED');
        }),
      }),
    );

    expect(screen.queryByTestId('real-unavailable')).toBeNull();
    expect(screen.getByTestId('real-withdraw-submit')).toBeEnabled();
    expect(api.getBotWallet).toHaveBeenCalled();
  });
});

describe('R6 withdrawal', () => {
  it('the destination is the main wallet, abbreviated, without any field to edit it (BR6.5, U6-NFR1.8)', async () => {
    await renderScreen();

    expect(screen.getByTestId('real-withdraw-destination')).toHaveTextContent(
      `Sacar para: ${MAIN_SHORT}`,
    );
    expect(screen.getByTestId('real-withdraw')).not.toHaveTextContent(MAIN_ADDRESS);
    expect(screen.getAllByRole('textbox')).toHaveLength(1);
    expect(screen.getByTestId('real-withdraw-available')).toHaveTextContent('1,250000000 SOL');
    expect(screen.getByTestId('real-withdraw-reserved')).toHaveTextContent('0,200000000 SOL');
  });

  it('confirms with amount and destination, sends the lamports and follows the state (S24, BR6.1, U6-NFR3.4)', async () => {
    jest.useFakeTimers({ advanceTimers: true });
    const requestRealWithdrawal = jest.fn(async () => withdrawalDto());
    const getRealWithdrawal = jest
      .fn()
      .mockResolvedValueOnce(withdrawalDto({ state: 'SENT' }))
      .mockResolvedValue(withdrawalDto({ state: 'CONFIRMED' }));
    await renderScreen(realApi({ requestRealWithdrawal, getRealWithdrawal }));
    fireEvent.change(screen.getByLabelText(text.depositWithdraw.amountLabel), {
      target: { value: '0,5' },
    });
    await click('real-withdraw-submit');

    expect(screen.getByTestId('real-withdraw-confirm-amount')).toHaveTextContent('0,500000000 SOL');
    expect(screen.getByTestId('real-withdraw-confirm-destination')).toHaveTextContent(MAIN_SHORT);
    expect(screen.getByTestId('real-withdraw-confirm-cancel')).toHaveFocus();
    await click('real-withdraw-confirm-submit');
    expect(requestRealWithdrawal).toHaveBeenCalledWith(
      { amount: { lamports: '500000000' } },
      expect.any(String),
    );

    await act(async () => jest.advanceTimersByTimeAsync(TRACKING_INTERVAL_MS));
    expect(screen.getByTestId('real-withdraw-state')).toHaveTextContent('Saque: Enviado');
    await act(async () => jest.advanceTimersByTimeAsync(TRACKING_INTERVAL_MS));
    expect(screen.getByTestId('real-withdraw-state')).toHaveTextContent('Saque: Confirmado');
    expect(browserStorageText()).not.toMatch(/500000000|Main|Bot/);
  });

  it('two clicks on "Confirmar" send ONE request (S24, U6-NFR7.6)', async () => {
    let resolve: (value: ReturnType<typeof withdrawalDto>) => void = () => undefined;
    const requestRealWithdrawal = jest.fn(
      () => new Promise<ReturnType<typeof withdrawalDto>>((done) => (resolve = done)),
    );
    await renderScreen(realApi({ requestRealWithdrawal }));
    await click('real-withdraw-all');

    fireEvent.click(screen.getByTestId('real-withdraw-confirm-submit'));
    fireEvent.click(screen.getByTestId('real-withdraw-confirm-submit'));

    expect(requestRealWithdrawal).toHaveBeenCalledTimes(1);
    expect(requestRealWithdrawal).toHaveBeenCalledWith(
      { amount: { all: true } },
      expect.any(String),
    );
    await act(async () => resolve(withdrawalDto({ kind: 'TOTAL' })));
  });

  it('a network failure and "Tentar de novo" resend with the SAME Idempotency-Key (S25, U6-NFR7.4)', async () => {
    const requestRealWithdrawal = jest
      .fn()
      .mockRejectedValueOnce(problem(0, 'NETWORK'))
      .mockResolvedValue(withdrawalDto());
    await renderScreen(realApi({ requestRealWithdrawal }));
    fireEvent.change(screen.getByLabelText(text.depositWithdraw.amountLabel), {
      target: { value: '0,5' },
    });
    await click('real-withdraw-submit');
    await click('real-withdraw-confirm-submit');
    expect(screen.getByTestId('real-withdraw-confirm-error')).toHaveTextContent(
      text.errors.NETWORK,
    );

    await click('real-withdraw-confirm-error-retry');

    expect(requestRealWithdrawal).toHaveBeenCalledTimes(2);
    expect(requestRealWithdrawal.mock.calls[1]).toEqual(requestRealWithdrawal.mock.calls[0]);
  });

  it('refuses an amount above the free balance, zero or with 10 decimals before sending', async () => {
    const api = await renderScreen();
    for (const [value, reason] of [
      ['2', 'ABOVE_MAX'],
      ['0', 'ZERO'],
      ['0,0000000001', 'TOO_MANY_DECIMALS'],
    ]) {
      fireEvent.change(screen.getByLabelText(text.depositWithdraw.amountLabel), {
        target: { value },
      });
      await click('real-withdraw-submit');
      expect(screen.getByTestId('real-withdraw-amount-error')).toHaveTextContent(
        text.depositWithdraw.invalid[reason as string] as string,
      );
    }
    expect(api.requestRealWithdrawal).not.toHaveBeenCalled();
    expect(screen.queryByRole('alertdialog')).toBeNull();
  });

  it('with the kill switch it shows the band and the withdrawal stays enabled (S21, BR6.4)', async () => {
    await renderScreen(
      realApi({ getBotWallet: jest.fn(async () => walletDto({ pausedReason: 'KILL_SWITCH' })) }),
    );

    expect(screen.getByTestId('real-kill-switch')).toHaveTextContent(
      text.depositWithdraw.killSwitch,
    );
    expect(screen.getByTestId('real-withdraw-submit')).toBeEnabled();
    expect(screen.getByTestId('real-withdraw-all')).toBeEnabled();
    expect(screen.getByTestId('real-sell-all')).toBeEnabled();
  });

  it('with a divergence it says "Disponível para saque agora" and the limit of the server in text (S22)', async () => {
    await renderScreen(
      realApi({
        getBotWallet: jest.fn(async () => walletDto({ pausedReason: 'DIVERGENCE' })),
        requestRealWithdrawal: jest.fn(async () => {
          throw problem(
            422,
            'WITHDRAWAL_LIMITED_BY_DIVERGENCE',
            'Maximum withdrawable: 750000000 lamports.',
          );
        }),
      }),
    );
    expect(screen.getByText(text.depositWithdraw.availableNow)).toBeInTheDocument();
    await click('real-withdraw-all');
    await click('real-withdraw-confirm-submit');

    expect(screen.getByTestId('real-withdraw-confirm-error')).toHaveTextContent(
      'Agora o saque está limitado a 0,750000000 SOL',
    );
  });

  it('without the new acceptance: the withdrawal opens, the band says so and nothing redirects (S23, S42, BR1.4)', async () => {
    const api = await renderScreen(
      realApi({
        getRealRelease: jest.fn(async () => {
          throw problem(403, 'TERMS_REACCEPTANCE_REQUIRED');
        }),
      }),
    );

    expect(screen.getByTestId('real-terms-pending')).toHaveTextContent(
      text.depositWithdraw.termsPending,
    );
    expect(screen.getByTestId('real-withdraw-submit')).toBeEnabled();
    expect(api.getRealPnl).not.toHaveBeenCalled();
    expect(api.listRealOrders).not.toHaveBeenCalledWith(expect.objectContaining({ limit: 20 }));
    expect(api.notifyTermsReacceptance).not.toHaveBeenCalled();
  });

  it('the tracking ends in 2 minutes with "Ainda processando; acompanhe em Ordens" (U6-NFR4.6)', async () => {
    jest.useFakeTimers({ advanceTimers: true });
    await renderScreen(
      realApi({
        requestRealWithdrawal: jest.fn(async () => withdrawalDto()),
        getRealWithdrawal: jest.fn(async () => withdrawalDto({ state: 'SENT' })),
      }),
    );
    await click('real-withdraw-all');
    await click('real-withdraw-confirm-submit');

    await act(async () => jest.advanceTimersByTimeAsync(TRACKING_LIMIT_MS + TRACKING_INTERVAL_MS));

    expect(screen.getByTestId('real-tracking-timeout')).toHaveTextContent(
      text.depositWithdraw.stillProcessing,
    );
  });
});

describe('R6 sell everything and withdraw', () => {
  it('confirms, starts the liquidation and ends DONE when the withdrawal of everything appears without positions', async () => {
    jest.useFakeTimers({ advanceTimers: true });
    const listRealWithdrawals = jest
      .fn()
      .mockResolvedValueOnce({ items: [withdrawalDto()], total: 1 })
      .mockResolvedValueOnce({ items: [withdrawalDto()], total: 1 })
      .mockResolvedValue({
        items: [withdrawalDto(), withdrawalDto({ withdrawalId: 'w-total', kind: 'TOTAL' })],
        total: 2,
      });
    const startRealLiquidation = jest.fn(async () => ({
      liquidationId: '0dde0000-0000-4000-8000-0000000000c1',
    }));
    await renderScreen(
      realApi({
        listRealWithdrawals,
        startRealLiquidation,
        getRealPnl: jest.fn(async () => pnlDto()),
      }),
    );
    await click('real-sell-all');
    expect(screen.getByRole('alertdialog')).toHaveTextContent('vende todas as posições');
    await click('real-withdraw-confirm-submit');
    expect(startRealLiquidation).toHaveBeenCalledWith(expect.any(String));
    expect(screen.getByTestId('real-sell-all-progress')).toBeInTheDocument();

    await act(async () => jest.advanceTimersByTimeAsync(TRACKING_INTERVAL_MS * 2));

    expect(screen.getByTestId('real-sell-all-done')).toHaveTextContent(
      text.depositWithdraw.liquidationDone,
    );
  });

  it('a PARTIAL liquidation lists the positions that stayed (S44, AC5.2.2)', async () => {
    jest.useFakeTimers({ advanceTimers: true });
    const listRealWithdrawals = jest
      .fn()
      .mockResolvedValueOnce({ items: [], total: 0 })
      .mockResolvedValue({
        items: [withdrawalDto({ withdrawalId: 'w-total', kind: 'TOTAL' })],
        total: 1,
      });
    await renderScreen(
      realApi({
        listRealWithdrawals,
        startRealLiquidation: jest.fn(async () => ({
          liquidationId: '0dde0000-0000-4000-8000-0000000000c1',
        })),
        getRealPnl: jest.fn(async () =>
          pnlDto({
            positions: [
              { mint: MINT, baseUnits: '1000', costLamports: '5', priceStatus: 'UNKNOWN' },
            ],
          }),
        ),
      }),
    );
    await click('real-sell-all');
    await click('real-withdraw-confirm-submit');

    await act(async () => jest.advanceTimersByTimeAsync(TRACKING_INTERVAL_MS));

    const partial = screen.getByTestId('real-sell-all-partial');
    expect(partial).toHaveTextContent(text.depositWithdraw.liquidationPartial);
    expect(partial).toHaveTextContent('Test…1111');
  });

  it('when the withdrawals before the liquidation cannot be read, an older TOTAL withdrawal never ends it (regression)', async () => {
    jest.useFakeTimers({ advanceTimers: true });
    let started = false;
    const listRealWithdrawals = jest.fn(async () => {
      if (!started) {
        throw new Error('network');
      }
      return { items: [withdrawalDto({ withdrawalId: 'w-old-total', kind: 'TOTAL' })], total: 1 };
    });
    await renderScreen(
      realApi({
        listRealWithdrawals,
        startRealLiquidation: jest.fn(async () => {
          started = true;
          return { liquidationId: '0dde0000-0000-4000-8000-0000000000c1' };
        }),
        getRealPnl: jest.fn(async () => pnlDto()),
      }),
    );
    await click('real-sell-all');
    await click('real-withdraw-confirm-submit');

    await act(async () => jest.advanceTimersByTimeAsync(TRACKING_INTERVAL_MS * 3));
    expect(screen.queryByTestId('real-sell-all-done')).not.toBeInTheDocument();
    expect(screen.queryByTestId('real-sell-all-partial')).not.toBeInTheDocument();

    await act(async () => jest.advanceTimersByTimeAsync(TRACKING_LIMIT_MS));
    expect(screen.getByTestId('real-tracking-timeout')).toHaveTextContent(
      text.depositWithdraw.stillProcessing,
    );
  });

  it('a liquidation already in progress is refused in text', async () => {
    await renderScreen(
      realApi({
        startRealLiquidation: jest.fn(async () => {
          throw problem(409, 'ORDER_ALREADY_IN_PROGRESS');
        }),
      }),
    );
    await click('real-sell-all');
    await click('real-withdraw-confirm-submit');

    expect(screen.getByTestId('real-withdraw-confirm-error')).toHaveTextContent(
      'Já há uma venda total em andamento',
    );
  });

  it('abbreviates an address to 4 + 4 characters', () => {
    expect(abbreviateAddress('AbCdEfGhIjKlMnOpWxYz')).toBe('AbCd…WxYz');
    expect(abbreviateAddress('short')).toBe('short');
  });
});

/**
 * 261213-canvas-fidelity U4, written after the code (W18 WebRealSaque; BR3.1 to BR3.4; founder Q11 and Q12; NFR13.2,
 * NFR15.3, NFR15.9): the sentence of "Depositar", the destination in two parts around the short address, the note that
 * the withdrawal is always available, "Copiar" with the whole address, the reads of today, and the withdrawal still
 * shown and enabled with every lock at once.
 */
describe('W18 deposit and withdrawal in the layout of WebRealSaque (U4)', () => {
  it('"Depositar" says the sentence of the artboard above the whole address (Q11, BR3.2)', async () => {
    await renderScreen();

    const deposit = screen.getByTestId('real-deposit');
    expect(deposit).toHaveTextContent(
      'Envie SOL da sua carteira principal para o endereço da carteira do bot:',
    );
    expect(screen.getByTestId('real-deposit-address')).toHaveTextContent(BOT_ADDRESS);
    // "Copiar" comes before the field of the withdrawal in the order of the HTML (and of the Tab).
    expect(
      screen
        .getByTestId('real-deposit-copy')
        .compareDocumentPosition(screen.getByLabelText(text.depositWithdraw.amountLabel)) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });

  it('the destination keeps its exact sentence with the short address in JetBrains Mono (NFR15.9)', async () => {
    await renderScreen();

    const destination = screen.getByTestId('real-withdraw-destination');
    expect(destination).toHaveTextContent(
      new RegExp(`^Sacar para: ${MAIN_SHORT} \\(sua carteira principal\\)$`),
    );
    expect(within(destination).getByText(MAIN_SHORT)).toHaveClass('font-mono');
    expect(screen.getByTestId('real-withdraw')).not.toHaveTextContent(MAIN_ADDRESS);
  });

  it('the "Sacar" card ends with the note that the withdrawal is always available (Q12, BR3.3)', async () => {
    await renderScreen();

    const note = screen.getByTestId('real-withdraw-always');
    expect(note).toHaveTextContent(
      'O saque para a carteira principal fica disponível a qualquer momento, inclusive com o REAL pausado.',
    );
    expect(screen.getByTestId('real-withdraw')).toContainElement(note);
    expect(screen.getByTestId('real-withdraw').lastElementChild).toBe(note);
  });

  it('"Copiar" writes the whole address of the bot wallet, and only it', async () => {
    const writeText = jest.fn(async () => undefined);
    Object.assign(navigator, { clipboard: { writeText } });
    await renderScreen();

    await click('real-deposit-copy');

    expect(writeText).toHaveBeenCalledTimes(1);
    expect(writeText).toHaveBeenCalledWith(walletDto().address);
    expect(screen.getByText(text.copied)).toBeInTheDocument();
  });

  it('opens with one read of the wallet and only the probe of the terms on the release (NFR13.2)', async () => {
    const api = await renderScreen(realApi({ listRealWithdrawals: jest.fn() }));

    // The RealArea of this screen never reads the release (BR6.4); the only reads of it are the probe of the new
    // acceptance of this screen and the menu of the shell, as before this Unit.
    expect(api.getRealRelease).toHaveBeenCalledTimes(2);
    expect(api.getBotWallet).toHaveBeenCalledTimes(2);
    expect(api.getRealPnl).not.toHaveBeenCalled();
    expect(api.listRealWithdrawals).not.toHaveBeenCalled();
  });

  it.each([
    ['without the new acceptance', 'TERMS_REACCEPTANCE_REQUIRED', 'real-terms-pending'],
    ['with the REAL off', 'REAL_DISABLED', null],
  ])(
    'with the kill switch and %s at once, the three actions stay and "Sacar" works (NFR15.3)',
    async (_case, code, band) => {
      const requestRealWithdrawal = jest.fn(async () => withdrawalDto());
      await renderScreen(
        realApi({
          getBotWallet: jest.fn(async () => walletDto({ pausedReason: 'KILL_SWITCH' })),
          getRealRelease: jest.fn(async () => {
            throw problem(403, code);
          }),
          requestRealWithdrawal,
        }),
      );

      expect(screen.getByTestId('real-kill-switch')).toBeInTheDocument();
      if (band) {
        expect(screen.getByTestId(band)).toBeInTheDocument();
      }
      for (const testId of ['real-withdraw-submit', 'real-withdraw-all', 'real-sell-all']) {
        expect(screen.getByTestId(testId)).toBeEnabled();
      }
      fireEvent.change(screen.getByTestId('real-withdraw-amount'), { target: { value: '0,1' } });
      expect(screen.getByTestId('real-withdraw-submit')).not.toBeDisabled();
      await click('real-withdraw-submit');
      await click('real-withdraw-confirm-submit');
      expect(requestRealWithdrawal).toHaveBeenCalledWith(
        { amount: { lamports: '100000000' } },
        expect.any(String),
      );
      expect(screen.getByTestId('real-withdraw-always')).toBeInTheDocument();
    },
  );
});

/**
 * 261216-web-canvas-fidelity U4, Step 3, written BEFORE any change to the screen (US4.3; BR4.1, BR4.2; NFR5.3, NFR8.28;
 * team.md "saque só para a carteira principal registrada"): the guards of the withdrawal pass on the code of today and
 * must keep passing after the canvas. The look may change; when the withdrawal shows, when it is enabled, what it reads,
 * what it sends and where it sends never change.
 */
describe('U4 guards of the withdrawal, written before the canvas (BR4.1, NFR5.3)', () => {
  it('with the kill switch the three actions stay enabled and "Sacar" keeps the primary color (BR4.2)', async () => {
    await renderScreen(
      realApi({ getBotWallet: jest.fn(async () => walletDto({ pausedReason: 'KILL_SWITCH' })) }),
    );

    expect(screen.getByTestId('real-kill-switch')).toBeInTheDocument();
    for (const testId of ['real-withdraw-submit', 'real-withdraw-all', 'real-sell-all']) {
      expect(screen.getByTestId(testId)).toBeEnabled();
      expect(screen.getByTestId(testId)).not.toHaveAttribute('disabled');
      expect(screen.getByTestId(testId)).not.toHaveAttribute('aria-disabled');
    }
    expect(screen.getByTestId('real-withdraw-submit')).toHaveClass('bg-primary');
    expect(screen.getByTestId('real-withdraw-submit')).not.toHaveClass('bg-destructive');
  });

  it('without a balance in the wallet "Sacar" stays enabled and a positive amount opens the confirmation (the server decides)', async () => {
    const requestRealWithdrawal = jest.fn(async () => withdrawalDto());
    await renderScreen(
      realApi({
        getBotWallet: jest.fn(async () => walletDto({ balance: undefined })),
        requestRealWithdrawal,
      }),
    );

    expect(screen.getByTestId('real-withdraw-available')).toHaveTextContent(text.noData);
    expect(screen.getByTestId('real-withdraw-submit')).toBeEnabled();
    fireEvent.change(screen.getByLabelText(text.depositWithdraw.amountLabel), {
      target: { value: '3' },
    });
    await click('real-withdraw-submit');

    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
    expect(screen.getByTestId('real-withdraw-confirm-amount')).toHaveTextContent('3,000000000 SOL');
    await click('real-withdraw-confirm-submit');
    expect(requestRealWithdrawal).toHaveBeenCalledWith(
      { amount: { lamports: '3000000000' } },
      expect.any(String),
    );
  });

  it('opens with the wallet and the probe of the terms only: the RealArea never reads the release (NFR8.28)', async () => {
    // The shell already knows the REAL of the session, so its own reads stay out of the count.
    updateSessionReal({ available: true, mode: 'SIGNED' });
    // A release that never answers: a RealArea that waited for it would never show the withdrawal.
    const getRealRelease = jest.fn(() => new Promise<never>(() => undefined));
    const api = await renderScreen(realApi({ getRealRelease, listRealWithdrawals: jest.fn() }));

    expect(screen.getByTestId('real-withdraw-submit')).toBeEnabled();
    expect(api.getBotWallet).toHaveBeenCalledTimes(1);
    // The one read of the release is the probe of the new acceptance of this screen.
    expect(getRealRelease).toHaveBeenCalledTimes(1);
    expect(api.getRealPnl).not.toHaveBeenCalled();
    // The only read of the orders is the signing banner of the frame (mode SIGNED), never the list of the screen.
    expect(api.listRealOrders).not.toHaveBeenCalledWith(expect.objectContaining({ limit: 20 }));
    expect(api.listRealWithdrawals).not.toHaveBeenCalled();
  });

  it('every request goes without a destination, and the destination of the confirmation is the main wallet abbreviated (BR4.1)', async () => {
    const requestRealWithdrawal = jest.fn(async () => withdrawalDto());
    const startRealLiquidation = jest.fn(async () => ({
      liquidationId: '0dde0000-0000-4000-8000-0000000000c1',
    }));
    await renderScreen(realApi({ requestRealWithdrawal, startRealLiquidation }));

    fireEvent.change(screen.getByLabelText(text.depositWithdraw.amountLabel), {
      target: { value: '0,25' },
    });
    await click('real-withdraw-submit');
    expect(screen.getByTestId('real-withdraw-confirm-destination')).toHaveTextContent(
      new RegExp(`^${MAIN_SHORT}$`),
    );
    await click('real-withdraw-confirm-submit');
    expect(requestRealWithdrawal).toHaveBeenLastCalledWith(
      { amount: { lamports: '250000000' } },
      expect.any(String),
    );

    await click('real-withdraw-all');
    expect(screen.getByTestId('real-withdraw-confirm-destination')).toHaveTextContent(
      new RegExp(`^${MAIN_SHORT}$`),
    );
    await click('real-withdraw-confirm-submit');
    expect(requestRealWithdrawal).toHaveBeenLastCalledWith(
      { amount: { all: true } },
      expect.any(String),
    );

    await click('real-sell-all');
    expect(screen.getByTestId('real-withdraw-confirm-destination')).toHaveTextContent(
      new RegExp(`^${MAIN_SHORT}$`),
    );
    await click('real-withdraw-confirm-submit');
    // The liquidation has no body at all: only its Idempotency-Key.
    expect(startRealLiquidation).toHaveBeenCalledWith(expect.any(String));
    expect(startRealLiquidation.mock.calls[0]).toHaveLength(1);

    for (const call of requestRealWithdrawal.mock.calls as unknown as [object, string][]) {
      expect(JSON.stringify(call[0])).not.toMatch(/destination|address|Main/i);
    }
  });
});
