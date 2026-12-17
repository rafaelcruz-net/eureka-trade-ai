import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { messages } from '@/lib/i18n/messages';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { AssessmentPanel, createBotHref } from '@/features/scanner/AssessmentPanel';
import { MINT_A, row, unknown } from '@/features/scanner/fixtures';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
}));

/**
 * The token detail of the scanner.
 *
 * 261216-web-canvas-fidelity U2 (BR2.10 to BR2.12; Q3 and Q6, decision of the founder; board Scanner): the block of the
 * assessment and the field Risco left the detail. Deleted with them, by decision of the founder: "while loading shows
 * only 'Carregando avaliação' and never a provisional number", "shows how the indicator was made: validation, scale,
 * version, coverage, time and every factor", "explains a level raised by an unknown factor", "an unavailable indicator
 * shows its reason and NO_TRADE, without a score", "a token without recent data and a failure are distinct messages"
 * and "a technical failure shows an error, never an indicator". The rules of the automatic discovery stay covered by
 * the backend: never a token with an unknown field (DiscoverySelectionTest#unknownStaleDivergentOrUnassessedTokensStayOut
 * and TokenSelectionResolverTest#theBoundsAreInclusiveAndAnUnknownFieldLeavesTheTokenOut) and at most 10 tokens per
 * cycle (DiscoverySelectionTest#atMostTenByLiquidityDescendingThenMint).
 */
function renderPanel(
  options: { onClose?: jest.Mock; onUnauthenticated?: jest.Mock; history?: jest.Mock } = {},
) {
  const onClose = options.onClose ?? jest.fn();
  const onUnauthenticated = options.onUnauthenticated ?? jest.fn();
  const getAssessment = jest.fn();
  render(
    <Providers
      api={fakeApi({
        getAssessment,
        ...(options.history ? { getTokenPriceHistory: options.history } : {}),
      })}
    >
      <AssessmentPanel
        token={{ chain: 'solana', mint: MINT_A, symbol: 'PEPE' }}
        row={row(MINT_A)}
        timeZone="UTC"
        onClose={onClose}
        onUnauthenticated={onUnauthenticated}
      />
    </Providers>,
  );
  return { onClose, onUnauthenticated, getAssessment };
}

