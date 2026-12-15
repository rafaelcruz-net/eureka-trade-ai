import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { PnlModeBlock } from '@/features/pnl/PnlModeBlock';
import {
  PAPER_BLOCK,
  PAPER_BOT_ID,
  REAL_BLOCK,
  REAL_BLOCK_WITH_UNOWNED,
  REAL_BOT_ID,
} from '@/features/pnl/fixtures';
import { paperLoad, realLoad } from '@/features/pnl/by-mode';

const ZONE = 'America/Sao_Paulo';

/**
 * 261121-paper-real-unico U1, Step 19 (C17; BR5.1 to BR5.5, BR6.1, BR6.2, BR7.1, BR7.2, BR9.1, BR9.2; NFR6.2): one
 * block of one mode, with five distinct states, never a sum of two modes.
 */
describe('PnlModeBlock', () => {
  it('loading shows the title and the badge and never a zero', () => {
    render(
      <PnlModeBlock
        market="PAPER"
        load={{ kind: 'loading' }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    expect(screen.getByRole('heading', { level: 2 })).toHaveTextContent('Simulado, em dólares');
    expect(screen.getByTestId('pnl-block-PAPER-badge')).toHaveTextContent('SIMULADO');
    expect(screen.getByTestId('pnl-block-PAPER-loading')).toHaveTextContent(
      'Calculando o resultado simulado…',
    );
    expect(screen.getByTestId('pnl-block-PAPER')).not.toHaveTextContent('0,00');
  });

  it('the PAPER block shows its total in US$, its parts, its bots and the fixed disclaimer', () => {
    render(
      <PnlModeBlock
        market="PAPER"
        load={{ kind: 'ready', block: PAPER_BLOCK }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    expect(screen.getByTestId('pnl-block-PAPER-total')).toHaveTextContent('+US$ 12,00 (ganho)');
    expect(screen.getByTestId('pnl-block-PAPER-realized')).toHaveTextContent('+US$ 12,40');
    expect(screen.getByTestId('pnl-block-PAPER-fees')).toHaveTextContent('US$ 0,40');
    expect(screen.getByTestId(`pnl-block-PAPER-bot-${PAPER_BOT_ID}`)).toHaveTextContent('Ativo');
    expect(screen.getByTestId('pnl-block-PAPER-disclaimer')).toHaveTextContent(
      'O resultado simulado não garante o resultado real.',
    );
    // 261213-canvas-fidelity U3 (BR5.4): the total is the card "Total do período" (before the line labelled "Total
    // simulado, em dólares"), still announced politely.
    const total = screen.getByTestId('pnl-block-PAPER-total');
    expect(total.closest('[aria-live="polite"]')?.parentElement).toHaveTextContent(
      'Total do período',
    );
    expect(screen.getByTestId('pnl-block-PAPER')).not.toHaveTextContent('SOL');
  });

  it('each bots table scrolls inside its own named, focusable region, never the page (NFR6.1)', () => {
    for (const [market, block] of [
      ['PAPER', PAPER_BLOCK],
      ['REAL', REAL_BLOCK],
    ] as const) {
      const { unmount } = render(
        market === 'PAPER' ? (
          <PnlModeBlock
            market="PAPER"
            load={{ kind: 'ready', block: block as typeof PAPER_BLOCK }}
            onRetry={jest.fn()}
            timeZone={ZONE}
          />
        ) : (
          <PnlModeBlock
            market="REAL"
            load={{ kind: 'ready', block: block as typeof REAL_BLOCK }}
            onRetry={jest.fn()}
            timeZone={ZONE}
          />
        ),
      );
      const table = screen.getByTestId(`pnl-block-${market}-bots`);
      // 261206-frontend-redesign U3: the region is marked by data-slot (the old class name left with legacy.css).
      const region = table.closest('[data-slot="table-scroll"]');
      expect(region).not.toBeNull();
      expect(region).toHaveAttribute('role', 'region');
      expect(region).toHaveAttribute('tabindex', '0');
      // 261213-canvas-fidelity U3 (BR5.4): the PAPER table is "P&L por bot", as in the canvas; the REAL one keeps its name.
      expect(
        screen.getByRole('region', {
          name: market === 'PAPER' ? 'P&L por bot' : /^Bots do modo: /,
        }),
      ).toBe(region);
      unmount();
    }
  });

  it('the REAL block shows SOL and its fees as "Taxas", without the note of the U1 nor a disclaimer (BR10.4)', () => {
    render(
      <PnlModeBlock
        market="REAL"
        load={{ kind: 'ready', block: REAL_BLOCK }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    expect(screen.getByTestId('pnl-block-REAL-total')).toHaveTextContent('+0,0312 SOL (ganho)');
    expect(screen.getByTestId('pnl-block-REAL-realized')).toHaveTextContent(
      '−0,000005 SOL (perda)',
    );
    const block = screen.getByTestId('pnl-block-REAL');
    expect(within(block).getByText('Taxas')).toBeInTheDocument();
    expect(block).not.toHaveTextContent('já incluídas no realizado');
    expect(screen.queryByTestId('pnl-block-REAL-note')).toBeNull();
    expect(block).not.toHaveTextContent('o rateio chega na próxima etapa');
    expect(screen.getByTestId('pnl-block-REAL-fees')).toHaveTextContent('0,00001 SOL');
    expect(screen.getByTestId(`pnl-block-REAL-bot-${REAL_BOT_ID}`)).toHaveTextContent('Pausado');
    expect(screen.queryByTestId('pnl-block-REAL-disclaimer')).toBeNull();
    expect(screen.getByTestId('pnl-block-REAL')).not.toHaveTextContent('US$');
  });

  it('a REAL block with a line "Sem bot" and shares of the U2 writes the totals as they come, with no note', () => {
    render(
      <PnlModeBlock
        market="REAL"
        load={{ kind: 'ready', block: REAL_BLOCK_WITH_UNOWNED }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    expect(screen.getByTestId('pnl-block-REAL-total')).toHaveTextContent('+0,056199 SOL (ganho)');
    expect(screen.getByTestId('pnl-block-REAL-realized')).toHaveTextContent('+0,024995 SOL');
    expect(screen.getByTestId('pnl-block-REAL-fees')).toHaveTextContent('0,000011 SOL');
    expect(screen.queryByTestId('pnl-block-REAL-note')).toBeNull();
    expect(screen.getByTestId('pnl-block-REAL')).not.toHaveTextContent('US$');
  });

  it('an unknown unrealized makes the total unknown, never zero, with the partial notice', () => {
    render(
      <PnlModeBlock
        market="REAL"
        load={{
          kind: 'ready',
          block: {
            ...REAL_BLOCK,
            totalLamports: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' },
            unrealizedLamports: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' },
          },
        }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    expect(screen.getByTestId('pnl-block-REAL-total')).toHaveTextContent(
      'desconhecido (depende do não realizado)',
    );
    expect(screen.getByTestId('pnl-block-REAL-unrealized')).toHaveTextContent(
      'desconhecido (sem preço)',
    );
    expect(screen.getByTestId('pnl-block-REAL-partial')).toHaveTextContent('Dado parcial');
    expect(screen.getByTestId('pnl-block-REAL-realized')).toHaveTextContent('SOL');
  });

  // 261210-restyle-v2 U2 (BR4.1, BR1.3): every unknown of the block is the neutral badge with the same test id,
  // data-status and text, wrapping at 360 px.
  it('shows the unknown total and unrealized of the REAL block in neutral badges with data-status UNKNOWN', () => {
    render(
      <PnlModeBlock
        market="REAL"
        load={{
          kind: 'ready',
          block: {
            ...REAL_BLOCK,
            totalLamports: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' },
            unrealizedLamports: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' },
          },
        }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    for (const testId of ['pnl-block-REAL-total', 'pnl-block-REAL-unrealized']) {
      const value = screen.getByTestId(testId);
      expect(value).toHaveAttribute('data-slot', 'badge');
      expect(value).toHaveAttribute('data-status', 'UNKNOWN');
      expect(value).toHaveClass(
        'bg-badge-neutral-bg',
        'whitespace-normal',
        '[overflow-wrap:anywhere]',
      );
      expect(value).not.toHaveClass('italic');
    }
    expect(screen.getByTestId('pnl-block-REAL-unrealized').textContent).toBe(
      'desconhecido (sem preço)',
    );
  });

  it('shows the unknown unrealized of the PAPER block in the neutral badge, never zero', () => {
    render(
      <PnlModeBlock
        market="PAPER"
        load={{
          kind: 'ready',
          block: {
            ...PAPER_BLOCK,
            total: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' },
            unrealized: { status: 'UNKNOWN', reason: 'PRICE_UNKNOWN' },
          } as never,
        }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    const total = screen.getByTestId('pnl-block-PAPER-total');
    expect(total).toHaveAttribute('data-slot', 'badge');
    expect(total).toHaveAttribute('data-status', 'UNKNOWN');
    expect(total).toHaveTextContent('desconhecido (depende do não realizado)');
    const unrealized = screen.getByTestId('pnl-block-PAPER-unrealized');
    expect(unrealized).toHaveClass('bg-badge-neutral-bg');
    expect(unrealized.textContent).not.toMatch(/\b0[,.]00\b/);
  });

  // 261210-restyle-v2 U2 (BR3.1, BR3.3): each mode is its own card with its own badge; the disclaimer only in PAPER.
  it('each full block is a card of its own mode, with the disclaimer only in the PAPER card', () => {
    render(
      <>
        <PnlModeBlock market="PAPER" load={paperLoad(PAPER_BLOCK)} onRetry={jest.fn()} />
        <PnlModeBlock market="REAL" load={realLoad(REAL_BLOCK)} onRetry={jest.fn()} />
      </>,
    );

    const paper = screen.getByTestId('pnl-block-PAPER');
    const real = screen.getByTestId('pnl-block-REAL');
    for (const block of [paper, real]) {
      expect(block).toHaveClass('rounded-lg', 'border', 'bg-card');
    }
    expect(within(paper).getByTestId('pnl-block-PAPER-badge')).toHaveClass('bg-badge-paper-bg');
    expect(within(paper).getByTestId('pnl-block-PAPER-disclaimer')).toBeInTheDocument();
    expect(within(real).queryByTestId(/disclaimer/)).toBeNull();
    expect(paper).not.toContainElement(real);
  });

  it('an empty block says so: PAPER offers a simulated bot, REAL the bot wallet, and PAPER hides the disclaimer', () => {
    render(
      <>
        <PnlModeBlock
          market="PAPER"
          load={{ kind: 'ready', block: { ...PAPER_BLOCK, empty: true } }}
          onRetry={jest.fn()}
        />
        <PnlModeBlock
          market="REAL"
          load={{ kind: 'ready', block: { ...REAL_BLOCK, empty: true } }}
          onRetry={jest.fn()}
        />
      </>,
    );

    expect(screen.getByTestId('pnl-block-PAPER-empty')).toHaveTextContent(
      'Nenhuma operação simulada neste período.',
    );
    expect(screen.getByTestId('pnl-block-REAL-empty')).toHaveTextContent('Sem bots reais.');
    expect(screen.queryByTestId('pnl-block-PAPER-disclaimer')).toBeNull();
    expect(screen.queryByTestId('pnl-block-REAL-note')).toBeNull();
  });

  it('an UNAVAILABLE block is an error with the code and a retry operable by keyboard', async () => {
    const onRetry = jest.fn();
    render(
      <PnlModeBlock
        market="REAL"
        load={realLoad({
          status: 'UNAVAILABLE',
          market: 'REAL',
          currency: 'SOL',
          code: 'SERVICE_UNAVAILABLE',
          correlationId: 'corr-42',
        })}
        onRetry={onRetry}
      />,
    );

    expect(screen.getByTestId('pnl-block-REAL-error')).toHaveTextContent(
      'Não foi possível carregar o resultado real.',
    );
    expect(screen.getByTestId('pnl-block-REAL-code')).toHaveTextContent('corr-42');
    screen.getByTestId('pnl-block-REAL-retry').focus();
    await userEvent.keyboard('{Enter}');
    expect(onRetry).toHaveBeenCalledTimes(1);
  });

  it('turns an available result into a ready load and keeps the heading focusable on request', () => {
    expect(paperLoad(PAPER_BLOCK)).toEqual({ kind: 'ready', block: PAPER_BLOCK });
    render(
      <PnlModeBlock
        market="PAPER"
        load={paperLoad(PAPER_BLOCK)}
        onRetry={jest.fn()}
        focusHeading
      />,
    );

    // 261213-canvas-fidelity U3 (BR5.4): the block now has the h2 "P&L por bot" too; the heading of the block is focused.
    expect(screen.getByRole('heading', { level: 2, name: /Simulado, em dólares/ })).toHaveFocus();
  });

  it('no text promises a profit (BR6.2)', () => {
    render(
      <>
        <PnlModeBlock
          market="PAPER"
          load={{ kind: 'ready', block: PAPER_BLOCK }}
          onRetry={jest.fn()}
        />
        <PnlModeBlock
          market="REAL"
          load={{ kind: 'ready', block: REAL_BLOCK }}
          onRetry={jest.fn()}
        />
      </>,
    );

    expect(document.body).not.toHaveTextContent(/lucro garantido|ganho garantido|garantimos/i);
  });
});

function cardLabels(market: 'PAPER' | 'REAL'): string[] {
  return Array.from(
    screen
      .getByTestId(`pnl-block-${market}-cards`)
      .querySelectorAll(':scope > div > span:first-child'),
  ).map((label) => label.textContent ?? '');
}

/**
 * 261213-canvas-fidelity U3 (BR5.4 to BR5.7; Q8, Q17, Q20; deviations 26, 31 and 33; WebPnl): the cards of each
 * block and the table "P&L por bot" of the PAPER, never a sum of the modes.
 */
describe('PnlModeBlock in the layout of the canvas', () => {
  it('the PAPER block has the four cards, with "Taxas" in US$', () => {
    render(
      <PnlModeBlock
        market="PAPER"
        load={{ kind: 'ready', block: PAPER_BLOCK }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    expect(cardLabels('PAPER')).toEqual([
      'Realizado',
      'Não realizado',
      'Total do período',
      'Taxas',
    ]);
    const fees = screen.getByTestId('pnl-block-PAPER-fees');
    expect(
      within(screen.getByTestId('pnl-block-PAPER-cards')).getByText('Taxas'),
    ).toBeInTheDocument();
    expect(fees).toHaveTextContent('US$ 0,40');
    expect(fees).not.toHaveTextContent('SOL');
  });

  it.each([
    ['missing', undefined],
    ['invalid', '1,5'],
  ])('a %s fee is "desconhecido" in the card "Taxas", never zero', (_case, fees) => {
    render(
      <PnlModeBlock
        market="PAPER"
        load={{ kind: 'ready', block: { ...PAPER_BLOCK, fees: fees as never } }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    const card = screen.getByTestId('pnl-block-PAPER-fees');
    expect(card).toHaveTextContent('desconhecido');
    expect(card).toHaveAttribute('data-status', 'UNKNOWN');
    expect(card).not.toHaveTextContent('US$ 0');
  });

  it('the REAL block has three cards and keeps its line of fees, negative, in SOL; no "Taxas" card', () => {
    render(
      <PnlModeBlock
        market="REAL"
        load={{ kind: 'ready', block: REAL_BLOCK }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    expect(cardLabels('REAL')).toEqual(['Realizado', 'Não realizado', 'Total do período']);
    const fees = screen.getByTestId('pnl-block-REAL-fees');
    expect(screen.getByTestId('pnl-block-REAL-cards')).not.toContainElement(fees);
    expect(fees).toHaveTextContent('SOL');
    expect(screen.getByTestId('pnl-block-REAL')).not.toHaveTextContent('US$');
  });

  it('the table "P&L por bot" has Bot, Realizado, Não realizado and Total, the state in text in the cell Bot', () => {
    render(
      <PnlModeBlock
        market="PAPER"
        load={{ kind: 'ready', block: PAPER_BLOCK }}
        onRetry={jest.fn()}
        timeZone={ZONE}
      />,
    );

    const table = screen.getByTestId('pnl-block-PAPER-bots');
    expect(
      within(table)
        .getAllByRole('columnheader')
        .map((cell) => cell.textContent),
    ).toEqual(['Bot', 'Realizado', 'Não realizado', 'Total']);
    const row = screen.getByTestId(`pnl-block-PAPER-bot-${PAPER_BOT_ID}`);
    expect(within(row).getByRole('rowheader')).toHaveTextContent('Simulado AAtivo');
    expect(screen.getByRole('heading', { level: 2, name: 'P&L por bot' })).toBeInTheDocument();
    expect(screen.getByText('Simulado: não é dinheiro real.')).toBeInTheDocument();
  });

  it('no block sums the modes and none carries a style attribute', () => {
    const { container } = render(
      <>
        <PnlModeBlock
          market="PAPER"
          load={{ kind: 'ready', block: PAPER_BLOCK }}
          onRetry={jest.fn()}
          timeZone={ZONE}
        />
        <PnlModeBlock
          market="REAL"
          load={{ kind: 'ready', block: REAL_BLOCK }}
          onRetry={jest.fn()}
          timeZone={ZONE}
        />
      </>,
    );

    expect(screen.getByTestId('pnl-block-PAPER')).not.toHaveTextContent('SOL');
    expect(screen.getByTestId('pnl-block-REAL')).not.toHaveTextContent('US$');
    expect(container).not.toHaveTextContent(/total geral/i);
    expect(container.querySelector('[style]')).toBeNull();
  });
});
