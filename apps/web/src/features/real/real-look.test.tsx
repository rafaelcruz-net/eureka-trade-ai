import { act, fireEvent, render, screen, within } from '@testing-library/react';
import type { ReactNode } from 'react';
import type { GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { settle } from '@/features/dashboard/test-support';
import { realMessages as text } from '@/features/real/messages';
import { resetSessionReal } from '@/features/real/session-real';
import { orderDto, problem, RealProviders, realApi, walletDto } from '@/features/real/test-support';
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
    expect(selector).toHaveClass('rounded-lg', 'border-border');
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
      expect(tab).toHaveClass('aria-selected:border-primary', 'focus-visible:ring-2');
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
