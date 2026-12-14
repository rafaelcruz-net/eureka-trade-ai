import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { Assessment } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { AssessmentPanel, createBotHref } from '@/features/scanner/AssessmentPanel';
import { assessment, MINT_A, row, unknown } from '@/features/scanner/fixtures';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
}));

const text = messages.assessment;

function renderPanel(getAssessment: jest.Mock, onClose = jest.fn(), onUnauthenticated = jest.fn()) {
  render(
    <Providers api={fakeApi({ getAssessment })}>
      <AssessmentPanel
        token={{ chain: 'solana', mint: MINT_A, symbol: 'PEPE' }}
        timeZone="UTC"
        onClose={onClose}
        onUnauthenticated={onUnauthenticated}
      />
    </Providers>,
  );
  return { onClose, onUnauthenticated };
}

function deferred<T>() {
  let resolve: (value: T) => void = () => undefined;
  const promise = new Promise<T>((r) => {
    resolve = r;
  });
  return { promise, resolve };
}

describe('assessment side panel', () => {
  it('while loading shows only "Carregando avaliação" and never a provisional number', async () => {
    const pending = deferred<Assessment>();
    renderPanel(jest.fn(() => pending.promise));

    expect(screen.getByTestId('assessment-loading')).toHaveTextContent(text.loading);
    // 261211-canvas-charts U3: the panel now also has the buttons 1h, 4h and 1D and the top "Variação em 24 h"; the
    // region of the assessment is the one that never shows a provisional number.
    expect(screen.getByTestId('assessment-loading').closest('[aria-live]')).not.toHaveTextContent(
      /\d/,
    );
    pending.resolve(assessment());
    expect(await screen.findByTestId('assessment-score')).toHaveTextContent(
      'Indicador: 61 de 100 — Risco médio',
    );
  });

  it('shows how the indicator was made: validation, scale, version, coverage, time and every factor', async () => {
    const getAssessment = jest.fn(async () => assessment());
    renderPanel(getAssessment);

    await screen.findByTestId('assessment-detail');
    expect(getAssessment).toHaveBeenCalledWith('solana', MINT_A);
    expect(screen.getByTestId('assessment-in-validation')).toHaveTextContent(text.inValidation);
    expect(screen.getByTestId('assessment-scale')).toHaveTextContent('maior significa mais risco');
    expect(screen.getByTestId('assessment-version')).toHaveTextContent('Versão dos pesos: 1');
    expect(screen.getByTestId('assessment-coverage')).toHaveTextContent(
      'Cobertura: 100,0000% (mínima 80,0000%)',
    );
    expect(screen.getByTestId('assessment-computed-at')).toHaveTextContent('Calculado às 12:00');
    expect(screen.getByTestId('assessment-decision')).toHaveTextContent('Avaliação: ELIGIBLE');
    expect(screen.getByTestId('assessment-factor-LIQUIDITY')).toHaveTextContent('35,0000%');
    expect(screen.getByTestId('assessment-factor-LIQUIDITY')).toHaveTextContent('Fonte simulada A');
    expect(screen.getByTestId('assessment-factor-LIQUIDITY-contribution')).toHaveTextContent(
      '28,0000',
    );
    expect(screen.getByTestId('assessment-factor-HOLDERS-stale')).toHaveTextContent(
      messages.scanner.stale,
    );
    expect(screen.getByTestId('assessment-factor-PRICE_CHANGE_1H-contribution')).toHaveTextContent(
      text.contributionUnknown,
    );
    // 261213-canvas-fidelity U1 (BR3.3): the screen text of a missing factor is "desconhecido".
    expect(screen.getByTestId('assessment-factor-PRICE_CHANGE_1H')).toHaveTextContent(
      'desconhecido',
    );
  });

  it('explains a level raised by an unknown factor', async () => {
    renderPanel(jest.fn(async () => assessment({ bandRaisedByUnknown: true })));

    expect(await screen.findByTestId('assessment-raised')).toHaveTextContent(text.raisedByUnknown);
  });

  it('an unavailable indicator shows its reason and NO_TRADE, without a score', async () => {
    renderPanel(
      jest.fn(async () =>
        assessment({
          risk: { status: 'UNAVAILABLE', reason: 'SOURCE_UNAVAILABLE' },
          decisionHint: 'NO_TRADE',
          coverage: '0.0000',
        }),
      ),
    );

    expect(await screen.findByTestId('assessment-unavailable')).toHaveTextContent(text.unavailable);
    expect(screen.getByTestId('assessment-unavailable-reason')).toHaveTextContent(
      'Fontes indisponíveis',
    );
    expect(screen.getByTestId('assessment-decision')).toHaveTextContent('Avaliação: NO_TRADE');
    expect(screen.queryByTestId('assessment-score')).toBeNull();
  });

  // 261213-canvas-fidelity U2 (BR4.7; table BR6.1): was "closes with "Fechar" and with Esc"; "Fechar" left the detail.
  it('Esc clears the choice and there is no "Fechar"', async () => {
    const { onClose } = renderPanel(jest.fn(async () => assessment()));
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
    const { onClose } = renderPanel(jest.fn(async () => assessment()));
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
    const getAssessment = jest.fn(async () => assessment());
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

  it('ends with the link to create a PAPER bot with the token, chain and mint encoded', async () => {
    render(
      <Providers api={fakeApi({ getAssessment: jest.fn(async () => assessment()) })}>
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
    expect(createBotHref({ chain: 'solana', mint: MINT_A })).toBe(
      `/bots/new?chain=solana&mint=${MINT_A}`,
    );
  });

  it('shows the fields of the line with their own status, unknown when the line is gone, never zero', async () => {
    const { rerender } = render(
      <Providers api={fakeApi({ getAssessment: jest.fn(async () => assessment()) })}>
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
    expect(screen.getByTestId('assessment-age')).toHaveTextContent('12 min');
    expect(screen.getByTestId('assessment-risk')).toHaveTextContent('45 — Risco médio');
    expect(screen.getByTestId('assessment-source-time')).toHaveTextContent(
      'Fonte simulada A · 12:00',
    );
    rerender(
      <Providers api={fakeApi({ getAssessment: jest.fn(async () => assessment()) })}>
        <AssessmentPanel
          token={{ chain: 'solana', mint: MINT_A, symbol: 'PEPE' }}
          onClose={jest.fn()}
          onUnauthenticated={jest.fn()}
        />
      </Providers>,
    );
    for (const id of [
      'assessment-liquidity',
      'assessment-volume',
      'assessment-age',
      'assessment-risk',
    ]) {
      expect(screen.getByTestId(id)).toHaveAttribute('data-status', 'UNKNOWN');
      expect(screen.getByTestId(id)).not.toHaveTextContent(/^0$/);
    }
    expect(screen.getByTestId('assessment-source-time')).toHaveTextContent('desconhecido');
    await screen.findByTestId('assessment-detail');
    expect(screen.getByTestId('assessment-panel')).not.toHaveAttribute('style');
    expect(document.querySelector('[style]')).toBeNull();
  });

  it('a token without recent data and a failure are distinct messages', async () => {
    renderPanel(jest.fn().mockRejectedValue(new ApiError(404, 'NOT_FOUND')));
    expect(await screen.findByTestId('assessment-not-found')).toHaveTextContent(text.notFound);
  });

  it('a technical failure shows an error, never an indicator', async () => {
    renderPanel(jest.fn().mockRejectedValue(new ApiError(500, 'INTERNAL_ERROR')));
    expect(await screen.findByTestId('assessment-error')).toHaveTextContent(text.error);
    expect(screen.queryByTestId('assessment-score')).toBeNull();
  });

  it('an expired session is handed to the screen', async () => {
    const { onUnauthenticated } = renderPanel(
      jest.fn().mockRejectedValue(new ApiError(401, 'UNAUTHENTICATED')),
    );
    await screen.findByTestId('assessment-loading');
    await new Promise((resolve) => setTimeout(resolve, 0));
    expect(onUnauthenticated).toHaveBeenCalled();
  });

  // 261213-canvas-fidelity U2 (BR4.1; table BR6.1): was "is a labelled non-modal dialog next to the list".
  it('is a complementary region named by the token symbol, not a dialog', async () => {
    renderPanel(jest.fn(async () => assessment()));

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
