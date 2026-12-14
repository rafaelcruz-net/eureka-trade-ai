import { render, screen, waitFor } from '@testing-library/react';
import userEvent, { type UserEvent } from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { GuestApi } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { BotWizard } from '@/features/bots/BotWizard';
import { BOT_ID, detail, summary, TEMPLATE } from '@/features/bots/fixtures';
import { botMessages } from '@/features/bots/messages';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  useParams: () => ({ botId: '0b0e0000-0000-4000-8000-000000000001' }),
}));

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
