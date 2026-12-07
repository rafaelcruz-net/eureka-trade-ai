import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { BotDetail as BotDetailData, GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { BotDetail } from '@/features/bots/BotDetail';
import { DetailShortcuts, prefersReducedMotion } from '@/features/bots/DetailShortcuts';
import { BOT_ID, detail, LIMITS } from '@/features/bots/fixtures';
import { botMessages } from '@/features/bots/messages';

/**
 * 261206-frontend-redesign U2 (W7; BR2.3, BR2.4, BR2.18; NFR5.1, NFR7.3): the bar of shortcuts of the bot screen. Only
 * the parts on the screen have a shortcut; the Enter (or the click) on a shortcut scrolls to its part, instantly with
 * reduced motion, and puts the focus on the h2 of the part; the bar is a nav with an accessible name.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  useParams: () => ({ botId: '0b0e0000-0000-4000-8000-000000000001' }),
}));

const parts = botMessages.detailParts;
const scrollIntoView = jest.fn();
const originalMatchMedia = window.matchMedia;

function setReducedMotion(reduce: boolean | null) {
  if (reduce === null) {
    Object.defineProperty(window, 'matchMedia', { configurable: true, value: undefined });
    return;
  }
  Object.defineProperty(window, 'matchMedia', {
    configurable: true,
    value: jest.fn((query: string) => ({
      matches: reduce && query === '(prefers-reduced-motion: reduce)',
      media: query,
    })),
  });
}

beforeEach(() => {
  scrollIntoView.mockReset();
  Element.prototype.scrollIntoView = scrollIntoView;
  setReducedMotion(false);
  tokenStore.clear();
});

afterAll(() => {
  Object.defineProperty(window, 'matchMedia', { configurable: true, value: originalMatchMedia });
});

/** The bar with two parts rendered next to it, each with an h2 that takes the focus. */
function renderBar() {
  render(
    <>
      <DetailShortcuts
        items={[
          { id: 'part-a', label: 'Resumo' },
          { id: 'part-b', label: 'Atividade' },
        ]}
      />
      <h2 id="part-a" tabIndex={-1}>
        Resumo
      </h2>
      <h2 id="part-b" tabIndex={-1}>
        Atividade
      </h2>
    </>,
  );
}

describe('DetailShortcuts', () => {
  it('is a nav named for screen readers with one link per part, to #<part>', () => {
    renderBar();

    const nav = screen.getByRole('navigation', { name: parts.nav });
    const links = within(nav).getAllByRole('link');
    expect(links.map((link) => link.textContent)).toEqual(['Resumo', 'Atividade']);
    expect(links[1]).toHaveAttribute('href', '#part-b');
  });

  it('the Enter on a shortcut puts the focus on the h2 of its part and scrolls smoothly', async () => {
    renderBar();
    const user = userEvent.setup();

    screen.getByRole('link', { name: 'Atividade' }).focus();
    await user.keyboard('{Enter}');

    expect(screen.getByRole('heading', { name: 'Atividade' })).toHaveFocus();
    expect(scrollIntoView).toHaveBeenCalledWith({ behavior: 'smooth', block: 'start' });
  });

  it('with reduced motion the scroll is instant (never smooth)', async () => {
    setReducedMotion(true);
    renderBar();

    await userEvent.click(screen.getByRole('link', { name: 'Resumo' }));

    expect(scrollIntoView).toHaveBeenCalledWith({ behavior: 'auto', block: 'start' });
    expect(screen.getByRole('heading', { name: 'Resumo' })).toHaveFocus();
  });

  it('without a target on the page the link keeps its default and moves no focus', async () => {
    render(<DetailShortcuts items={[{ id: 'gone', label: 'Resultado' }]} />);
    const link = screen.getByRole('link', { name: 'Resultado' });

    await userEvent.click(link);

    expect(scrollIntoView).not.toHaveBeenCalled();
    expect(link).toHaveFocus();
  });

  it('renders nothing without parts', () => {
    const { container } = render(<DetailShortcuts items={[]} />);

    expect(container).toBeEmptyDOMElement();
  });

  it('reads no preference where matchMedia does not exist', () => {
    setReducedMotion(null);

    expect(prefersReducedMotion()).toBe(false);
  });

  it('the shortcuts never remove the global focus outline', () => {
    renderBar();

    for (const link of screen.getAllByRole('link')) {
      expect(link.className).not.toMatch(/outline-none/);
    }
  });
});

function renderBot(bot: BotDetailData, extra: Partial<jest.Mocked<GuestApi>> = {}) {
  tokenStore.set('access-token-value');
  render(
    <Providers api={fakeApi({ getBot: jest.fn(async () => bot), ...extra })}>
      <BotDetail timeZone="America/Sao_Paulo" now={() => new Date('2026-10-28T15:00:00Z')} />
    </Providers>,
  );
}

async function shortcutTexts(): Promise<string[]> {
  const nav = await screen.findByRole('navigation', { name: parts.nav });
  return within(nav)
    .getAllByRole('link')
    .map((link) => link.textContent ?? '');
}

describe('BotDetail parts and shortcuts', () => {
  it('a DRAFT without limits: no shortcut to "Limites e uso", every part visible without a click', async () => {
    renderBot(detail({ state: 'DRAFT' }));

    expect(await shortcutTexts()).toEqual([
      parts.summary,
      parts.filters,
      parts.result,
      parts.activity,
    ]);
    for (const name of [parts.summary, parts.filters, parts.result, parts.activity]) {
      expect(screen.getByRole('heading', { level: 2, name })).toBeVisible();
    }
    expect(screen.queryByRole('heading', { level: 2, name: parts.limits })).toBeNull();
    expect(screen.queryByRole('tablist')).toBeNull();
  });

  it('a VALIDATED bot with limits has the five parts', async () => {
    renderBot(detail({ state: 'VALIDATED', limits: LIMITS, limitsVersion: 1 }));

    expect(await shortcutTexts()).toEqual([
      parts.summary,
      parts.filters,
      parts.result,
      parts.limits,
      parts.activity,
    ]);
    expect(screen.getByTestId('bot-limits')).toBeInTheDocument();
    expect(screen.queryByTestId('bot-day-usage')).toBeNull();
  });

  it('an active PAPER bot puts the use of the day in "Limites e uso" and the trades in "Atividade"', async () => {
    renderBot(
      detail({
        state: 'ACTIVE',
        limits: LIMITS,
        limitsVersion: 2,
        activatedAt: '2026-10-28T10:00:00Z',
      }),
    );

    await screen.findByRole('navigation', { name: parts.nav });
    const limits = screen.getByTestId('bot-part-card-limits');
    expect(within(limits).getByTestId('bot-day-usage')).toBeInTheDocument();
    const activity = screen.getByTestId('bot-part-card-activity');
    expect(within(activity).getByTestId('bot-rejections')).toBeInTheDocument();
    expect(within(activity).getByTestId('bot-decisions')).toBeInTheDocument();
  });

  it('a REAL bot without limits: no "Limites e uso" and no PAPER-only block in "Atividade"', async () => {
    renderBot(
      detail({
        botId: BOT_ID,
        market: 'REAL',
        mode: 'REAL',
        state: 'ACTIVE',
        activatedAt: '2026-10-28T10:00:00Z',
      }),
    );

    expect(await shortcutTexts()).toEqual([
      parts.summary,
      parts.filters,
      parts.result,
      parts.activity,
    ]);
    const activity = screen.getByTestId('bot-part-card-activity');
    expect(within(activity).queryByTestId('bot-rejections')).toBeNull();
    expect(within(activity).getByTestId('bot-decisions')).toBeInTheDocument();
  });

  it('the shortcut of a part puts the focus on its h2 by the keyboard', async () => {
    renderBot(detail({ state: 'DRAFT' }));
    const user = userEvent.setup();

    const nav = await screen.findByRole('navigation', { name: parts.nav });
    within(nav).getByRole('link', { name: parts.activity }).focus();
    await user.keyboard('{Enter}');

    expect(screen.getByRole('heading', { level: 2, name: parts.activity })).toHaveFocus();
  });
});
