import { act, fireEvent, render, screen, within } from '@testing-library/react';
import type { ReactNode } from 'react';
import type { GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { settle } from '@/features/dashboard/test-support';
import { realMessages as text } from '@/features/real/messages';
import { resetSessionReal } from '@/features/real/session-real';
import {
  orderDto,
  pnlDto,
  problem,
  RealProviders,
  realApi,
  walletDto,
} from '@/features/real/test-support';
import { OrderStateBadge } from '@/features/real/components/OrderStateBadge';
import { PauseBanner } from '@/features/real/components/PauseBanner';
import { RealBadge } from '@/features/real/components/RealBadge';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { ReleaseStatus } from '@/features/real/components/ReleaseStatus';
import { toRealError } from '@/features/real/api';
import { DepositWithdrawScreen } from '@/features/real/screens/DepositWithdrawScreen';
import { ModeScreen } from '@/features/real/screens/ModeScreen';
import { OrdersScreen } from '@/features/real/screens/OrdersScreen';
import { OverviewScreen } from '@/features/real/screens/OverviewScreen';

/**
 * 261206-frontend-redesign U3, written after the code (Step 3 of the plan; US3.1; BR3.1, BR3.3, BR3.4, BR3.6 to BR3.8,
 * BR3.12; NFR5.3, NFR10.5): the new look of the REAL screens. Texts, roles, data-testid and behaviour are the ones of
 * the tests of each screen; these check the parts of the UI kit, the icons next to the texts, the two forms of the
 * orders switched by Tailwind classes, and the withdrawal still shown and enabled with the kill switch on.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/real',
}));

async function renderReal(api: jest.Mocked<GuestApi>, screenNode: ReactNode) {
  tokenStore.set('access-token-value');
  render(<RealProviders api={api}>{screenNode}</RealProviders>);
  await act(async () => settle(20));
}

/** Every button of the page has the classes of buttonVariants: its own look and a visible focus ring (BR3.12). */
function expectThemedButtons() {
  for (const button of screen.getAllByRole('button')) {
    expect(button.className).toMatch(/focus-visible:ring-2/);
    expect(button.className).toMatch(/inline-flex/);
  }
}

beforeEach(() => resetSessionReal());
afterEach(() => tokenStore.clear());

describe('the REAL badge and the notices (BR3.1, BR3.3)', () => {
  it('RealBadge is the real Badge of the UI kit, with icon and text', () => {
    render(<RealBadge />);
    const badge = screen.getByTestId('real-badge');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    // 261210-restyle-v2 U1 (C3; BR4.5): the REAL pair of the theme replaces the background bg-real.
    expect(badge).toHaveClass('bg-badge-real-bg', 'text-badge-real-fg');
    expect(badge).toHaveTextContent('◆ REAL');
    expect(badge.querySelector('[aria-hidden="true"]')).toHaveTextContent('◆');
  });

  it('PauseBanner and ReleaseStatus are warning Alerts with an icon, the text and role status', () => {
    render(
      <>
        <PauseBanner reason="KILL_SWITCH" />
        <ReleaseStatus release={null} />
      </>,
    );
    for (const testId of ['real-pause-banner', 'real-release-status']) {
      const notice = screen.getByTestId(testId);
      expect(notice).toHaveAttribute('data-slot', 'alert');
      expect(notice).toHaveAttribute('role', 'status');
      expect(notice).toHaveClass('border-l-warning');
      expect(notice.querySelector('svg[aria-hidden="true"]')).not.toBeNull();
      expect(notice.textContent?.trim()).not.toBe('');
    }
    expect(screen.getByTestId('real-release-status')).toHaveTextContent(text.notReleased);
  });

  it('RealErrorNotice is a destructive Alert with the icon, role alert and a themed retry', () => {
    const retry = jest.fn();
    render(
      <RealErrorNotice error={toRealError(problem(500, 'INTERNAL'))} onRetry={retry} testId="e" />,
    );
    const notice = screen.getByTestId('e');
    expect(notice).toHaveAttribute('data-slot', 'alert');
    expect(notice).toHaveAttribute('role', 'alert');
    expect(notice).toHaveClass('border-l-destructive');
    expect(notice.querySelector('svg[aria-hidden="true"]')).not.toBeNull();
    expect(screen.getByTestId('e-text')).toHaveTextContent(text.genericError);
    expectThemedButtons();
    fireEvent.click(screen.getByTestId('e-retry'));
    expect(retry).toHaveBeenCalledTimes(1);
  });

  it('OrderStateBadge is a Badge with icon and text, never an Alert', () => {
    render(<OrderStateBadge state="AMBIGUOUS" reservedLamports={500_000_000n} testId="s" />);
    const badge = screen.getByTestId('s');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    expect(badge).not.toHaveAttribute('role');
    expect(badge).toHaveTextContent(text.orderStates.AMBIGUOUS as string);
    expect(badge).toHaveTextContent('0,500000000 SOL');
    expect(badge.querySelector('[aria-hidden="true"]')?.textContent?.trim()).toBe('⟳');
  });
});

describe('the REAL screens with the look of the theme (BR3.1, BR3.4, BR3.7, BR3.8)', () => {
  it('W15: the title carries the REAL badge, the balance sits in REAL tiles and the cap in a REAL Card', async () => {
    await renderReal(realApi(), <OverviewScreen timeZone="America/Sao_Paulo" />);

    const title = screen.getByRole('heading', { level: 1 });
    expect(within(title).getByTestId('real-overview-title-badge')).toHaveTextContent('REAL');
    expect(screen.getByTestId('real-overview-free').closest('div')).toHaveClass('border-l-real');
    expect(screen.getByTestId('real-cap')).toHaveAttribute('data-slot', 'card');
    expect(screen.getByTestId('real-cap')).toHaveClass('border-l-real');
    expect(screen.getByTestId('real-pnl-card')).toHaveAttribute('data-slot', 'card');
    expectThemedButtons();
  });

  it('W18: with the kill switch the notice has icon and text, and the withdrawal stays shown and enabled', async () => {
    await renderReal(
      realApi({ getBotWallet: jest.fn(async () => walletDto({ pausedReason: 'KILL_SWITCH' })) }),
      <DepositWithdrawScreen />,
    );

    const notice = screen.getByTestId('real-kill-switch');
    expect(notice.tagName).toBe('P');
    expect(notice).toHaveAttribute('role', 'status');
    expect(notice).toHaveClass('border-l-warning');
    expect(notice).toHaveTextContent(text.depositWithdraw.killSwitch);
    expect(notice.querySelector('[aria-hidden="true"]')).not.toBeNull();
    const withdraw = screen.getByTestId('real-withdraw');
    expect(withdraw).toHaveAttribute('data-slot', 'card');
    expect(withdraw).toBeVisible();
    expect(screen.getByTestId('real-withdraw-amount')).toBeEnabled();
    expect(screen.getByTestId('real-withdraw-submit')).toBeEnabled();
    expect(screen.getByTestId('real-withdraw-all')).toBeEnabled();
    expectThemedButtons();
  });

  it('W19: the mode radios stay native inside the themed fieldset with its legend', async () => {
    await renderReal(realApi(), <ModeScreen />);

    const selector = screen.getByTestId('real-mode-selector');
    expect(selector.tagName).toBe('FIELDSET');
    // 261210-restyle-v2 U3 (BR2.4): the frame of the fieldset left for the option cards of WebRealModo; the legend
    // stays visible and names the group.
    expect(selector.querySelector('legend')).toHaveTextContent(text.mode.title);
    expect(screen.getByRole('group', { name: text.mode.title })).toBe(selector);
    for (const radio of within(selector).getAllByRole('radio')) {
      expect(radio.tagName).toBe('INPUT');
      expect(radio).toHaveClass('accent-primary', 'focus-visible:ring-2');
    }
    expect(screen.getByTestId('real-mode-form')).toHaveAttribute('data-slot', 'card');
    expectThemedButtons();
  });

  it('W20: the table sits in its scroll region shown from 768 px, and the cards are shown only below it', async () => {
    await renderReal(
      realApi({
        listRealOrders: jest.fn(async (request: { state?: string } = {}) =>
          request.state === 'QUOTED'
            ? { items: [], total: 0 }
            : { items: [orderDto({ state: 'CONFIRMED' })], total: 1 },
        ),
      }),
      <OrdersScreen timeZone="America/Sao_Paulo" />,
    );

    const table = screen.getByTestId('real-orders-table');
    const region = table.closest('[data-slot="table-scroll"]');
    expect(region).toHaveAttribute('role', 'region');
    expect(region).toHaveClass('hidden', 'md:block');
    expect(table.querySelectorAll('tbody tr')).toHaveLength(1);
    const cards = screen.getByTestId('real-orders-cards');
    expect(cards).toHaveClass('grid', 'md:hidden');
    expect(cards).not.toHaveClass('hidden');
    expect(within(cards).getAllByRole('listitem')).toHaveLength(1);
  });

  it('W20: the own tabs keep their roles and arrows with the classes of the theme (decision Q1)', async () => {
    await renderReal(realApi(), <OrdersScreen timeZone="America/Sao_Paulo" />);

    const tablist = screen.getByTestId('real-orders-tabs');
    expect(tablist).toHaveAttribute('role', 'tablist');
    const orders = screen.getByTestId('real-orders-tab-orders');
    const conditionals = screen.getByTestId('real-orders-tab-conditionals');
    for (const tab of [orders, conditionals]) {
      expect(tab).toHaveAttribute('role', 'tab');
      // 261210-restyle-v2 U3 (BR2.5): the selected tab of the segmented rail takes the card surface and a border (it
      // was underlined in the primary color); it still says it in aria-selected.
      expect(tab).toHaveClass('aria-selected:bg-card', 'aria-selected:border-border');
      expect(tab).toHaveClass('focus-visible:ring-2');
    }
    expect(orders).toHaveAttribute('aria-selected', 'true');
    await act(async () => {
      fireEvent.keyDown(orders, { key: 'ArrowRight' });
    });
    await act(async () => settle(20));
    expect(screen.getByTestId('real-orders-tab-conditionals')).toHaveAttribute(
      'aria-selected',
      'true',
    );
    expect(screen.getByTestId('real-orders-panel-conditionals')).toHaveAttribute(
      'role',
      'tabpanel',
    );
  });
});

/**
 * 261210-restyle-v2 U3, written after the code (Steps 5, 7, 8 and 9; US3.1; BR2.1 to BR2.5, BR3.1, BR3.2; NFR8.1): the
 * REAL screens in the look of the canvas (WebReal, WebRealSaque, WebRealModo, WebRealOrdens): the values in JetBrains
 * Mono, the color of the sign of the P&L REAL next to the sign written (no arrow), the option cards of the modes around
 * the native radios and the segmented rail of the tabs. Texts and test ids are the ones of the tests of each screen.
 */
describe('the REAL screens in the look of the canvas (U3)', () => {
  async function renderPnl(pnl: Parameters<typeof pnlDto>[0]) {
    await renderReal(
      realApi({ getRealPnl: jest.fn(async () => pnlDto(pnl)) }),
      <OverviewScreen timeZone="America/Sao_Paulo" />,
    );
  }

  it('W15: a gain of the P&L REAL takes the gain color, with the "+" written and no arrow (BR3.2)', async () => {
    await renderPnl({ realizedLamports: '84000000', unrealizedLamports: '12000000' });

    for (const testId of ['real-pnl-realized', 'real-pnl-unrealized']) {
      const value = screen.getByTestId(testId);
      expect(value).toHaveClass('text-gain');
      expect(value).not.toHaveClass('text-loss');
      expect(value.textContent).toMatch(/^\+/);
    }
    expect(screen.getByTestId('real-pnl-card').textContent).not.toMatch(/[▲▼↑↓]/);
  });

  it('W15: a loss takes the loss color, with the "-" written (BR3.2)', async () => {
    await renderPnl({ realizedLamports: '-120000000', unrealizedLamports: '-1' });

    expect(screen.getByTestId('real-pnl-realized')).toHaveClass('text-loss');
    expect(screen.getByTestId('real-pnl-realized')).toHaveTextContent('-0,120000000 SOL');
    expect(screen.getByTestId('real-pnl-unrealized')).toHaveClass('text-loss');
    expect(screen.getByTestId('real-pnl-unrealized')).toHaveTextContent('-0,000000001 SOL');
  });

  it('W15: zero and an unknown unrealized P&L keep the color of the text, never gain nor loss (BR3.2)', async () => {
    await renderPnl({
      realizedLamports: '0',
      unrealizedStatus: 'UNKNOWN',
      unrealizedLamports: undefined,
    });

    for (const testId of ['real-pnl-realized', 'real-pnl-unrealized']) {
      const value = screen.getByTestId(testId);
      expect(value).toHaveClass('text-foreground');
      expect(value).not.toHaveClass('text-gain');
      expect(value).not.toHaveClass('text-loss');
    }
    expect(screen.getByTestId('real-pnl-realized')).toHaveTextContent('0,000000000 SOL');
    expect(screen.getByTestId('real-pnl-unrealized')).toHaveTextContent(text.noPrice);
  });

  it('W15: the total of the server and every value of the balance and of the P&L are in JetBrains Mono (BR2.1)', async () => {
    await renderReal(realApi(), <OverviewScreen timeZone="America/Sao_Paulo" />);

    expect(screen.getByTestId('real-overview-balance')).toHaveAttribute('data-slot', 'card');
    expect(screen.getByTestId('real-overview-balance')).toHaveClass('border-l-real');
    expect(screen.getByTestId('real-overview-total')).toHaveTextContent('1,460000000 SOL');
    for (const testId of [
      'real-overview-total',
      'real-overview-free',
      'real-overview-reserved',
      'real-overview-fee-reserve',
      'real-overview-above-cap',
      'real-pnl-realized',
      'real-pnl-unrealized',
      'real-pnl-fees',
    ]) {
      expect(screen.getByTestId(testId)).toHaveClass('font-mono', 'tabular-nums');
    }
    expect(screen.getByTestId('real-cap-input')).toHaveClass('font-mono');
    // The shortcuts of today, drawn as the pills of the canvas.
    expect(screen.getByTestId('real-overview-deposit-link')).toHaveAttribute(
      'href',
      '/real/deposito-saque',
    );
    expect(screen.getByTestId('real-overview-orders-link')).toHaveAttribute('href', '/real/ordens');
    expect(screen.getByTestId('real-overview-mode-link')).toHaveAttribute('href', '/real/modo');
    expect(screen.getByTestId('real-overview-mode-link')).toHaveClass('rounded-full');
  });

  it('W18: the deposit address and the amounts of the withdrawal are in JetBrains Mono (BR2.1)', async () => {
    await renderReal(realApi(), <DepositWithdrawScreen />);

    for (const testId of [
      'real-deposit-address',
      'real-withdraw-available',
      'real-withdraw-reserved',
      'real-withdraw-amount',
    ]) {
      expect(screen.getByTestId(testId)).toHaveClass('font-mono');
    }
    expect(screen.getByTestId('real-deposit')).toHaveClass('border-l-real');
    expect(screen.getByTestId('real-withdraw')).toHaveClass('border-l-real');
  });

  it('W19: each mode is an option card around its native radio; the checked one takes the accent (BR2.4)', async () => {
    await renderReal(realApi(), <ModeScreen />);

    for (const mode of ['SIGNED', 'AUTO_EXITS', 'AUTO_FULL']) {
      const card = screen.getByTestId(`real-mode-card-${mode}`);
      const radio = within(card).getByRole('radio');
      expect(radio).toBe(screen.getByTestId(`real-mode-option-${mode}`));
      expect(radio.tagName).toBe('INPUT');
      expect(card).toHaveClass(
        'rounded-md',
        'border-border',
        'has-[:checked]:border-primary',
        'has-[:checked]:bg-accent',
      );
      expect(card.className).not.toMatch(/border-l-real/);
    }
    // The label keeps only the name and "(atual)": the specs find the radio by it.
    expect(screen.getByLabelText('Assinada (atual)')).toBeChecked();
    expect(screen.getByLabelText('Automática total')).not.toBeChecked();
    expect(screen.getByLabelText('Automática total')).toHaveAccessibleDescription(
      'O bot opera sozinho pela carteira do bot, dentro do teto.',
    );
    fireEvent.click(screen.getByLabelText('Automática total'));
    expect(screen.getByTestId('real-mode-option-AUTO_FULL')).toBeChecked();
  });

  it('W20: the tabs sit in the segmented rail of the canvas, and the amounts of an order are in JetBrains Mono (BR2.5)', async () => {
    await renderReal(
      realApi({
        listRealOrders: jest.fn(async (request: { state?: string } = {}) =>
          request.state === 'QUOTED'
            ? { items: [], total: 0 }
            : { items: [orderDto({ state: 'CONFIRMED' })], total: 1 },
        ),
      }),
      <OrdersScreen timeZone="America/Sao_Paulo" />,
    );

    const rail = screen.getByTestId('real-orders-tabs');
    expect(rail).toHaveClass('rounded-full', 'bg-muted', 'flex-wrap');
    expect(within(rail).getAllByRole('tab')).toHaveLength(2);
    for (const tab of within(rail).getAllByRole('tab')) {
      expect(tab).toHaveClass('rounded-full', 'aria-selected:bg-card');
    }
    const region = screen.getByTestId('real-orders-scroll');
    expect(region).toHaveClass('bg-card', 'border-l-real');
    const row = screen.getByTestId(`real-order-row-${orderDto().realOrderId}`);
    expect(within(row).getByText('0,200000000 SOL')).toHaveClass('font-mono');
    expect(within(row).getByText('0,000005000 SOL')).toHaveClass('font-mono');
  });
});
