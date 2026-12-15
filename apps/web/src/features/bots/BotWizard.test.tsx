import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent, { type UserEvent } from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { BotDetail, GuestApi } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { BotWizard } from '@/features/bots/BotWizard';
import { BOT_ID, detail, LIMITS, summary, TEMPLATE } from '@/features/bots/fixtures';
import { botMessages } from '@/features/bots/messages';

const replace = jest.fn();
let search = new URLSearchParams();
let route = { botId: '0b0e0000-0000-4000-8000-000000000001' };

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: jest.fn() }),
  useSearchParams: () => search,
  useParams: () => route,
}));

afterEach(() => {
  replace.mockReset();
  search = new URLSearchParams();
  route = { botId: '0b0e0000-0000-4000-8000-000000000001' };
});

const text = botMessages.discovery;

const ACCOUNT_LIMITS = {
  currency: 'SOL' as const,
  cap: { status: 'KNOWN' as const, value: '5000000000' },
  orderMax: { status: 'KNOWN' as const, value: '500000000', percentOfCap: '10' },
  dailyBuys: { status: 'KNOWN' as const, count: 20 },
  dailyLoss: { status: 'KNOWN' as const, value: '1000000000', percentOfCap: '20' },
};

let user: UserEvent;

beforeEach(() => {
  tokenStore.clear();
  user = userEvent.setup({ delay: null });
});

/** A draft at its confirmation (step 3) in {@code market} with {@code kind}. */
function wizardAt(
  market: 'PAPER' | 'REAL',
  kind: 'DISCOVERY' | 'CUSTOM_RULES',
  overrides: Partial<GuestApi> = {},
) {
  const tokenSelection =
    kind === 'DISCOVERY'
      ? { kind, tokens: [], rules: [] }
      : { kind, tokens: [], rules: [{ field: 'HOLDERS', operator: 'GTE', value: '1' }] };
  const api = fakeApi({
    getBot: jest.fn(async () =>
      detail({
        market,
        mode: market,
        draftStep: 3,
        tokenSelection: tokenSelection as never,
      }),
    ),
    listStrategyTemplates: jest.fn(async () => [TEMPLATE]),
    saveBotDraft: jest.fn(async () => summary({ state: 'VALIDATED' })),
    getRealAccountLimits: jest.fn(async () => ACCOUNT_LIMITS),
    ...overrides,
  });
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <BotWizard />
    </Providers>,
  );
  return api;
}

// 261213-canvas-fidelity U1 (BR2.1, BR2.7, BR2.11): the h1 wizard-title is in the top bar, focused when the screen
// opens, with one badge: the default "MODO PAPER (simulado)" while loading, the badge of the bot once ready.
describe('the title of the wizard in the frame', () => {
  it('keeps one h1 in the top bar, with the badge of the mode of the bot once ready', async () => {
    wizardAt('PAPER', 'DISCOVERY');

    const title = screen.getByTestId('wizard-title');
    expect(screen.getByRole('banner')).toContainElement(title);
    expect(title).toHaveFocus();
    expect(title).toHaveTextContent(botMessages.paperLabel);
    const badge = await screen.findByTestId('wizard-mode-badge');
    expect(screen.getByTestId('wizard-title')).toContainElement(badge);
    expect(badge).toHaveTextContent('SIMULADO');
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.queryByTestId('app-simulated-badge')).toBeNull();
  });
});

