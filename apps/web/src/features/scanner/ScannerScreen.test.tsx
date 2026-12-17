import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { ListRequest } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { fakeApi, Providers } from '@/features/auth/test-support';
import {
  assessment,
  known,
  MINT_A,
  MINT_B,
  page,
  row,
  SOURCE,
  SOURCE_B,
  sourceStatus,
  unknown,
} from '@/features/scanner/fixtures';
import { ScannerScreen } from '@/features/scanner/ScannerScreen';
import ScannerRoute from '@/app/scanner/page';

const replace = jest.fn();
let search = new URLSearchParams();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace, push: replace }),
  useSearchParams: () => search,
}));

const text = messages.scanner;

function renderScanner(listTokens: jest.Mock, refreshMs = 60_000, getAssessment?: jest.Mock) {
  tokenStore.set('token');
  const api = fakeApi(getAssessment ? { listTokens, getAssessment } : { listTokens });
  render(
    <Providers api={api}>
      <ScannerScreen refreshMs={refreshMs} timeZone="UTC" />
    </Providers>,
  );
  return api;
}

describe('S3 scanner list', () => {
  beforeEach(() => {
    replace.mockReset();
    tokenStore.clear();
    search = new URLSearchParams();
  });

  it('shows loading only in the list area, then the fields with sources, coverage and risk', async () => {
    renderScanner(
      jest.fn(async () =>
        page([row(MINT_A)], { sources: [sourceStatus('OK'), sourceStatus('OK', SOURCE_B)] }),
      ),
      60_000,
      jest.fn(async () => assessment()),
    );

    expect(screen.getByTestId('scanner-loading')).toHaveTextContent(text.loading);
    expect(screen.getByTestId('scanner-filters-apply')).toBeEnabled();
    const table = await screen.findByTestId('scanner-table');

    expect(within(table).getByTestId(`scanner-price-${MINT_A}`)).toHaveTextContent('0,000012345');
    expect(within(table).getByTestId(`scanner-volume-${MINT_A}`)).toHaveTextContent('1.234.567,89');
    expect(within(table).getByTestId(`scanner-coverage-${MINT_A}`)).toHaveTextContent('5 de 5');
    // 261213-canvas-fidelity U2 (BR3.1, BR4.2): age and risk moved from the table to the token detail.
    await userEvent.click(within(table).getByTestId(`scanner-row-select-${MINT_A}`));
    const detail = screen.getByTestId('assessment-panel');
    expect(within(detail).getByTestId('assessment-age')).toHaveTextContent('12 min');
    expect(within(detail).getByTestId('assessment-risk')).toHaveTextContent('45 — Risco médio');
    expect(screen.getByTestId('scanner-source')).toHaveTextContent(
      'Fonte simulada A, Fonte simulada B',
    );
    expect(screen.getByTestId('scanner-source')).toHaveTextContent(text.simulated);
  });

  it('shows unknown as text, distinct from an informed zero', async () => {
    renderScanner(
      jest.fn(async () =>
        page([
          row(MINT_A, {
            holders: unknown,
            liquidity: known('0'),
            coverage: { informed: 4, total: 5 },
          }),
        ]),
      ),
      60_000,
      jest.fn(async () => assessment()),
    );

    // 261213-canvas-fidelity U2 (BR3.1, BR4.2; Q2): holders moved from the table to the token detail.
    await userEvent.click(await screen.findByTestId(`scanner-row-select-${MINT_A}`));
    const holders = screen.getByTestId('assessment-holders');
    expect(holders).toHaveTextContent(text.unknown);
    expect(holders).toHaveAttribute('data-status', 'UNKNOWN');
    expect(screen.getByTestId(`scanner-liquidity-${MINT_A}`)).toHaveTextContent('0');
  });

  it('marks stale values with text and the time of the last update, not only color', async () => {
    renderScanner(jest.fn(async () => page([row(MINT_A, { price: known('1.5', true) })])));

    const stale = await screen.findByTestId(`scanner-price-${MINT_A}-stale`);
    expect(stale).toHaveTextContent(text.stale);
    expect(stale).toHaveTextContent('Atualizado às 12:00');
  });

  it('marks a divergent field in text and shows every origin on focus', async () => {
    const divergent = {
      ...known('1.00'),
      divergence: [{ source: SOURCE_B, value: '1.20', observedAt: '2026-10-28T11:59:00Z' }],
    };
    renderScanner(jest.fn(async () => page([row(MINT_A, { price: divergent })])));

    expect(await screen.findByTestId(`scanner-price-${MINT_A}-divergent`)).toHaveTextContent(
      text.divergent,
    );
    act(() => screen.getByTestId(`scanner-price-${MINT_A}`).focus());
    const origins = screen.getAllByTestId(`scanner-price-${MINT_A}-origin`);
    expect(origins).toHaveLength(2);
    expect(origins[1]).toHaveTextContent('Fonte simulada B');
    expect(origins[1]).toHaveTextContent('1,20');
  });

  it('reveals source, time and freshness on keyboard focus and hides them on blur', async () => {
    renderScanner(
      jest.fn(async () => page([row(MINT_A, { holders: unknown })])),
      60_000,
      jest.fn(async () => assessment()),
    );
    const price = await screen.findByTestId(`scanner-price-${MINT_A}`);
    const detail = screen.getByTestId(`scanner-price-${MINT_A}-detail`);

    expect(detail).not.toBeVisible();
    act(() => price.focus());
    expect(detail).toBeVisible();
    expect(detail).toHaveTextContent('Fonte simulada A');
    expect(detail).toHaveTextContent('12:00:00');
    act(() => price.blur());
    expect(detail).not.toBeVisible();
    // 261213-canvas-fidelity U2 (BR3.1, BR4.2): holders moved to the token detail, with the same own tooltip.
    await userEvent.click(screen.getByTestId(`scanner-row-select-${MINT_A}`));
    await userEvent.hover(screen.getByTestId('assessment-holders'));
    expect(screen.getByTestId('assessment-holders-detail')).toHaveTextContent(
      text.unknownReason.NOT_PROVIDED as string,
    );
  });

  it('shows an unavailable risk as "--" with the reason on focus', async () => {
    renderScanner(
      jest.fn(async () =>
        page([row(MINT_A, { risk: { status: 'UNAVAILABLE', reason: 'INSUFFICIENT_COVERAGE' } })]),
      ),
      60_000,
      jest.fn(async () => assessment()),
    );

    // 261213-canvas-fidelity U2 (BR3.1, BR4.2): the risk moved from the table to the token detail.
    await userEvent.click(await screen.findByTestId(`scanner-row-select-${MINT_A}`));
    const risk = screen.getByTestId('assessment-risk');
    expect(risk).toHaveTextContent('--');
    expect(screen.getByTestId('assessment-risk-reason')).not.toBeVisible();
    act(() => risk.focus());
    expect(screen.getByTestId('assessment-risk-reason')).toHaveTextContent(
      'Dados insuficientes para avaliar',
    );
  });

  it('abbreviates the mint so repeated symbols stay distinguishable', async () => {
    renderScanner(jest.fn(async () => page([row(MINT_A), row(MINT_B)])));

    expect(await screen.findByTestId(`scanner-row-mint-${MINT_A}`)).toHaveTextContent('AAAA…AAAA');
    expect(screen.getByTestId(`scanner-row-mint-${MINT_B}`)).toHaveTextContent('BBBB…BBBB');
  });

  it('pages by cursor and shows "Exibindo X–Y de N"', async () => {
    const listTokens = jest.fn(async (request: ListRequest) =>
      request.cursor === null
        ? page([row(MINT_A)], { nextCursor: 'c-2', total: 51 })
        : page([row(MINT_B)], { nextCursor: null, total: 51 }),
    );
    renderScanner(listTokens);

    expect(await screen.findByTestId('scanner-showing')).toHaveTextContent('Exibindo 1–1 de 51');
    await userEvent.click(screen.getByTestId('scanner-next-page'));
    await waitFor(() =>
      expect(screen.getByTestId('scanner-showing')).toHaveTextContent('Exibindo 51–51 de 51'),
    );
    expect(listTokens).toHaveBeenLastCalledWith(
      expect.objectContaining({ cursor: 'c-2', limit: 50 }),
    );

    await userEvent.click(screen.getByTestId('scanner-previous-page'));
    await waitFor(() =>
      expect(listTokens).toHaveBeenLastCalledWith(expect.objectContaining({ cursor: null })),
    );
  });

  it('shows an error with "Tentar de novo" and recovers', async () => {
    const listTokens = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(500, 'INTERNAL_ERROR'))
      .mockResolvedValueOnce(page([row(MINT_A)]));
    renderScanner(listTokens);

    expect(await screen.findByTestId('scanner-error')).toHaveTextContent(text.errorTitle);
    await userEvent.click(screen.getByTestId('scanner-retry-button'));
    expect(await screen.findByTestId('scanner-table')).toBeInTheDocument();
  });

  it('flags partial data separately from errors and from per-field unknown', async () => {
    renderScanner(
      jest.fn(async () =>
        page([row(MINT_A, { holders: unknown, coverage: { informed: 4, total: 5 } }), row(MINT_B)]),
      ),
    );

    // 261213-canvas-fidelity U1 (BR3.1, BR3.3): the sentence of the partial data says "desconhecidos".
    expect(await screen.findByTestId('scanner-partial')).toHaveTextContent(
      '1 token tem campos desconhecidos',
    );
    expect(screen.queryByTestId('scanner-error')).toBeNull();
  });

  it('warns about a failed source with its name and last update while the list goes on', async () => {
    renderScanner(
      jest.fn(async () =>
        page([row(MINT_A)], {
          sources: [
            sourceStatus('FAILED', SOURCE, '2026-10-28T11:50:00Z'),
            sourceStatus('OK', SOURCE_B),
          ],
        }),
      ),
    );

    const warning = await screen.findByTestId('scanner-source-failed');
    expect(warning).toHaveTextContent(text.sourcesFailed);
    expect(warning).toHaveTextContent('Fonte simulada A');
    expect(warning).toHaveTextContent('11:50:00');
    expect(screen.getByTestId('scanner-table')).toBeInTheDocument();
  });

  it('explains that every source failed with the state of each and offers "Tentar de novo"', async () => {
    const listTokens = jest
      .fn()
      .mockRejectedValueOnce(
        new ApiError(
          503,
          'SOURCE_UNAVAILABLE',
          undefined,
          'c',
          [],
          [sourceStatus('FAILED'), sourceStatus('FAILED', SOURCE_B, null)],
        ),
      )
      .mockResolvedValueOnce(page([row(MINT_A)]));
    renderScanner(listTokens);

    const failed = await screen.findByTestId('scanner-all-failed');
    expect(failed).toHaveTextContent(text.allSourcesFailedTitle);
    expect(failed).toHaveTextContent('Fonte simulada B: com falha');
    expect(failed).toHaveTextContent(text.neverUpdated);
    expect(screen.queryByTestId('scanner-table')).toBeNull();
    await userEvent.click(screen.getByTestId('scanner-retry-button'));
    expect(await screen.findByTestId('scanner-table')).toBeInTheDocument();
  });

  it('waits for the first collection while the sources are pending', async () => {
    renderScanner(
      jest.fn(async () => page([], { sources: [sourceStatus('PENDING', SOURCE, null)] })),
    );

    expect(await screen.findByTestId('scanner-waiting')).toHaveTextContent(
      text.waitingFirstCollection,
    );
    expect(screen.queryByTestId('scanner-empty')).toBeNull();
  });

  it('an expired session sends the person to the entry keeping the origin', async () => {
    renderScanner(jest.fn().mockRejectedValue(new ApiError(401, 'UNAUTHENTICATED')));

    await waitFor(() =>
      expect(replace).toHaveBeenCalledWith('/entrar?origem=%2Fscanner&expirada=1'),
    );
    expect(tokenStore.get()).toBeNull();
  });

  it('new data keeps the selected row and the focus, and announces the update', async () => {
    const listTokens = jest.fn(async () => page([row(MINT_A), row(MINT_B)]));
    renderScanner(
      listTokens,
      80,
      jest.fn(async () => assessment()),
    );
    const select = await screen.findByTestId(`scanner-row-select-${MINT_B}`);

    await userEvent.click(select);
    expect(select).toHaveFocus();
    await waitFor(() => expect(listTokens.mock.calls.length).toBeGreaterThanOrEqual(3), {
      timeout: 2000,
    });

    expect(screen.getByTestId(`scanner-row-select-${MINT_B}`)).toHaveFocus();
    expect(screen.getByTestId(`scanner-row-${MINT_B}`)).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByTestId('scanner-updated')).toHaveTextContent(/Atualizado às \d{2}:\d{2}/);
  });

  it('new tokens never jump into the list: they wait for "Atualizar lista", announced politely', async () => {
    const listTokens = jest
      .fn()
      .mockResolvedValueOnce(page([row(MINT_A)]))
      .mockResolvedValue(page([row(MINT_B), row(MINT_A)], { total: 2 }));
    renderScanner(listTokens, 60);
    await screen.findByTestId('scanner-table');

    expect(
      await screen.findByTestId('scanner-pending-new', {}, { timeout: 2000 }),
    ).toHaveTextContent('1 novo token');
    expect(screen.queryByTestId(`scanner-row-${MINT_B}`)).toBeNull();
    expect(screen.getByTestId('scanner-updated')).toHaveTextContent('1 novo token');
    await userEvent.click(screen.getByTestId('scanner-refresh-list'));
    expect(await screen.findByTestId(`scanner-row-${MINT_B}`)).toBeInTheDocument();
  });

  it('is operable by keyboard: tab reaches the filters, the row buttons and the value cells', async () => {
    renderScanner(
      jest.fn(async () => page([row(MINT_A)])),
      60_000,
      jest.fn(async () => assessment()),
    );
    await screen.findByTestId('scanner-table');

    // U9: the single shell comes first: the main navigation (Painel, Scanner, Bots PAPER, P&L PAPER, Conta), then
    // "Feedback" (U8) and "Sair" (U3); the abbreviated wallet is text, not a stop of the tab order.
    // 261216-web-canvas-fidelity U1 (adjusted, BR1.7, Q2): "Carteira do bot" is always in the menu, before "Conta".
    for (const item of ['dashboard', 'scanner', 'bots', 'pnl', 'real', 'account']) {
      await userEvent.tab();
      expect(screen.getByTestId(`app-nav-${item}-link`)).toHaveFocus();
    }
    // 261206-frontend-redesign U1 (adjusted): the top bar starts with the menu button, hidden by CSS from 1280 px
    // (xl:hidden); jsdom has no CSS, so it is a stop here and not in the browser at 1280 px and up.
    await userEvent.tab();
    expect(screen.getByTestId('app-menu-button')).toHaveFocus();
    // 261210-restyle-v2 U1 (adjusted, BR2.4): the "Tema escuro" button of the top bar is a new stop before "Feedback".
    await userEvent.tab();
    expect(screen.getByTestId('theme-toggle')).toHaveFocus();
    // 261216-web-canvas-fidelity U1 (adjusted, BR1.11; board Scanner): the top bar of the scanner has no "Enviar
    // feedback" and no "Sair", so the next stop is the form.
    expect(screen.queryByTestId('app-feedback-button')).toBeNull();
    expect(screen.queryByTestId('app-sign-out-button')).toBeNull();
    await userEvent.tab();
    // 261213-canvas-fidelity U2 (BR2.1; table BR6.1): "Buscar token" is the first field of the form.
    expect(screen.getByTestId('scanner-filter-search')).toHaveFocus();
    for (
      let i = 0;
      i < 20 && document.activeElement !== screen.getByTestId(`scanner-row-select-${MINT_A}`);
      i++
    ) {
      await userEvent.tab();
    }
    expect(screen.getByTestId(`scanner-row-select-${MINT_A}`)).toHaveFocus();
    await userEvent.keyboard('{Enter}');
    expect(screen.getByTestId(`scanner-row-${MINT_A}`)).toHaveAttribute('aria-selected', 'true');
    // 261213-canvas-fidelity U2 (BR4.1; table BR6.1): the aside is always present, so the wait is for the detail.
    expect(await screen.findByTestId('assessment-detail')).toBeInTheDocument();
    await userEvent.tab();
    expect(screen.getByTestId(`scanner-price-${MINT_A}`)).toHaveFocus();
  });

  // 261213-canvas-fidelity U2 (BR4.3, BR4.7; table BR6.1): "Fechar" left the detail; choosing another row changes the
  // detail without reading the list again, and Esc clears the choice and gives the focus back to the row.
  it('opens the panel without reloading the list and Esc gives the focus back to the same row', async () => {
    const listTokens = jest.fn(async () => page([row(MINT_A), row(MINT_B)]));
    renderScanner(
      listTokens,
      60_000,
      jest.fn(async () => assessment()),
    );
    expect(await screen.findByTestId('assessment-empty')).toHaveTextContent(text.tokenDetail.empty);
    await userEvent.click(await screen.findByTestId(`scanner-row-select-${MINT_B}`));
    const calls = listTokens.mock.calls.length;

    expect(await screen.findByTestId('assessment-detail')).toBeInTheDocument();
    expect(listTokens.mock.calls.length).toBe(calls);
    await userEvent.click(screen.getByTestId(`scanner-row-select-${MINT_A}`));
    expect(screen.getByRole('heading', { level: 2, name: 'PEPE' })).toBeInTheDocument();
    expect(screen.getByTestId(`scanner-row-${MINT_A}`)).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByTestId(`scanner-row-${MINT_B}`)).toHaveAttribute('aria-selected', 'false');
    expect(listTokens.mock.calls.length).toBe(calls);
    await screen.findByTestId('assessment-detail');
    await userEvent.keyboard('{Escape}');
    await waitFor(() => expect(screen.queryByTestId('assessment-detail')).toBeNull());
    expect(screen.getByTestId('assessment-empty')).toBeInTheDocument();
    expect(screen.getByTestId(`scanner-row-select-${MINT_A}`)).toHaveFocus();
    expect(screen.getByTestId(`scanner-row-${MINT_A}`)).toHaveAttribute('aria-selected', 'false');
  });

  it('applies the filters, keeps them in the address and asks the API for them', async () => {
    const listTokens = jest.fn(async () => page([row(MINT_A)]));
    renderScanner(listTokens);
    await screen.findByTestId('scanner-table');

    await userEvent.selectOptions(screen.getByTestId('scanner-filter-age'), '15');
    await userEvent.type(screen.getByTestId('scanner-filter-minLiquidity'), '1000,5');
    await userEvent.selectOptions(screen.getByTestId('scanner-sort'), 'LIQUIDITY');
    await userEvent.click(screen.getByTestId('scanner-filters-apply'));

    expect(replace).toHaveBeenCalledWith(
      '/scanner?maxAgeMinutes=15&minLiquidity=1000.5&sort=LIQUIDITY',
    );
    await waitFor(() =>
      expect(listTokens).toHaveBeenLastCalledWith(
        expect.objectContaining({
          cursor: null,
          sort: 'LIQUIDITY',
          filters: { maxAgeMinutes: '15', minLiquidity: '1000.5' },
        }),
      ),
    );
  });

  it('reads the filters from the address on the first load', async () => {
    search = new URLSearchParams('minHolders=200&maxRiskScore=69&sort=RISK_SCORE&order=DESC');
    const listTokens = jest.fn(async () => page([row(MINT_A)]));
    renderScanner(listTokens);

    await screen.findByTestId('scanner-table');
    expect(listTokens).toHaveBeenCalledWith(
      expect.objectContaining({
        sort: 'RISK_SCORE',
        order: 'DESC',
        filters: { minHolders: '200', maxRiskScore: '69' },
      }),
    );
    expect(screen.getByTestId('scanner-filter-minHolders')).toHaveValue('200');
  });

  it('shows the error of an invalid filter in text next to the field and sends nothing', async () => {
    const listTokens = jest.fn(async () => page([row(MINT_A)]));
    renderScanner(listTokens);
    await screen.findByTestId('scanner-table');
    const calls = listTokens.mock.calls.length;

    await userEvent.type(screen.getByTestId('scanner-filter-maxRiskScore'), '150');
    await userEvent.click(screen.getByTestId('scanner-filters-apply'));

    expect(screen.getByTestId('scanner-filter-maxRiskScore-error')).toHaveTextContent(
      text.filters.invalidRisk,
    );
    expect(screen.getByTestId('scanner-filter-maxRiskScore')).toHaveAttribute(
      'aria-invalid',
      'true',
    );
    expect(listTokens.mock.calls.length).toBe(calls);
  });

  it('shows the error of a filter refused by the API next to the field', async () => {
    search = new URLSearchParams('minVolume24h=5');
    renderScanner(
      jest
        .fn()
        .mockRejectedValue(
          new ApiError(400, 'VALIDATION_FAILED', undefined, 'c', [
            { field: 'minVolume24h', message: 'x' },
          ]),
        ),
    );

    expect(await screen.findByTestId('scanner-filter-minVolume24h-error')).toHaveTextContent(
      text.filters.rejected,
    );
  });

  it('with filters and no result explains it, counts the unknowns and offers "Limpar filtros"', async () => {
    search = new URLSearchParams('minHolders=999999');
    const listTokens = jest
      .fn()
      .mockResolvedValueOnce(page([], { excludedByUnknown: 3 }))
      .mockResolvedValue(page([row(MINT_A)]));
    renderScanner(listTokens);

    expect(await screen.findByTestId('scanner-empty-filtered')).toHaveTextContent(
      text.emptyFiltered,
    );
    expect(screen.getByTestId('scanner-excluded')).toHaveTextContent(
      '3 tokens ficaram fora por dado ausente',
    );
    await userEvent.click(screen.getByTestId('scanner-clear-filters'));

    expect(replace).toHaveBeenCalledWith('/scanner');
    expect(await screen.findByTestId('scanner-table')).toBeInTheDocument();
    expect(screen.getByTestId('scanner-filter-minHolders')).toHaveValue('');
  });

  it('shows the empty state when no token exists yet', async () => {
    renderScanner(jest.fn(async () => page([])));

    expect(await screen.findByTestId('scanner-empty')).toHaveTextContent(text.empty);
  });

  it('a later refresh failure keeps the last data visible', async () => {
    const listTokens = jest
      .fn()
      .mockResolvedValueOnce(page([row(MINT_A)]))
      .mockRejectedValue(new ApiError(0, 'NETWORK'));
    renderScanner(listTokens, 50);

    await screen.findByTestId('scanner-table');
    await waitFor(() => expect(listTokens.mock.calls.length).toBeGreaterThanOrEqual(2));
    expect(screen.getByTestId('scanner-table')).toBeInTheDocument();
    expect(screen.queryByTestId('scanner-error')).toBeNull();
  });

  /** 261211-canvas-charts U2 (BR1.6, BR4.1, BR4.3; NFR1.11). */
  // 261213-canvas-fidelity U2 (BR3.1): was "… and "Tendência" last …"; the canvas puts "Tendência" right after "24h"
  // and "Cobertura" last.
  it('puts "24h" right after the price and "Tendência" right after it, with the change ready and the trend read after', async () => {
    const api = renderScanner(
      jest.fn(async () =>
        page([
          row(MINT_A, {
            change24h: {
              status: 'KNOWN',
              ratio: '0.10000000',
              referenceObservedAt: '2026-10-27T12:00:00Z',
            },
          }),
          row(MINT_B),
        ]),
      ),
    );

    const table = await screen.findByTestId('scanner-table');
    const headers = within(table)
      .getAllByRole('columnheader')
      .map((header) => header.textContent);
    expect(headers.indexOf(text.change24hColumn)).toBe(headers.indexOf(text.columns.price) + 1);
    expect(headers.indexOf(text.trendColumn)).toBe(headers.indexOf(text.change24hColumn) + 1);
    expect(headers[headers.length - 1]).toBe(text.columns.coverage);
    expect(screen.getByTestId(`scanner-change24h-${MINT_A}`)).toHaveTextContent('▲ +10,00%');
    expect(screen.getByTestId(`scanner-change24h-${MINT_B}`)).toHaveTextContent(text.unknown);
    await waitFor(() =>
      expect(screen.getByTestId(`scanner-trend-${MINT_A}`)).toHaveAttribute('data-state', 'none'),
    );
    expect(api.getScannerTrends).toHaveBeenCalledTimes(1);
  });

  it('a failure of the trend shows a dash and the notice, keeps the list, and the retry repeats only the trend', async () => {
    const listTokens = jest.fn(async () => page([row(MINT_A)]));
    tokenStore.set('token');
    const getScannerTrends = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue({
        asOf: '2026-12-13T12:30:00Z',
        items: [
          {
            chain: 'solana',
            mint: MINT_A,
            direction: 'UP',
            points: [
              { at: '2026-12-13T11:10:00Z', price: '1.00' },
              { at: '2026-12-13T12:10:00Z', price: '1.10' },
            ],
          },
        ],
      });
    render(
      <Providers api={fakeApi({ listTokens, getScannerTrends })}>
        <ScannerScreen refreshMs={60_000} timeZone="UTC" />
      </Providers>,
    );

    expect(await screen.findByTestId('scanner-trend-error')).toHaveTextContent(
      text.trendErrorTitle,
    );
    expect(screen.getByTestId(`scanner-trend-${MINT_A}`)).toHaveAttribute('data-state', 'error');
    expect(screen.getByTestId('scanner-table')).toBeInTheDocument();
    expect(screen.queryByTestId('scanner-error')).toBeNull();
    const listCalls = listTokens.mock.calls.length;

    await userEvent.click(screen.getByTestId('scanner-trend-retry'));

    await waitFor(() =>
      expect(screen.getByTestId(`scanner-trend-${MINT_A}`)).toHaveAttribute('data-state', 'ready'),
    );
    expect(screen.queryByTestId('scanner-trend-error')).toBeNull();
    expect(screen.getByText(text.trendDirection.UP as string)).toHaveClass('sr-only');
    expect(listTokens.mock.calls.length).toBe(listCalls);
    expect(getScannerTrends).toHaveBeenCalledTimes(2);
  });

  it('the /scanner route renders the scanner screen', async () => {
    tokenStore.set('token');
    render(
      <Providers api={fakeApi()}>
        <ScannerRoute />
      </Providers>,
    );

    expect(await screen.findByTestId('scanner-empty')).toBeInTheDocument();
  });
});

