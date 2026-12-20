import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { PriceHistoryWindow, TokenPriceHistory } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { AssessmentPanel } from '@/features/scanner/AssessmentPanel';
import { assessment, MINT_A, row } from '@/features/scanner/fixtures';
import { TokenDetailPriceChart } from '@/features/scanner/TokenDetailPriceChart';
import { TokenPriceSummary } from '@/features/scanner/TokenPriceSummary';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
}));

const text = messages.scanner.priceChart;

/**
 * 261211-canvas-charts U3, Step 14 (BR5.1 to BR5.8; AC3.1.1, AC3.1.5, AC3.2.3): the top, the price chart and the panel
 * of the token detail.
 */
function known(window: PriceHistoryWindow, count: number): TokenPriceHistory {
  return {
    window,
    bucket: window === '1D' ? 'PT1H' : 'PT5M',
    direction: 'UP',
    firstPointAt: '2026-12-13T10:05:00Z',
    points: Array.from({ length: count }, (_, index) => ({
      at: new Date(Date.parse('2026-12-13T10:05:00Z') + index * 300_000).toISOString(),
      value: { status: 'KNOWN' as const, price: `1.${index}` },
    })),
  };
}

function renderChart(getTokenPriceHistory: jest.Mock) {
  const onUnauthenticated = jest.fn();
  render(
    <Providers api={fakeApi({ getTokenPriceHistory })}>
      <TokenDetailPriceChart
        chain="solana"
        mint={MINT_A}
        symbol="PEPE"
        timeZone="UTC"
        onUnauthenticated={onUnauthenticated}
      />
    </Providers>,
  );
  return { onUnauthenticated };
}

describe('TokenPriceSummary', () => {
  it('shows the price and the 24 h change of the line already loaded', () => {
    render(
      <TokenPriceSummary
        row={row(MINT_A, {
          change24h: {
            status: 'KNOWN',
            ratio: '0.05',
            referenceObservedAt: '2026-12-12T12:00:00Z',
          },
        })}
      />,
    );

    expect(screen.getByTestId('token-price-summary')).toHaveAttribute('data-status', 'KNOWN');
    expect(screen.getByTestId('token-price-summary-price')).toHaveAttribute('data-status', 'KNOWN');
    // 261213-canvas-fidelity U1 (BR3.3): the negation follows the screen text, "desconhecido".
    expect(screen.getByTestId('token-price-summary-price')).not.toHaveTextContent('desconhecido');
    expect(screen.getByTestId('token-price-summary-change')).toHaveAttribute(
      'data-status',
      'KNOWN',
    );
    // 261216-web-canvas-fidelity U2 (BR2.12; board Scanner; adjusted test): one decimal, the arrow as the sign, and
    // the price with "US$".
    expect(screen.getByTestId('token-price-summary-change')).toHaveTextContent('▲ 5,0%');
    expect(screen.getByTestId('token-price-summary-price')).toHaveTextContent(/^US\$ /);
  });

  it('shows the neutral badge of the unknown when the token left the list or its price is unknown', () => {
    const { rerender } = render(<TokenPriceSummary />);
    expect(screen.getByTestId('token-price-summary')).toHaveAttribute('data-status', 'UNKNOWN');
    // 261213-canvas-fidelity U1 (BR3.3): the screen text of a missing value is "desconhecido".
    expect(screen.getByTestId('token-price-summary-price')).toHaveTextContent('desconhecido');
    expect(screen.getByTestId('token-price-summary-change')).toHaveTextContent('desconhecido');

    rerender(
      <TokenPriceSummary
        row={row(MINT_A, { price: { status: 'UNKNOWN', reason: 'NOT_PROVIDED' } })}
      />,
    );
    expect(screen.getByTestId('token-price-summary-price')).toHaveAttribute(
      'data-status',
      'UNKNOWN',
    );
    expect(screen.getByTestId('token-price-summary-price')).not.toHaveTextContent('0');
  });
});