describe('M3, the confirmation of a REAL bot in discovery (261201-bot-delete-discovery U3, US4.1)', () => {
  it('shows the fixed warning and the box unchecked only for a REAL bot in discovery (BR3.1)', async () => {
    wizardAt('REAL', 'DISCOVERY');

    expect(await screen.findByTestId('wizard-real-warning')).toHaveTextContent(text.realWarning);
    const box = screen.getByRole('checkbox', { name: text.realAccept });
    expect(box).not.toBeChecked();
  });

  it('keeps the button disabled, with its reason for the screen reader, until the box is checked (BR3.1)', async () => {
    wizardAt('REAL', 'DISCOVERY');

    const next = await screen.findByTestId('wizard-next-3');
    expect(next).toBeDisabled();
    expect(next).toHaveAccessibleDescription(text.realAcceptNeeded);
    await user.click(screen.getByRole('checkbox', { name: text.realAccept }));
    expect(next).toBeEnabled();
    expect(screen.queryByTestId('wizard-real-accept-reason')).toBeNull();
  });

  it('unchecks the box when the person goes back and returns (BR3.3)', async () => {
    wizardAt('REAL', 'DISCOVERY');

    await user.click(await screen.findByRole('checkbox', { name: text.realAccept }));
    await user.click(screen.getByTestId('wizard-back-3'));
    await user.click(await screen.findByTestId('real-limits-continue'));

    expect(await screen.findByRole('checkbox', { name: text.realAccept })).not.toBeChecked();
    expect(screen.getByTestId('wizard-next-3')).toBeDisabled();
  });

  it('sends step 3 with the acceptance once the box is checked (BR1.1)', async () => {
    const api = wizardAt('REAL', 'DISCOVERY');

    await user.click(await screen.findByRole('checkbox', { name: text.realAccept }));
    await user.click(screen.getByTestId('wizard-next-3'));

    await waitFor(() =>
      expect(api.saveBotDraft).toHaveBeenCalledWith(BOT_ID, {
        step: 3,
        realDiscoveryAccepted: true,
      }),
    );
    expect(await screen.findByTestId('wizard-start')).toBeInTheDocument();
  });

  it('shows the sentence of the 422 and unchecks the box when the API asks the acceptance again (BR3.2)', async () => {
    wizardAt('REAL', 'DISCOVERY', {
      saveBotDraft: jest.fn(async () => {
        throw new ApiError(422, 'REAL_DISCOVERY_ACCEPTANCE_REQUIRED');
      }),
    });

    await user.click(await screen.findByRole('checkbox', { name: text.realAccept }));
    await user.click(screen.getByTestId('wizard-next-3'));

    expect(await screen.findByTestId('wizard-notice')).toHaveTextContent(text.realAcceptRefused);
    expect(screen.getByRole('checkbox', { name: text.realAccept })).not.toBeChecked();
    expect(screen.getByTestId('wizard-step-3')).toBeInTheDocument();
  });

  it('never shows the warning for a PAPER bot, which validates without the field (BR3.4)', async () => {
    const api = wizardAt('PAPER', 'DISCOVERY');

    const next = await screen.findByTestId('wizard-next-3');
    expect(screen.queryByTestId('wizard-real-warning')).toBeNull();
    expect(screen.queryByRole('checkbox', { name: text.realAccept })).toBeNull();
    await user.click(next);
    await waitFor(() => expect(api.saveBotDraft).toHaveBeenCalledWith(BOT_ID, { step: 3 }));
  });

  it('never shows the warning for a REAL bot with its own filters (BR3.4)', async () => {
    wizardAt('REAL', 'CUSTOM_RULES');

    expect(await screen.findByTestId('wizard-next-3')).toBeEnabled();
    expect(screen.queryByTestId('wizard-real-warning')).toBeNull();
  });

  it('starts a REAL draft in the discovery, which step 1 now offers (BR1.7)', async () => {
    fakeApi();
    const api = wizardAt('REAL', 'DISCOVERY', {
      getBot: jest.fn(async () =>
        detail({
          market: 'REAL',
          mode: 'REAL',
          draftStep: 1,
          tokenSelection: { kind: 'DISCOVERY' } as never,
        }),
      ),
    });

    expect(await screen.findByTestId('wizard-kind-DISCOVERY')).toBeChecked();
    expect(screen.getByTestId('wizard-kind-DISCOVERY')).toBeEnabled();
    expect(api.saveBotDraft).not.toHaveBeenCalled();
  });
});

const MINT = 'TestMintWizard11111111111111111111111111111';
const RULE = { field: 'HOLDERS', operator: 'GTE', value: '1' };

/** A wizard on the draft `bot`, with the address `query`; the screen is rendered again on demand. */
function wizardOn(bot: Partial<BotDetail>, query = '', overrides: Partial<GuestApi> = {}) {
  search = new URLSearchParams(query);
  const api = fakeApi({
    getBot: jest.fn(async () => detail(bot)),
    listStrategyTemplates: jest.fn(async () => [TEMPLATE]),
    saveBotDraft: jest.fn(async () => summary({ state: 'DRAFT' })),
    getRealAccountLimits: jest.fn(async () => ACCOUNT_LIMITS),
    ...overrides,
  });
  tokenStore.set('access-token-value');
  const view = render(
    <Providers api={api}>
      <BotWizard />
    </Providers>,
  );
  const again = () =>
    view.rerender(
      <Providers api={api}>
        <BotWizard />
      </Providers>,
    );
  return { api, again };
}