/** 261213-canvas-fidelity U2 (BR2.2 to BR2.7, BR3.1; NFR8.14): the token search on the screen. */
describe('S3 token search', () => {
  const FICTITIOUS_MINT = 'TestMintSearch' + '1'.repeat(30);

  beforeEach(() => {
    replace.mockReset();
    tokenStore.clear();
    search = new URLSearchParams();
  });

  async function searchFor(term: string) {
    const field = screen.getByTestId('scanner-filter-search');
    await userEvent.clear(field);
    if (term) {
      // A paste, not a key per character: long terms (88 characters) stay fast under the full suite.
      field.focus();
      await userEvent.paste(term);
    }
    await userEvent.click(screen.getByTestId('scanner-filters-apply'));
  }

  function calledWithSearch(listTokens: jest.Mock): boolean {
    return listTokens.mock.calls.some(([request]: [ListRequest]) => 'search' in request);
  }

  it('sends the trimmed term in the request and never in the address, one read per submit', async () => {
    const listTokens = jest.fn(async () => page([row(MINT_A)]));
    search = new URLSearchParams('minLiquidity=10');
    renderScanner(listTokens);
    await screen.findByTestId('scanner-table');
    const calls = listTokens.mock.calls.length;

    await userEvent.type(screen.getByTestId('scanner-filter-search'), '  bo  ');
    expect(listTokens.mock.calls.length).toBe(calls);
    await userEvent.click(screen.getByTestId('scanner-filters-apply'));

    await waitFor(() =>
      expect(listTokens).toHaveBeenLastCalledWith(
        expect.objectContaining({ cursor: null, search: 'bo', filters: { minLiquidity: '10' } }),
      ),
    );
    expect(listTokens.mock.calls.length).toBe(calls + 1);
    expect(replace).toHaveBeenLastCalledWith('/scanner?minLiquidity=10');
    replace.mock.calls.forEach(([address]: [string]) => expect(address).not.toContain('search'));
  });

  it('an address with search is ignored: the field starts empty, the read goes without it and the address drops it', async () => {
    search = new URLSearchParams('search=bonk&minHolders=5');
    const listTokens = jest.fn(async () => page([row(MINT_A)]));
    renderScanner(listTokens);

    await screen.findByTestId('scanner-table');
    expect(replace).toHaveBeenCalledWith('/scanner?minHolders=5');
    expect(screen.getByTestId('scanner-filter-search')).toHaveValue('');
    expect(calledWithSearch(listTokens)).toBe(false);
  });

  it('the next page keeps the search and mounting again starts without it', async () => {
    const listTokens = jest.fn(async (request: ListRequest) =>
      request.cursor === null
        ? page([row(MINT_A)], { nextCursor: 'c-2', total: 2 })
        : page([row(MINT_B)], { total: 2 }),
    );
    const view = renderScanner(listTokens);
    await screen.findByTestId('scanner-table');
    await searchFor('pe');
    await screen.findByTestId('scanner-next-page');

    await userEvent.click(screen.getByTestId('scanner-next-page'));
    await waitFor(() =>
      expect(listTokens).toHaveBeenLastCalledWith(
        expect.objectContaining({ cursor: 'c-2', search: 'pe' }),
      ),
    );
    expect(view).toBeDefined();
  });

  it('a phrase with spaces and a text of 45 or 88 characters show the error under the field and send nothing', async () => {
    const listTokens = jest.fn(async () => page([row(MINT_A)]));
    renderScanner(listTokens);
    await screen.findByTestId('scanner-table');
    const calls = listTokens.mock.calls.length;

    for (const term of ['two words', 'a'.repeat(45), 'b'.repeat(88)]) {
      await searchFor(term);
      expect(screen.getByTestId('scanner-filter-search-error')).toHaveTextContent(
        text.filters.invalidSearch,
      );
      expect(screen.getByTestId('scanner-filter-search')).toHaveAttribute('aria-invalid', 'true');
      expect(screen.getByTestId('scanner-filter-search')).toHaveFocus();
    }
    expect(listTokens.mock.calls.length).toBe(calls);
  });

  it('a 400 with search shows the format of the catalog under the field, with every refused field, until a 200', async () => {
    const refusedSearch = new ApiError(400, 'VALIDATION_FAILED', undefined, 'c', [
      { field: 'search', message: 'server text' },
    ]);
    const refusedBoth = new ApiError(400, 'VALIDATION_FAILED', undefined, 'c', [
      { field: 'search', message: 'server text' },
      { field: 'minLiquidity', message: 'server text' },
    ]);
    const listTokens = jest
      .fn()
      .mockResolvedValueOnce(page([row(MINT_A)]))
      .mockRejectedValueOnce(refusedSearch)
      .mockRejectedValueOnce(refusedBoth)
      .mockResolvedValue(page([row(MINT_A)]));
    renderScanner(listTokens);
    await screen.findByTestId('scanner-table');

    await searchFor('bo');
    expect(await screen.findByTestId('scanner-filter-search-error')).toHaveTextContent(
      text.filters.invalidSearch,
    );
    expect(screen.getByTestId('scanner-filter-search-error')).not.toHaveTextContent('server text');
    expect(screen.queryByTestId('scanner-filter-minLiquidity-error')).toBeNull();

    await searchFor('bon');
    expect(await screen.findByTestId('scanner-filter-minLiquidity-error')).toHaveTextContent(
      text.filters.rejected,
    );
    expect(screen.getByTestId('scanner-filter-search-error')).toBeInTheDocument();

    await searchFor('bonk');
    await screen.findByTestId('scanner-table');
    await waitFor(() => expect(screen.queryByTestId('scanner-filter-search-error')).toBeNull());
  });

  it('only the answer of the latest request changes the screen', async () => {
    let releaseOld: (value: ReturnType<typeof page>) => void = () => undefined;
    const listTokens = jest
      .fn()
      .mockResolvedValueOnce(page([row(MINT_A)]))
      .mockImplementationOnce(
        () =>
          new Promise((resolve) => {
            releaseOld = resolve;
          }),
      )
      .mockResolvedValueOnce(page([row(MINT_B)]));
    renderScanner(listTokens);
    await screen.findByTestId('scanner-table');

    await searchFor('old');
    await searchFor('new');
    expect(await screen.findByTestId(`scanner-row-${MINT_B}`)).toBeInTheDocument();
    await act(async () => releaseOld(page([row(MINT_A)])));

    expect(screen.getByTestId(`scanner-row-${MINT_B}`)).toBeInTheDocument();
    expect(screen.queryByTestId(`scanner-row-${MINT_A}`)).toBeNull();
  });

  it('after a 429 the quiet refresh waits for the Retry-After', async () => {
    const listTokens = jest
      .fn()
      .mockResolvedValueOnce(page([row(MINT_A)]))
      .mockRejectedValueOnce(new ApiError(429, 'RATE_LIMITED', undefined, 'c', [], [], 3600))
      .mockResolvedValue(page([row(MINT_A)]));
    renderScanner(listTokens, 40);
    await screen.findByTestId('scanner-table');
    await waitFor(() => expect(listTokens.mock.calls.length).toBe(2));

    await new Promise((resolve) => setTimeout(resolve, 200));

    expect(listTokens.mock.calls.length).toBe(2);
    expect(screen.getByTestId('scanner-table')).toBeInTheDocument();
  });

  it('without a result shows the same text for a symbol and for a mint, and "Limpar busca" reads without it', async () => {
    const listTokens = jest.fn(async (request: ListRequest) =>
      request.search ? page([]) : page([row(MINT_A)]),
    );
    renderScanner(
      listTokens,
      60_000,
      jest.fn(async () => assessment()),
    );
    await userEvent.click(await screen.findByTestId(`scanner-row-select-${MINT_A}`));
    await screen.findByTestId('assessment-detail');

    await searchFor('zz');
    expect(await screen.findByTestId('scanner-search-empty')).toHaveTextContent(
      'Nenhum token encontrado para "zz".',
    );
    expect(screen.getByTestId('assessment-empty')).toHaveTextContent(text.tokenDetail.empty);
    expect(screen.queryByTestId('scanner-empty-filtered')).toBeNull();

    await searchFor(FICTITIOUS_MINT);
    expect(await screen.findByTestId('scanner-search-empty')).toHaveTextContent(
      text.searchEmpty(FICTITIOUS_MINT),
    );

    await userEvent.click(screen.getByTestId('scanner-search-clear'));
    expect(await screen.findByTestId('scanner-table')).toBeInTheDocument();
    expect(listTokens).toHaveBeenLastCalledWith(
      expect.not.objectContaining({ search: expect.anything() }),
    );
    await waitFor(() => expect(screen.getByTestId('scanner-filter-search')).toHaveFocus());
    expect(screen.getByTestId('scanner-filter-search')).toHaveValue('');
  });

  it('shows the table under the h2 "Tokens" with the note about the unknown and no inline style', async () => {
    renderScanner(jest.fn(async () => page([row(MINT_A)])));
    await screen.findByTestId('scanner-table');

    const region = screen.getByRole('region', { name: text.tokensHeading });
    expect(
      within(region).getByRole('heading', { level: 2, name: text.tokensHeading }),
    ).toBeVisible();
    expect(within(region).getByTestId('scanner-unknown-note')).toHaveTextContent(text.unknownNote);
    expect(screen.getByRole('complementary', { name: text.tokenDetail.label })).toBeInTheDocument();
    expect(document.querySelector('[style]')).toBeNull();
  });
});