describe('the token detail of the scanner', () => {
  it('Esc clears the choice and there is no "Fechar"', async () => {
    const { onClose } = renderPanel();
    await screen.findByTestId('assessment-detail');

    expect(screen.queryByTestId('assessment-close')).toBeNull();
    expect(screen.queryByRole('button', { name: 'Fechar' })).toBeNull();
    await userEvent.keyboard('{Escape}');
    expect(onClose).toHaveBeenCalledTimes(1);

    const field = document.createElement('input');
    document.body.appendChild(field);
    field.focus();
    await userEvent.keyboard('{Escape}');
    expect(onClose).toHaveBeenCalledTimes(1);
    field.remove();
  });

  it('Esc inside a dialog or already handled does not clear the choice', async () => {
    const { onClose } = renderPanel();
    await screen.findByTestId('assessment-detail');
    const dialog = document.createElement('div');
    dialog.setAttribute('role', 'dialog');
    const button = document.createElement('button');
    dialog.appendChild(button);
    document.body.appendChild(dialog);

    button.focus();
    await userEvent.keyboard('{Escape}');
    const handled = new KeyboardEvent('keydown', {
      key: 'Escape',
      bubbles: true,
      cancelable: true,
    });
    handled.preventDefault();
    document.body.dispatchEvent(handled);

    expect(onClose).not.toHaveBeenCalled();
    dialog.remove();
  });

  it('without a token shows "Escolha um token na lista." and calls nothing', async () => {
    const getAssessment = jest.fn();
    const onClose = jest.fn();
    render(
      <Providers api={fakeApi({ getAssessment })}>
        <AssessmentPanel token={null} onClose={onClose} onUnauthenticated={jest.fn()} />
      </Providers>,
    );

    const region = screen.getByRole('complementary', { name: messages.scanner.tokenDetail.label });
    expect(within(region).getByTestId('assessment-empty')).toHaveTextContent(
      'Escolha um token na lista.',
    );
    for (const id of [
      'assessment-detail',
      'assessment-liquidity',
      'token-price-summary',
      'token-price-chart',
      'assessment-create-bot',
    ]) {
      expect(screen.queryByTestId(id)).toBeNull();
    }
    expect(screen.queryByRole('heading', { level: 2 })).toBeNull();
    await userEvent.keyboard('{Escape}');
    expect(onClose).not.toHaveBeenCalled();
    expect(getAssessment).not.toHaveBeenCalled();
  });

  it('ends with the link to create a PAPER bot with the token, chain and mint encoded, 48 px and the whole width', async () => {
    render(
      <Providers api={fakeApi()}>
        <AssessmentPanel
          token={{ chain: 'solana', mint: 'Mint+With/Signs&x=1', symbol: 'PEPE' }}
          onClose={jest.fn()}
          onUnauthenticated={jest.fn()}
        />
      </Providers>,
    );

    const link = await screen.findByTestId('assessment-create-bot');
    expect(link).toHaveTextContent('Criar bot PAPER com este token');
    expect(link).toHaveAttribute('href', '/bots/new?chain=solana&mint=Mint%2BWith%2FSigns%26x%3D1');
    expect(link).toHaveClass('min-h-12', 'w-full', 'rounded-full', 'font-bold');
    expect(createBotHref({ chain: 'solana', mint: MINT_A })).toBe(
      `/bots/new?chain=solana&mint=${MINT_A}`,
    );
  });

  it('shows the four fields of the line with their own status, unknown when the line is gone, never zero', async () => {
    const { rerender } = render(
      <Providers api={fakeApi()}>
        <AssessmentPanel
          token={{ chain: 'solana', mint: MINT_A, symbol: 'PEPE' }}
          row={row(MINT_A, { holders: unknown })}
          timeZone="UTC"
          onClose={jest.fn()}
          onUnauthenticated={jest.fn()}
        />
      </Providers>,
    );

    expect(screen.getByTestId('assessment-holders')).toHaveAttribute('data-status', 'UNKNOWN');
    expect(screen.getByTestId('assessment-holders')).toHaveTextContent('desconhecido');
    expect(screen.getByTestId('assessment-liquidity')).toHaveAttribute('data-status', 'KNOWN');
    expect(screen.getByTestId('assessment-liquidity')).toHaveTextContent(/^US\$ /);
    expect(screen.getByTestId('assessment-age')).toHaveTextContent('12 min');
    expect(screen.getByTestId('assessment-source-time')).toHaveTextContent(
      'Fonte simulada A · 12:00',
    );
    rerender(
      <Providers api={fakeApi()}>
        <AssessmentPanel
          token={{ chain: 'solana', mint: MINT_A, symbol: 'PEPE' }}
          onClose={jest.fn()}
          onUnauthenticated={jest.fn()}
        />
      </Providers>,
    );
    for (const id of ['assessment-liquidity', 'assessment-volume', 'assessment-age']) {
      expect(screen.getByTestId(id)).toHaveAttribute('data-status', 'UNKNOWN');
      expect(screen.getByTestId(id)).not.toHaveTextContent(/^0$/);
    }
    expect(screen.getByTestId('assessment-source-time')).toHaveTextContent('desconhecido');
    await screen.findByTestId('assessment-detail');
    expect(document.querySelector('[style]')).toBeNull();
  });

  it('draws the blocks of the board: the avatar, the four fields on the chip surface, no field Risco nor assessment', async () => {
    const { getAssessment } = renderPanel();
    await screen.findByTestId('assessment-detail');

    const panel = screen.getByTestId('assessment-panel');
    expect(panel.querySelector('[data-slot="token-avatar"]')).toHaveClass('size-10');
    const fields = screen.getByTestId('assessment-fields');
    expect(
      within(fields)
        .getAllByRole('term')
        .map((term) => term.textContent),
    ).toEqual(['Liquidez', 'Volume 24h', 'Holders', 'Idade']);
    expect(fields.firstElementChild).toHaveClass('rounded-inner', 'bg-muted', 'p-3');
    expect(screen.queryByTestId('assessment-risk')).toBeNull();
    expect(screen.queryByTestId('assessment-score')).toBeNull();
    expect(screen.queryByTestId('assessment-factors')).toBeNull();
    expect(screen.getByTestId('assessment-mint')).toBeInTheDocument();
    expect(getAssessment).not.toHaveBeenCalled();
  });

  it('an expired session of the chart is handed to the screen', async () => {
    const { onUnauthenticated } = renderPanel({
      history: jest.fn().mockRejectedValue(new ApiError(401, 'UNAUTHENTICATED')),
    });
    await screen.findByTestId('assessment-detail');
    await new Promise((resolve) => setTimeout(resolve, 0));
    expect(onUnauthenticated).toHaveBeenCalled();
  });

  // 261213-canvas-fidelity U2 (BR4.1; table BR6.1): was "is a labelled non-modal dialog next to the list".
  it('is a complementary region named by the token symbol, not a dialog', async () => {
    renderPanel();

    const region = screen.getByRole('complementary', { name: 'PEPE' });
    expect(region).toHaveAttribute('data-testid', 'assessment-panel');
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(screen.getByRole('heading', { level: 2, name: 'PEPE' })).toHaveAttribute(
      'id',
      'assessment-title',
    );
    await screen.findByTestId('assessment-detail');
  });
});