/**
 * 261213-canvas-fidelity U3 (BR2.6 to BR2.11, BR3.1; NFR13.3, NFR15.1): the kind of step 1 in the address, the pages of
 * the canvas for a PAPER bot, the saves of each page and the reopening by the server.
 */
describe('the wizard on the pages of the canvas', () => {
  it('uses a valid kind of the address while the stored selection is empty', async () => {
    wizardOn({ tokenSelection: { kind: 'DISCOVERY', tokens: [], rules: [] } }, 'kind=CUSTOM_RULES');

    expect(await screen.findByTestId('wizard-kind-CUSTOM_RULES')).toBeChecked();
  });

  it('ignores the kind of the address when the stored selection has tokens or rules', async () => {
    wizardOn(
      { tokenSelection: { kind: 'CUSTOM_RULES', tokens: [], rules: [RULE] } as never },
      'kind=DISCOVERY',
    );

    expect(await screen.findByTestId('wizard-kind-CUSTOM_RULES')).toBeChecked();
    expect(screen.getByTestId('wizard-kind-DISCOVERY')).not.toBeChecked();
  });

  it('ignores a kind out of the closed list and keeps the rule of before', async () => {
    wizardOn({ tokenSelection: { kind: 'DISCOVERY', tokens: [], rules: [] } }, 'kind=XYZ');

    expect(await screen.findByTestId('wizard-kind-DISCOVERY')).toBeChecked();
  });

  it('with TOKENS and a mint, the token enters the selection once', async () => {
    wizardOn(
      { tokenSelection: { kind: 'TOKENS', tokens: [{ chain: 'solana', mint: MINT }], rules: [] } },
      `kind=TOKENS&chain=solana&mint=${MINT}`,
    );

    expect(await screen.findByTestId('wizard-token-0')).toHaveTextContent(MINT);
    expect(screen.queryByTestId('wizard-token-1')).toBeNull();
  });

  it.each([
    ['PAPER', 'Etapa 3 de 5: Saldo virtual'],
    ['REAL', 'Etapa 3 de 5: Limites REAL da conta'],
  ] as const)(
    'a %s bot takes kind, chain and mint out of the address after step 1, without reading it again',
    async (market, next) => {
      const { api, again } = wizardOn(
        { market, mode: market, tokenSelection: { kind: 'DISCOVERY', tokens: [], rules: [] } },
        `kind=DISCOVERY&chain=solana&mint=${MINT}`,
      );

      await screen.findByTestId('wizard-filter-version');
      await user.click(screen.getByTestId('wizard-next-1'));

      expect(await screen.findByTestId('wizard-step')).toHaveTextContent(next);
      expect(replace).toHaveBeenCalledWith(`/bots/new/${BOT_ID}`, { scroll: false });
      search = new URLSearchParams();
      again();
      expect(screen.getByTestId('wizard-step')).toHaveTextContent(next);
      expect(api.getBot).toHaveBeenCalledTimes(1);
    },
  );

  it('a change of the bot of the route without a remount reads the new address', async () => {
    const getBot = jest.fn(async (id: string) =>
      detail({ botId: id, tokenSelection: { kind: 'DISCOVERY', tokens: [], rules: [] } }),
    );
    const { again } = wizardOn({}, 'kind=CUSTOM_RULES', { getBot: getBot as never });
    expect(await screen.findByTestId('wizard-kind-CUSTOM_RULES')).toBeChecked();

    route = { botId: 'other-bot' };
    search = new URLSearchParams('kind=TOKENS');
    again();

    await waitFor(() => expect(getBot).toHaveBeenLastCalledWith('other-bot'));
    expect(await screen.findByTestId('wizard-kind-TOKENS')).toBeChecked();
  });

  it('saves nothing on "Continuar" of the balance nor on "Voltar"; saves steps 2 and 3, in order, on the limits', async () => {
    const order: number[] = [];
    const saveBotDraft = jest.fn(async (_id: string, body: { step: number }) => {
      order.push(body.step);
      return summary({ state: body.step === 3 ? 'VALIDATED' : 'DRAFT' });
    });
    wizardOn({ draftStep: 2 }, '', { saveBotDraft: saveBotDraft as never });

    await user.click(await screen.findByTestId('wizard-next-2'));
    await user.click(await screen.findByTestId('wizard-back-limits'));
    await user.click(await screen.findByTestId('wizard-next-2'));
    expect(saveBotDraft).not.toHaveBeenCalled();
    await user.click(await screen.findByTestId('wizard-next-3'));

    await screen.findByTestId('wizard-start');
    expect(order).toEqual([2, 3]);
  });

  it('a failure of step 3 keeps "Limites" open with the message and the same button repeats both', async () => {
    const saveBotDraft = jest
      .fn()
      .mockResolvedValueOnce(summary({ state: 'DRAFT' }))
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue(summary({ state: 'VALIDATED' }));
    wizardOn({ draftStep: 3 }, '', { saveBotDraft });

    await user.click(await screen.findByTestId('wizard-next-3'));

    expect(await screen.findByTestId('wizard-notice')).toHaveTextContent(
      botMessages.wizard.saveError,
    );
    expect(screen.getByTestId('wizard-step')).toHaveTextContent('Etapa 4 de 5: Limites');
    await user.click(screen.getByTestId('wizard-next-3'));
    await screen.findByTestId('wizard-start');
    expect(saveBotDraft.mock.calls.map((call) => (call[1] as { step: number }).step)).toEqual([
      2, 3, 2, 3,
    ]);
  });

  it('"Voltar" from the review of a VALIDATED bot opens "Limites" without saving', async () => {
    const { api } = wizardOn({ state: 'VALIDATED', draftStep: 3, limits: LIMITS });

    expect(await screen.findByTestId('wizard-step')).toHaveTextContent('Etapa 5 de 5: Revisão');
    await user.click(screen.getByTestId('wizard-back-3'));

    expect(await screen.findByTestId('wizard-step')).toHaveTextContent('Etapa 4 de 5: Limites');
    expect(api.saveBotDraft).not.toHaveBeenCalled();
  });

  it.each([
    ['PAPER', 1, 'DRAFT', 'Etapa 2 de 5: Seleção de tokens'],
    ['PAPER', 2, 'DRAFT', 'Etapa 3 de 5: Saldo virtual'],
    ['PAPER', 3, 'DRAFT', 'Etapa 4 de 5: Limites'],
    ['PAPER', 3, 'VALIDATED', 'Etapa 5 de 5: Revisão'],
    ['REAL', 1, 'DRAFT', 'Etapa 2 de 5: Seleção de tokens'],
    ['REAL', 2, 'DRAFT', 'Etapa 3 de 5: Limites REAL da conta'],
    ['REAL', 3, 'DRAFT', 'Etapa 4 de 5: Revisão'],
    ['REAL', 3, 'VALIDATED', 'Etapa 5 de 5: Início'],
  ] as const)(
    'a %s draft at draftStep %i (%s) reopens at %s',
    async (market, draftStep, state, name) => {
      wizardOn({
        market,
        mode: market,
        draftStep,
        state,
        tokenSelection: { kind: 'CUSTOM_RULES', tokens: [], rules: [RULE] } as never,
      });

      expect(await screen.findByTestId('wizard-step')).toHaveTextContent(name);
    },
  );

  it('"Seleção de tokens" has no "Voltar"', async () => {
    wizardOn({ draftStep: 1 });

    await screen.findByTestId('wizard-next-1');
    expect(screen.queryByRole('button', { name: botMessages.wizard.back })).toBeNull();
  });

  it('a balance typed and never saved does not come back after a reload', async () => {
    const view = wizardOn({ draftStep: 2, virtualBalance: '1500.000000' });

    await user.clear(await screen.findByTestId('wizard-balance'));
    await user.type(screen.getByTestId('wizard-balance'), '3000');
    expect(view.api.saveBotDraft).not.toHaveBeenCalled();
    cleanup();

    wizardOn({ draftStep: 2, virtualBalance: '1500.000000' });
    expect(await screen.findByTestId('wizard-balance')).toHaveValue('1500.000000');
  });
});