describe('TokenDetailPriceChart', () => {
  it('opens in 1h, in the group "Intervalo" with 1h, 4h and 1D and aria-pressed only on the chosen one', async () => {
    const getTokenPriceHistory = jest.fn(async (request: { window: PriceHistoryWindow }) =>
      known(request.window, request.window === '1h' ? 12 : request.window === '4h' ? 48 : 24),
    );
    renderChart(getTokenPriceHistory);

    const group = screen.getByRole('group', { name: text.group });
    const buttons = within(group).getAllByRole('button');
    expect(buttons.map((button) => button.textContent)).toEqual(['1h', '4h', '1D']);
    expect(within(group).getByRole('button', { name: '1h' })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    expect(screen.getByTestId('token-price-chart')).toHaveAttribute('data-window', '1h');
    expect(screen.getByText(text.loading)).toBeInTheDocument();
    expect(
      await screen.findByRole('img', { name: 'Gráfico de preço de PEPE, 1 hora, em alta' }),
    ).toBeInTheDocument();

    await userEvent.click(within(group).getByRole('button', { name: '1D' }));

    expect(within(group).getByRole('button', { name: '1D' })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    expect(within(group).getByRole('button', { name: '1h' })).toHaveAttribute(
      'aria-pressed',
      'false',
    );
    expect(screen.getByTestId('token-price-chart')).toHaveAttribute('data-window', '1D');
    expect(await screen.findByRole('img', { name: /1 dia/ })).toBeInTheDocument();
    expect(getTokenPriceHistory).toHaveBeenLastCalledWith(
      { chain: 'solana', mint: MINT_A, window: '1D' },
      expect.anything(),
    );
  });

  it('keeps the failure inside the chart, with the error badge and a retry of only the chart', async () => {
    const getTokenPriceHistory = jest
      .fn()
      .mockImplementationOnce(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      })
      .mockImplementationOnce(async () => known('1h', 12));
    renderChart(getTokenPriceHistory);

    const failure = await screen.findByTestId('token-price-chart-error');
    expect(failure).toHaveAttribute('role', 'alert');
    expect(failure).toHaveTextContent(text.error);
    await userEvent.click(screen.getByRole('button', { name: text.retry }));

    expect(await screen.findByRole('img', { name: /PEPE/ })).toBeInTheDocument();
    expect(getTokenPriceHistory).toHaveBeenCalledTimes(2);
  });

  it('shows the empty sentence of the window with the buttons visible for a token without a record', async () => {
    const getTokenPriceHistory = jest.fn(async () => {
      throw new ApiError(404, 'TOKEN_NOT_FOUND');
    });
    renderChart(getTokenPriceHistory);

    expect(await screen.findByText(text.empty['1h'])).toBeInTheDocument();
    expect(screen.getByTestId('line-chart')).toHaveAttribute('data-state', 'empty');
    expect(screen.queryByTestId('token-price-chart-error')).not.toBeInTheDocument();
    expect(screen.getByRole('group', { name: text.group })).toBeInTheDocument();
  });

  it('shows the legend of the gap and the badge with "histórico desde" in the partial, never a style', async () => {
    const gap = known('1h', 12);
    gap.points[5] = { at: gap.points[5]!.at, value: { status: 'UNKNOWN', reason: 'NO_SAMPLE' } };
    const getTokenPriceHistory = jest.fn(async () => gap);
    const { container } = render(
      <Providers api={fakeApi({ getTokenPriceHistory })}>
        <TokenDetailPriceChart
          chain="solana"
          mint={MINT_A}
          symbol="PEPE"
          timeZone="UTC"
          onUnauthenticated={jest.fn()}
        />
      </Providers>,
    );

    // Manual validation of the founder (2026-12-20): no legend nor badge over the chart, the name still says it.
    expect(await screen.findByRole('img', { name: /com intervalos sem dado/ })).toBeInTheDocument();
    expect(screen.queryByTestId('token-price-chart-gap-legend')).toBeNull();
    expect(screen.getByTestId('token-price-chart')).not.toHaveTextContent(
      text.gapLegend['1h'] as string,
    );
    expect(screen.getByTestId('token-price-chart')).not.toHaveTextContent('desconhecido');
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
    expect(container.querySelectorAll('svg [tabindex], svg button, svg a')).toHaveLength(0);
  });

  it('hands a 401 to the screen', async () => {
    const getTokenPriceHistory = jest.fn(async () => {
      throw new ApiError(401, 'UNAUTHENTICATED');
    });
    const { onUnauthenticated } = renderChart(getTokenPriceHistory);

    await waitFor(() => expect(onUnauthenticated).toHaveBeenCalledTimes(1));
  });
});

describe('the token detail panel', () => {
  function renderPanel(getTokenPriceHistory: jest.Mock, onClose = jest.fn()) {
    render(
      <Providers
        api={fakeApi({ getTokenPriceHistory, getAssessment: jest.fn(async () => assessment()) })}
      >
        <AssessmentPanel
          token={{ chain: 'solana', mint: MINT_A, symbol: 'PEPE' }}
          timeZone="UTC"
          row={row(MINT_A)}
          onClose={onClose}
          onUnauthenticated={jest.fn()}
        />
      </Providers>,
    );
    return { onClose };
  }

  // 261216-web-canvas-fidelity U2 (BR2.10; board Scanner; adjusted test): the block of the assessment left the detail;
  // the order of the board is the top, the chart with the interval below it, then the four fields.
  it('shows the top before the chart and the chart before the fields, with the interval below the chart', async () => {
    renderPanel(jest.fn(async () => known('1h', 12)));

    const summary = screen.getByTestId('token-price-summary');
    const chart = screen.getByTestId('token-price-chart');
    const fields = await screen.findByTestId('assessment-fields');
    expect(summary.compareDocumentPosition(chart) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(chart.compareDocumentPosition(fields) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(chart.closest('[aria-live]')).toBeNull();
    const group = within(chart).getByRole('group', { name: text.group });
    expect(chart.lastElementChild).toBe(group);
    expect(
      within(group)
        .getAllByRole('button')
        .map((button) => button.textContent),
    ).toEqual(['1h', '4h', '1D']);
  });

  it('keeps the assessment on screen when the chart fails', async () => {
    renderPanel(
      jest.fn(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }),
    );

    expect(await screen.findByTestId('token-price-chart-error')).toBeInTheDocument();
    expect(await screen.findByTestId('assessment-detail')).toBeInTheDocument();
    expect(screen.getByTestId('token-price-summary')).toBeInTheDocument();
  });

  it('closes with Esc even with the focus on a button of "Intervalo"', async () => {
    const { onClose } = renderPanel(jest.fn(async () => known('1h', 12)));
    const button = within(screen.getByRole('group', { name: text.group })).getByRole('button', {
      name: '4h',
    });

    button.focus();
    await userEvent.keyboard('{Escape}');

    expect(onClose).toHaveBeenCalledTimes(1);
  });
});
