import { act, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { CloseRequest, CloseRequestPosition, GuestApi } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { RealCloseDialog } from '@/features/bots/RealCloseDialog';
import { BOT_ID } from '@/features/bots/fixtures';

const KEYS = ['aaaaaaaa-0000-4000-8000-000000000011', 'aaaaaaaa-0000-4000-8000-000000000012'];
const REQUEST = 'bbbbbbbb-0000-4000-8000-000000000001';
const MINT_A = 'So1aTokenAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA';
const MINT_B = 'So1bTokenBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB';

/** A position of the request; the planned quantity is 100,000,000 base units unless the test says otherwise. */
type PositionInput = Omit<CloseRequestPosition, 'plannedBaseUnits'> & { plannedBaseUnits?: string };

function closeRequest(
  status: CloseRequest['status'],
  positions: PositionInput[],
  requestId = REQUEST,
): CloseRequest {
  return {
    requestId,
    status,
    positions: positions.map((position) => ({ plannedBaseUnits: '100000000', ...position })),
    botVersion: 4,
  };
}

function renderDialog(
  api: jest.Mocked<GuestApi>,
  onDeleteBot = jest.fn(),
  pollMs = 1000,
  openRequestId: string | null = null,
) {
  tokenStore.set('access-token-value');
  const keys = [...KEYS];
  const onClose = jest.fn();
  render(
    <Providers api={api}>
      <RealCloseDialog
        botId={BOT_ID}
        openRequestId={openRequestId}
        onClose={onClose}
        onDeleteBot={onDeleteBot}
        newKey={() => keys.shift() ?? 'aaaaaaaa-0000-4000-8000-000000000099'}
        pollMs={pollMs}
      />
    </Providers>,
  );
  return { onClose, onDeleteBot };
}

afterEach(() => jest.useRealTimers());

describe('RealCloseDialog (261201-bot-delete-discovery U4, M6 REAL; BR5.2, AC2.3.3)', () => {
  it('before the request says what the closing does and the warning, with one key per click', async () => {
    const user = userEvent.setup();
    const api = fakeApi({
      requestPositionClose: jest.fn(async () =>
        closeRequest('OPEN', [{ mint: MINT_A, status: 'CLOSING', failureReason: null }]),
      ),
      getPositionCloseRequest: jest.fn(async () =>
        closeRequest('OPEN', [{ mint: MINT_A, status: 'CLOSING', failureReason: null }]),
      ),
    });
    renderDialog(api);

    expect(screen.getByRole('dialog', { name: 'Encerrar posições' })).toBeInTheDocument();
    expect(screen.getByTestId('real-close-warning')).toHaveTextContent(
      'As vendas saem da carteira do bot e o SOL fica nela. Cada venda tem saída mínima pela cotação.',
    );
    await user.click(screen.getByTestId('real-close-request'));

    expect(api.requestPositionClose).toHaveBeenCalledWith(BOT_ID, KEYS[0]);
    expect(await screen.findByTestId('real-close-status')).toHaveTextContent(
      'As vendas estão em andamento.',
    );
    expect(screen.getByTestId('real-close-position-status')).toHaveTextContent('Vendendo');
    expect(screen.getByTestId('real-close-table')).toHaveAttribute('role', 'region');
  });

  it('shows every situation in text with the reason translated', async () => {
    const user = userEvent.setup();
    const api = fakeApi({
      requestPositionClose: jest.fn(async () =>
        closeRequest('PARTIALLY_FAILED', [
          { mint: MINT_A, status: 'CLOSED', failureReason: null },
          { mint: MINT_B, status: 'NO_ROUTE', failureReason: 'NO_ROUTE' },
          { mint: 'So1cToken', status: 'FAILED', failureReason: 'OTHER_SALE_IN_PROGRESS' },
          { mint: 'So1dToken', status: 'FAILED', failureReason: 'SOMETHING_NEW' },
        ]),
      ),
    });
    renderDialog(api);

    await user.click(screen.getByTestId('real-close-request'));

    const statuses = await screen.findAllByTestId('real-close-position-status');
    expect(statuses.map((cell) => cell.textContent)).toEqual([
      'Vendida',
      'Sem rota de venda',
      'Falhou',
      'Falhou',
    ]);
    const reasons = screen.getAllByTestId('real-close-position-reason');
    expect(reasons.map((cell) => cell.textContent)).toEqual([
      '—',
      'Não há rota de venda para este token agora.',
      'Outra venda deste token está em andamento.',
      'A venda não foi concluída.',
    ]);
  });

  it('"Tentar de novo" after a partial failure asks a new request with a new key', async () => {
    const user = userEvent.setup();
    const api = fakeApi({
      requestPositionClose: jest
        .fn()
        .mockResolvedValueOnce(
          closeRequest('PARTIALLY_FAILED', [
            { mint: MINT_A, status: 'NO_ROUTE', failureReason: 'NO_ROUTE' },
          ]),
        )
        .mockResolvedValueOnce(
          closeRequest(
            'OPEN',
            [{ mint: MINT_A, status: 'CLOSING', failureReason: null }],
            'bbbbbbbb-0000-4000-8000-000000000002',
          ),
        ),
      getPositionCloseRequest: jest.fn(async () =>
        closeRequest('OPEN', [{ mint: MINT_A, status: 'CLOSING', failureReason: null }]),
      ),
    });
    renderDialog(api);

    await user.click(screen.getByTestId('real-close-request'));
    await user.click(await screen.findByTestId('real-close-retry'));

    await waitFor(() => expect(api.requestPositionClose).toHaveBeenCalledTimes(2));
    expect(api.requestPositionClose).toHaveBeenNthCalledWith(1, BOT_ID, KEYS[0]);
    expect(api.requestPositionClose).toHaveBeenNthCalledWith(2, BOT_ID, KEYS[1]);
    expect(await screen.findByTestId('real-close-status')).toHaveTextContent('em andamento');
  });

  it('REAL_DISABLED points to the withdrawal, on the request and on an item', async () => {
    const user = userEvent.setup();
    const api = fakeApi({
      requestPositionClose: jest
        .fn()
        .mockRejectedValueOnce(new ApiError(409, 'REAL_DISABLED'))
        .mockResolvedValueOnce(
          closeRequest('PARTIALLY_FAILED', [
            { mint: MINT_A, status: 'FAILED', failureReason: 'REAL_DISABLED' },
          ]),
        ),
    });
    renderDialog(api);

    await user.click(screen.getByTestId('real-close-request'));
    expect(await screen.findByTestId('real-close-error')).toHaveTextContent(
      'O modo real está desligado. Use o saque para retirar o SOL.',
    );
    await user.click(screen.getByTestId('real-close-request'));

    expect(await screen.findByTestId('real-close-real-disabled')).toHaveTextContent(
      'Use o saque para retirar o SOL.',
    );
  });

  it('reads the request while it is OPEN and stops reading when it ends; then offers "Excluir bot"', async () => {
    const user = userEvent.setup();
    const api = fakeApi({
      requestPositionClose: jest.fn(async () =>
        closeRequest('OPEN', [{ mint: MINT_A, status: 'CLOSING', failureReason: null }]),
      ),
      getPositionCloseRequest: jest
        .fn()
        .mockResolvedValueOnce(
          closeRequest('OPEN', [{ mint: MINT_A, status: 'CLOSING', failureReason: null }]),
        )
        .mockResolvedValue(
          closeRequest('COMPLETED', [{ mint: MINT_A, status: 'CLOSED', failureReason: null }]),
        ),
    });
    const { onDeleteBot } = renderDialog(api, jest.fn(), 20);

    await user.click(screen.getByTestId('real-close-request'));

    await waitFor(() =>
      expect(screen.getByTestId('real-close-position-status')).toHaveTextContent('Vendida'),
    );
    expect(api.getPositionCloseRequest).toHaveBeenCalledTimes(2);
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, 150));
    });
    expect(api.getPositionCloseRequest).toHaveBeenCalledTimes(2);
    await user.click(screen.getByTestId('real-close-delete'));
    expect(onDeleteBot).toHaveBeenCalledTimes(1);
  });

  it('"Ver encerramento" after a reload follows the open request the server read with the bot', async () => {
    // A fresh render with the id of the bot read is what a reload does: nothing of an earlier render is kept.
    const api = fakeApi({
      getPositionCloseRequest: jest.fn(async () =>
        closeRequest('OPEN', [
          { mint: MINT_A, status: 'CLOSING', failureReason: null, plannedBaseUnits: '2500000' },
        ]),
      ),
    });
    renderDialog(api, jest.fn(), 1000, REQUEST);

    expect(await screen.findByTestId('real-close-status')).toHaveTextContent(
      'As vendas estão em andamento.',
    );
    expect(api.getPositionCloseRequest).toHaveBeenCalledWith(BOT_ID, REQUEST);
    expect(api.previewPositionClose).not.toHaveBeenCalled();
    expect(api.requestPositionClose).not.toHaveBeenCalled();
    expect(screen.getByTestId('real-close-position-quantity')).toHaveTextContent(
      '2.500.000 unidades base',
    );
  });

  it('an open request that can no longer be read falls back to the positions of the bot', async () => {
    const api = fakeApi({
      getPositionCloseRequest: jest.fn(async () => {
        throw new ApiError(404, 'NOT_FOUND');
      }),
      previewPositionClose: jest.fn(async () => ({
        positions: [{ mint: MINT_A, availableBaseUnits: '7' }],
      })),
    });
    renderDialog(api, jest.fn(), 1000, REQUEST);

    expect(await screen.findByTestId('real-close-preview-quantity')).toHaveTextContent(
      '7 unidades base',
    );
    expect(screen.getByTestId('real-close-request')).toBeEnabled();
  });

  it('a 409 CLOSE_REQUEST_ALREADY_OPEN with the open request follows that request', async () => {
    const user = userEvent.setup();
    const other = 'bbbbbbbb-0000-4000-8000-000000000003';
    const api = fakeApi({
      requestPositionClose: jest.fn(async () => {
        throw new ApiError(
          409,
          'CLOSE_REQUEST_ALREADY_OPEN',
          undefined,
          undefined,
          [],
          [],
          undefined,
          undefined,
          undefined,
          undefined,
          other,
        );
      }),
      getPositionCloseRequest: jest.fn(async () =>
        closeRequest('OPEN', [{ mint: MINT_A, status: 'CLOSING', failureReason: null }], other),
      ),
    });
    renderDialog(api);

    await user.click(screen.getByTestId('real-close-request'));

    expect(await screen.findByTestId('real-close-status')).toHaveTextContent('em andamento');
    expect(api.getPositionCloseRequest).toHaveBeenCalledWith(BOT_ID, other);
    expect(screen.queryByTestId('real-close-error')).not.toBeInTheDocument();
  });

  it('before the request lists each token with the quantity of the bot available now (F6 item 1)', async () => {
    const api = fakeApi({
      previewPositionClose: jest.fn(async () => ({
        positions: [
          { mint: MINT_A, availableBaseUnits: '9007199254740993' },
          { mint: MINT_B, availableBaseUnits: '0' },
        ],
      })),
    });
    renderDialog(api);

    expect(screen.getByTestId('real-close-preview-loading')).toHaveTextContent(
      'Lendo as posições do bot',
    );
    const quantities = await screen.findAllByTestId('real-close-preview-quantity');
    expect(quantities.map((cell) => cell.textContent)).toEqual([
      '9.007.199.254.740.993 unidades base',
      'em venda',
    ]);
    expect(screen.getAllByTestId('real-close-preview-position')[0]).toHaveTextContent(MINT_A);
    expect(screen.getByTestId('real-close-preview')).toHaveAttribute('role', 'region');
    expect(api.previewPositionClose).toHaveBeenCalledWith(BOT_ID, expect.anything());
  });

  it('a preview without positions says so', async () => {
    renderDialog(fakeApi());
    expect(await screen.findByTestId('real-close-preview-empty')).toHaveTextContent(
      'não tem posições abertas',
    );
  });

  it('a preview that could not be read shows its text', async () => {
    renderDialog(
      fakeApi({
        previewPositionClose: jest.fn(async () => {
          throw new ApiError(503, 'POSITIONS_UNAVAILABLE');
        }),
      }),
    );
    expect(await screen.findByTestId('real-close-preview-error')).toHaveTextContent(
      'Não foi possível ler as posições do bot agora.',
    );
    expect(screen.getByTestId('real-close-request')).toBeEnabled();
  });

  it('every refusal of the request has its text and the buttons carry their data-testid', async () => {
    const user = userEvent.setup();
    const codes: [string, string][] = [
      ['CLOSE_REQUEST_ALREADY_OPEN', 'já estão sendo vendidas'],
      ['ORDER_IN_PROGRESS', 'ordem em andamento'],
      ['NO_OPEN_POSITIONS', 'não tem posições abertas'],
      ['BOT_STATE_FORBIDS_CLOSE', 'Pare o bot'],
      ['POSITIONS_UNAVAILABLE', 'Não foi possível ler as posições'],
    ];
    const request = jest.fn();
    for (const [code] of codes) {
      request.mockRejectedValueOnce(
        new ApiError(code === 'POSITIONS_UNAVAILABLE' ? 503 : 409, code),
      );
    }
    request.mockRejectedValueOnce(new Error('network'));
    renderDialog(fakeApi({ requestPositionClose: request }));

    for (const [, sentence] of codes) {
      await user.click(screen.getByTestId('real-close-request'));
      expect(await screen.findByTestId('real-close-error')).toHaveTextContent(sentence);
    }
    await user.click(screen.getByTestId('real-close-request'));
    expect(await screen.findByTestId('real-close-error')).toHaveTextContent(
      'Não foi possível pedir o encerramento agora.',
    );
    expect(screen.getByTestId('real-close-close')).toBeInTheDocument();
  });
});
