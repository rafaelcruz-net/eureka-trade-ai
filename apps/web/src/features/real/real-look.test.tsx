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

/**
 * 261213-canvas-fidelity U4 (BR6.3; founder Q1): a card of the REAL is the card of the artboards (the card surface and
 * the line of the theme), never with the violet side, which stays only on the notices.
 */
function expectPanel(element: Element | null) {
  expect(element).toHaveClass('bg-card', 'border-border');
  expect(element?.className).not.toMatch(/border-l-real/);
}

/** 261213-canvas-fidelity U4 (NFR12.2): no element of the screen carries a style attribute. */
function expectNoStyle(container: HTMLElement) {
  expect(container.querySelectorAll('[style]')).toHaveLength(0);
}

describe('the REAL badge and the notices (BR3.1, BR3.3)', () => {
  it('RealBadge is the real Badge of the UI kit, with its text and no hidden glyph', () => {
    render(<RealBadge />);
    const badge = screen.getByTestId('real-badge');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    // 261210-restyle-v2 U1 (C3; BR4.5): the REAL pair of the theme replaces the background bg-real.
    expect(badge).toHaveClass('bg-badge-real-bg', 'text-badge-real-fg');
    // 261213-canvas-fidelity U4 (BR6.1; founder Q1): the same text, without the "◆".
    expect(badge).toHaveTextContent(/^REAL$/);
    expect(badge.querySelector('[aria-hidden="true"]')).toBeNull();
  });

  it('PauseBanner and ReleaseStatus are warning notices with an icon, the text and role status', () => {
    render(
      <>
        <PauseBanner reason="KILL_SWITCH" />
        <ReleaseStatus release={null} />
      </>,
    );
    for (const testId of ['real-pause-banner', 'real-release-status']) {
      const notice = screen.getByTestId(testId);
      // 261216-web-canvas-fidelity U4 (BR4.12; NFR3.5): the warning notice of the canvas in place of the Alert of the
      // shared kit (the warning surface and border of the theme in place of the left warning border); the same role,
      // data-testid, decorative icon and text.
      expect(notice).toHaveAttribute('data-slot', 'canvas-notice');
      expect(notice).toHaveAttribute('data-variant', 'warning');
      expect(notice).toHaveAttribute('role', 'status');
      expect(notice).toHaveClass('bg-warning-background', 'border-warning-border', 'text-warning');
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

  it('OrderStateBadge is a Badge with its text, never an Alert, and no hidden glyph', () => {
    render(<OrderStateBadge state="AMBIGUOUS" reservedLamports={500_000_000n} testId="s" />);
    const badge = screen.getByTestId('s');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    expect(badge).not.toHaveAttribute('role');
    expect(badge).toHaveTextContent(text.orderStates.AMBIGUOUS as string);
    expect(badge).toHaveTextContent('0,500000000 SOL');
    // 261213-canvas-fidelity U4 (BR6.2; founder Q1): the variant of today and no glyph.
    expect(badge).toHaveClass('bg-badge-warning-bg', 'text-badge-warning-fg');
    expect(badge.querySelector('[aria-hidden="true"]')).toBeNull();
  });
});

describe('the REAL screens with the look of the theme (BR3.1, BR3.4, BR3.7, BR3.8)', () => {
  it('W15: the title carries the REAL badge, the balance sits in muted blocks and the cap in a card of the artboard', async () => {
    await renderReal(realApi(), <OverviewScreen timeZone="America/Sao_Paulo" />);

    const title = screen.getByRole('heading', { level: 1 });
    expect(within(title).getByTestId('real-overview-title-badge')).toHaveTextContent('REAL');
    // 261213-canvas-fidelity U4 (BR1.2, BR6.3, BR6.4; founder Q1): the parts of the balance on the muted blocks of 14 px
    // and every card without the violet side.
    const part = screen.getByTestId('real-overview-free').closest('div');
    // 261216-web-canvas-fidelity U4: the same radius of 14 px, now the token of the theme (rounded-inner).
    expect(part).toHaveClass('bg-muted', 'rounded-inner');
    expect(part?.className).not.toMatch(/border-l-real/);
    expect(screen.getByTestId('real-cap')).toHaveAttribute('data-slot', 'card');
    for (const testId of ['real-overview-balance', 'real-cap', 'real-pnl-card']) {
      expectPanel(screen.getByTestId(testId));
    }
    expect(screen.getByTestId('real-pnl-card')).toHaveAttribute('data-slot', 'card');
    expectThemedButtons();
  });

  it('W18: with the kill switch the notice has icon and text, and the withdrawal stays shown and enabled', async () => {
    await renderReal(
      realApi({ getBotWallet: jest.fn(async () => walletDto({ pausedReason: 'KILL_SWITCH' })) }),
      <DepositWithdrawScreen />,
    );

    const notice = screen.getByTestId('real-kill-switch');
    // 261216-web-canvas-fidelity U4 (BR4.12): the warning notice of the canvas (a div) in place of the <p> with the
    // Alert classes; the "⛔" written in text became the icon, hidden, next to the same text.
    expect(notice.tagName).toBe('DIV');
    expect(notice).toHaveAttribute('data-slot', 'canvas-notice');
    expect(notice).toHaveAttribute('role', 'status');
    expect(notice).toHaveClass('bg-warning-background', 'border-warning-border');
    expect(notice).toHaveTextContent(text.depositWithdraw.killSwitch);
    expect(notice.textContent).not.toContain('⛔');
    expect(notice.querySelector('svg[aria-hidden="true"]')).not.toBeNull();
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
      // 261216-web-canvas-fidelity U4 (BR4.10; WebRealOrdens): the selected tab on the active segment of the theme,
      // without border; it still says it in aria-selected (asserted below).
      expect(tab).toHaveClass('aria-selected:bg-segment-active', 'aria-selected:text-foreground');
      expect(tab).not.toHaveClass('aria-selected:border-border');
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

  it('W15: a gain of the P&L REAL takes the gain color, with the "+" written and the hidden arrow ▲ (BR1.6)', async () => {
    await renderPnl({ realizedLamports: '84000000', unrealizedLamports: '12000000' });

    // 261213-canvas-fidelity U4 (BR1.6; founder Q7): the arrow ▲ in a hidden child before the text, in the color of
    // the value; the "+" stays written in the text (it was "no arrow" in 261210-restyle-v2).
    for (const testId of ['real-pnl-realized', 'real-pnl-unrealized']) {
      const value = screen.getByTestId(testId);
      expect(value).toHaveClass('text-gain');
      expect(value).not.toHaveClass('text-loss');
      expectArrow(value, '▲', '+');
    }
  });

  it('W15: a loss takes the loss color, with the "-" written and the hidden arrow ▼ (BR1.6)', async () => {
    await renderPnl({ realizedLamports: '-120000000', unrealizedLamports: '-1' });

    expect(screen.getByTestId('real-pnl-realized')).toHaveClass('text-loss');
    expect(screen.getByTestId('real-pnl-realized')).toHaveTextContent('-0,120000000 SOL');
    expect(screen.getByTestId('real-pnl-unrealized')).toHaveClass('text-loss');
    expect(screen.getByTestId('real-pnl-unrealized')).toHaveTextContent('-0,000000001 SOL');
    expectArrow(screen.getByTestId('real-pnl-realized'), '▼', '-');
    expectArrow(screen.getByTestId('real-pnl-unrealized'), '▼', '-');
  });

  it('W15: beyond 2^53 lamports the arrow and the color follow signOfLamports and every digit stays (BR1.6, NFR15.6)', async () => {
    await renderPnl({
      realizedLamports: '9007199254740993',
      unrealizedLamports: '-9007199254740993',
    });

    const realized = screen.getByTestId('real-pnl-realized');
    expect(realized).toHaveClass('text-gain');
    expectArrow(realized, '▲', '+');
    expect(realized).toHaveTextContent('+9.007.199,254740993 SOL');
    const unrealized = screen.getByTestId('real-pnl-unrealized');
    expect(unrealized).toHaveClass('text-loss');
    expectArrow(unrealized, '▼', '-');
    expect(unrealized).toHaveTextContent('-9.007.199,254740993 SOL');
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
    // 261213-canvas-fidelity U4 (BR1.6, NFR15.8): no arrow at zero nor without a price.
    for (const testId of ['real-pnl-realized', 'real-pnl-unrealized']) {
      expect(screen.getByTestId(testId).querySelector('[aria-hidden="true"]')).toBeNull();
      expect(screen.getByTestId(testId).textContent).not.toMatch(/[▲▼]/);
    }
  });

  it('W15: the total of the server in the font of the text, every value of the balance and of the P&L in JetBrains Mono (BR1.2)', async () => {
    const { container } = await renderRealWithContainer(
      realApi(),
      <OverviewScreen timeZone="America/Sao_Paulo" />,
    );

    expect(screen.getByTestId('real-overview-balance')).toHaveAttribute('data-slot', 'card');
    expectPanel(screen.getByTestId('real-overview-balance'));
    // 261213-canvas-fidelity U4 (BR1.2): the total in the font of the text with digits of the same width, the text of
    // today (the total of the server, never a sum made here).
    const total = screen.getByTestId('real-overview-total');
    expect(total).toHaveTextContent('1,460000000 SOL');
    expect(total).toHaveClass('tabular-nums');
    expect(total).not.toHaveClass('font-mono');
    for (const testId of [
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
    expectNoStyle(container);
  });

  it('W18: the deposit address and the amounts of the withdrawal are in JetBrains Mono (BR2.1)', async () => {
    const { container } = await renderRealWithContainer(realApi(), <DepositWithdrawScreen />);

    for (const testId of [
      'real-deposit-address',
      'real-withdraw-available',
      'real-withdraw-reserved',
      'real-withdraw-amount',
    ]) {
      expect(screen.getByTestId(testId)).toHaveClass('font-mono');
    }
    // 261213-canvas-fidelity U4 (BR3.1, BR6.3; founder Q1): the two cards of the artboard, without the violet side.
    expectPanel(screen.getByTestId('real-deposit'));
    expectPanel(screen.getByTestId('real-withdraw'));
    expectNoStyle(container);
  });

  it('W19: each mode is an option card around its native radio; the checked one takes the accent (BR2.4)', async () => {
    const { container } = await renderRealWithContainer(realApi(), <ModeScreen />);

    for (const mode of ['SIGNED', 'AUTO_EXITS', 'AUTO_FULL']) {
      const card = screen.getByTestId(`real-mode-card-${mode}`);
      const radio = within(card).getByRole('radio');
      expect(radio).toBe(screen.getByTestId(`real-mode-option-${mode}`));
      expect(radio.tagName).toBe('INPUT');
      // 261213-canvas-fidelity U4 (BR6.4): the radius of 16 px of WebRealModo in place of rounded-md.
      // 261216-web-canvas-fidelity U4 (BR4.8): the same 16 px as the token of the option card of the canvas, and the
      // checked one on the surface of a selected option of the theme (it was the accent surface).
      expect(card).toHaveClass(
        'rounded-option',
        'p-4',
        'border-border',
        'has-[input:checked]:border-primary',
        'has-[input:checked]:bg-option-selected',
      );
      expect(radio).toHaveClass('size-[18px]');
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
    expectPanel(screen.getByTestId('real-mode-form'));
    expectNoStyle(container);
  });

  it('W20: the tabs sit in the segmented rail of the canvas, and the amounts of an order are in JetBrains Mono (BR2.5)', async () => {
    const { container } = await renderRealWithContainer(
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
      // 261216-web-canvas-fidelity U4 (BR4.10): the active segment of the theme in place of the card surface.
      expect(tab).toHaveClass('rounded-full', 'aria-selected:bg-segment-active');
    }
    // 261213-canvas-fidelity U4 (BR5.3, BR6.3; founder Q1): the table and the order cards on the card surface with the
    // line of the theme, and no card of the REAL with the violet side.
    const region = screen.getByTestId('real-orders-scroll');
    expectPanel(region);
    expectPanel(screen.getByTestId(`real-order-card-${orderDto().realOrderId}`));
    expectPanel(screen.getByTestId('real-fiscal-export'));
    expect(container.querySelectorAll('[class*="border-l-real"]')).toHaveLength(0);
    const row = screen.getByTestId(`real-order-row-${orderDto().realOrderId}`);
    expect(within(row).getByText('0,200000000 SOL')).toHaveClass('font-mono');
    expect(within(row).getByText('0,000005000 SOL')).toHaveClass('font-mono');
    expectNoStyle(container);
  });
});

/** The hidden arrow is the first child of the value; the text without it starts with the sign written. */
function expectArrow(value: HTMLElement, arrow: string, sign: '+' | '-') {
  const hidden = value.querySelector('[aria-hidden="true"]');
  expect(hidden).not.toBeNull();
  expect(hidden).toBe(value.firstElementChild);
  expect(hidden?.textContent?.trim()).toBe(arrow);
  const written = (value.textContent ?? '').replace(hidden?.textContent ?? '', '');
  expect(written.startsWith(sign)).toBe(true);
}

async function renderRealWithContainer(api: jest.Mocked<GuestApi>, screenNode: ReactNode) {
  tokenStore.set('access-token-value');
  const result = render(<RealProviders api={api}>{screenNode}</RealProviders>);
  await act(async () => settle(20));
  return result;
}
