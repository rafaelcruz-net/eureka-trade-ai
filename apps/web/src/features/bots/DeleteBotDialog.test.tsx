import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { GuestApi } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { DeleteBotDialog, type DeletableBot } from '@/features/bots/DeleteBotDialog';
import { rememberDeleted, resetDeletionState } from '@/features/bots/deletion-state';
import { BOT_ID } from '@/features/bots/fixtures';

const KEY = 'aaaaaaaa-0000-4000-8000-000000000001';

function bot(overrides: Partial<DeletableBot> = {}): DeletableBot {
  return {
    botId: BOT_ID,
    name: 'Meu bot',
    market: 'PAPER',
    state: 'STOPPED',
    deletionKind: 'MARK',
    ...overrides,
  };
}

function renderDialog(api: jest.Mocked<GuestApi>, target: DeletableBot = bot()) {
  tokenStore.set('access-token-value');
  const onDeleted = jest.fn();
  const onClose = jest.fn();
  const onStop = jest.fn();
  render(
    <Providers api={api}>
      <DeleteBotDialog
        bot={target}
        onClose={onClose}
        onDeleted={onDeleted}
        onStop={onStop}
        newKey={() => KEY}
      />
    </Providers>,
  );
  return { onDeleted, onClose, onStop };
}

beforeEach(() => resetDeletionState());

describe('DeleteBotDialog (261201-bot-delete-discovery U2, M5; BR7.1, BR7.3)', () => {
  it('MARK: says the name, the mode and the history, focuses Cancelar and deletes with one key', async () => {
    const user = userEvent.setup();
    const result = { outcome: 'MARKED' as const, undoDeadline: '2026-12-03T12:00:15Z' };
    const api = fakeApi({ deleteBot: jest.fn(async () => result) });
    const { onDeleted } = renderDialog(api);

    expect(screen.getByRole('dialog', { name: 'Excluir o bot' })).toBeInTheDocument();
    expect(screen.getByTestId('bot-delete-body')).toHaveTextContent('“Meu bot” (Simulado)');
    expect(screen.getByTestId('bot-delete-body')).toHaveTextContent(
      'O histórico e o resultado continuam',
    );
    expect(screen.getByTestId('bot-delete-cancel')).toHaveFocus();
    await user.click(screen.getByTestId('bot-delete-confirm'));

    await waitFor(() => expect(onDeleted).toHaveBeenCalledWith(result));
    expect(api.deleteBot).toHaveBeenCalledWith(BOT_ID, KEY);
  });

  it('HARD_DELETE: "Apagar o rascunho" says it cannot be undone', async () => {
    const user = userEvent.setup();
    const result = { outcome: 'HARD_DELETED' as const, undoDeadline: null };
    const api = fakeApi({ deleteBot: jest.fn(async () => result) });
    const { onDeleted } = renderDialog(api, bot({ state: 'DRAFT', deletionKind: 'HARD_DELETE' }));

    expect(screen.getByRole('dialog', { name: 'Apagar o rascunho' })).toBeInTheDocument();
    expect(screen.getByTestId('bot-delete-body')).toHaveTextContent('não pode ser desfeito');
    await user.click(screen.getByRole('button', { name: 'Apagar rascunho' }));

    await waitFor(() => expect(onDeleted).toHaveBeenCalledWith(result));
  });

  it('REFUSED for an ACTIVE bot: "Ainda não dá para excluir" with "Parar o bot", without calling the api', async () => {
    const user = userEvent.setup();
    const api = fakeApi();
    const { onStop } = renderDialog(api, bot({ state: 'ACTIVE', deletionKind: 'REFUSED' }));

    expect(screen.getByRole('dialog', { name: 'Ainda não dá para excluir' })).toBeInTheDocument();
    expect(screen.getByTestId('bot-delete-refused')).toHaveTextContent(
      'O bot está ativo. Pare o bot para poder excluí-lo.',
    );
    await user.click(screen.getByTestId('bot-delete-stop'));

    expect(onStop).toHaveBeenCalledTimes(1);
    expect(api.deleteBot).not.toHaveBeenCalled();
  });

  describe('a REAL bot (261201-bot-delete-discovery U4, F5; BR5.1, AC2.3.2, AC4.3.2)', () => {
    function refusedWith(reason: string, state = 'STOPPED', openPositions = 0) {
      return fakeApi({
        deleteBot: jest.fn(async () => {
          throw new ApiError(
            409,
            'BOT_DELETE_NOT_ALLOWED',
            reason,
            'c-real',
            [],
            [],
            undefined,
            undefined,
            undefined,
            { state, openPositions },
          );
        }),
      });
    }

    function renderReal(api: jest.Mocked<GuestApi>, target: DeletableBot) {
      tokenStore.set('access-token-value');
      const onClosePositions = jest.fn();
      const onStop = jest.fn();
      render(
        <Providers api={api}>
          <DeleteBotDialog
            bot={target}
            onClose={jest.fn()}
            onDeleted={jest.fn()}
            onStop={onStop}
            onClosePositions={onClosePositions}
            newKey={() => KEY}
          />
        </Providers>,
      );
      return { onClosePositions, onStop };
    }

    it('ACTIVE says the text of the U2 and offers to stop the bot', async () => {
      const user = userEvent.setup();
      const { onStop } = renderReal(
        fakeApi(),
        bot({ market: 'REAL', state: 'ACTIVE', deletionKind: 'REFUSED' }),
      );

      expect(screen.getByTestId('bot-delete-refused')).toHaveTextContent(
        'O bot está ativo. Pare o bot para poder excluí-lo.',
      );
      expect(screen.queryByTestId('bot-delete-close-positions')).toBeNull();
      await user.click(screen.getByTestId('bot-delete-stop'));
      expect(onStop).toHaveBeenCalledTimes(1);
    });

    it('OPEN_POSITION says it still has tokens and offers "Encerrar posições"', async () => {
      const user = userEvent.setup();
      const { onClosePositions } = renderReal(
        refusedWith('OPEN_POSITION', 'STOPPED', 1),
        bot({ market: 'REAL' }),
      );

      await user.click(screen.getByTestId('bot-delete-confirm'));

      expect(await screen.findByTestId('bot-delete-refused')).toHaveTextContent(
        'Este bot ainda tem tokens. Encerre as posições antes de excluir.',
      );
      const close = screen.getByTestId('bot-delete-close-positions');
      expect(close).toHaveTextContent('Encerrar posições');
      await user.click(close);
      expect(onClosePositions).toHaveBeenCalledTimes(1);
    });

    it('CLOSE_PENDING says the positions are being sold and offers "Ver encerramento"', async () => {
      const user = userEvent.setup();
      renderReal(refusedWith('CLOSE_PENDING'), bot({ market: 'REAL' }));

      await user.click(screen.getByTestId('bot-delete-confirm'));

      expect(await screen.findByTestId('bot-delete-refused')).toHaveTextContent(
        'As posições deste bot estão sendo vendidas.',
      );
      expect(screen.getByTestId('bot-delete-close-positions')).toHaveTextContent(
        'Ver encerramento',
      );
    });

    it('ORDER_IN_PROGRESS asks to try again in a few minutes, without another action', async () => {
      const user = userEvent.setup();
      renderReal(refusedWith('ORDER_IN_PROGRESS'), bot({ market: 'REAL' }));

      await user.click(screen.getByTestId('bot-delete-confirm'));

      expect(await screen.findByTestId('bot-delete-refused')).toHaveTextContent(
        'O bot ainda tem uma ordem em andamento. Tente em alguns minutos.',
      );
      expect(screen.queryByTestId('bot-delete-close-positions')).toBeNull();
      expect(screen.queryByTestId('bot-delete-stop')).toBeNull();
    });

    it('a 503 POSITIONS_UNAVAILABLE says the positions could not be read and keeps the key', async () => {
      const user = userEvent.setup();
      const api = fakeApi({
        deleteBot: jest.fn(async () => {
          throw new ApiError(503, 'POSITIONS_UNAVAILABLE');
        }),
      });
      renderReal(api, bot({ market: 'REAL' }));

      await user.click(screen.getByTestId('bot-delete-confirm'));

      expect(await screen.findByTestId('bot-delete-error')).toHaveTextContent(
        'Não foi possível ler as posições do bot agora. Tente de novo.',
      );
      await user.click(screen.getByTestId('bot-delete-confirm'));
      expect(api.deleteBot).toHaveBeenLastCalledWith(BOT_ID, KEY);
    });

    it('a PAPER bot with an open position never offers "Encerrar posições"', async () => {
      const user = userEvent.setup();
      renderReal(refusedWith('OPEN_POSITION', 'STOPPED', 1), bot({ market: 'PAPER' }));

      await user.click(screen.getByTestId('bot-delete-confirm'));

      expect(await screen.findByTestId('bot-delete-refused')).toHaveTextContent(
        'O bot tem 1 posição aberta que não pode ser encerrada por esta tela.',
      );
      expect(screen.queryByTestId('bot-delete-close-positions')).toBeNull();
    });
  });

  it('a 409 refusal of the server switches to the refused variant: CLOSING_PENDING with the positions left', async () => {
    const user = userEvent.setup();
    const api = fakeApi({
      deleteBot: jest.fn(async () => {
        throw new ApiError(
          409,
          'BOT_DELETE_NOT_ALLOWED',
          'STATE_CLOSING_PENDING',
          'c1',
          [],
          [],
          undefined,
          undefined,
          undefined,
          {
            state: 'CLOSING_PENDING',
            openPositions: 2,
          },
        );
      }),
    });
    renderDialog(api);

    await user.click(screen.getByTestId('bot-delete-confirm'));

    expect(await screen.findByTestId('bot-delete-refused')).toHaveTextContent(
      'As posições do bot estão sendo encerradas automaticamente. Faltam 2 posições.',
    );
    expect(screen.queryByTestId('bot-delete-stop')).toBeNull();
  });

  it('STOPPED with an open position (after the anonymization) says it cannot be closed here', async () => {
    const user = userEvent.setup();
    const api = fakeApi({
      deleteBot: jest.fn(async () => {
        throw new ApiError(
          409,
          'BOT_DELETE_NOT_ALLOWED',
          'OPEN_POSITION',
          'c2',
          [],
          [],
          undefined,
          undefined,
          undefined,
          {
            state: 'STOPPED',
            openPositions: 1,
          },
        );
      }),
    });
    renderDialog(api);

    await user.click(screen.getByTestId('bot-delete-confirm'));

    expect(await screen.findByTestId('bot-delete-refused')).toHaveTextContent(
      'O bot tem 1 posição aberta que não pode ser encerrada por esta tela.',
    );
  });

  it('a 409 BOT_CONFLICT says the bot changed and the retry keeps the same key', async () => {
    const user = userEvent.setup();
    const deleteBot = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(409, 'BOT_CONFLICT'))
      .mockResolvedValueOnce({ outcome: 'MARKED', undoDeadline: '2026-12-03T12:00:15Z' });
    const api = fakeApi({ deleteBot });
    const { onDeleted } = renderDialog(api);

    await user.click(screen.getByTestId('bot-delete-confirm'));
    expect(await screen.findByTestId('bot-delete-error')).toHaveTextContent(
      'Este bot mudou enquanto você confirmava. Atualize e tente de novo.',
    );
    await user.click(screen.getByRole('button', { name: 'Tentar de novo' }));

    await waitFor(() => expect(onDeleted).toHaveBeenCalledTimes(1));
    expect(deleteBot.mock.calls.map((call) => call[1])).toEqual([KEY, KEY]);
  });

  it('a 404 right after a success of this tab is "já excluído" and goes on as a success', async () => {
    const user = userEvent.setup();
    rememberDeleted(BOT_ID);
    const api = fakeApi({
      deleteBot: jest.fn(async () => {
        throw new ApiError(404, 'NOT_FOUND');
      }),
    });
    const { onDeleted } = renderDialog(api);

    await user.click(screen.getByTestId('bot-delete-confirm'));

    await waitFor(() =>
      expect(onDeleted).toHaveBeenCalledWith(
        { outcome: 'HARD_DELETED', undoDeadline: null },
        'Este bot já foi excluído.',
      ),
    );
  });

  it('while "Excluindo…" Esc does not close and the buttons are disabled', async () => {
    const user = userEvent.setup();
    let finish: (value: { outcome: 'MARKED'; undoDeadline: string }) => void = () => undefined;
    const api = fakeApi({
      deleteBot: jest.fn(
        () =>
          new Promise<{ outcome: 'MARKED'; undoDeadline: string }>((resolve) => {
            finish = resolve;
          }),
      ),
    });
    const { onClose, onDeleted } = renderDialog(api);

    await user.click(screen.getByTestId('bot-delete-confirm'));
    expect(screen.getByTestId('bot-delete-confirm')).toHaveTextContent('Excluindo…');
    expect(screen.getByTestId('bot-delete-confirm')).toBeDisabled();
    await user.keyboard('{Escape}');

    expect(onClose).not.toHaveBeenCalled();
    finish({ outcome: 'MARKED', undoDeadline: '2026-12-03T12:00:15Z' });
    await waitFor(() => expect(onDeleted).toHaveBeenCalledTimes(1));
  });

  it('Esc closes the dialog when nothing is pending, and a network failure offers the retry', async () => {
    const user = userEvent.setup();
    const api = fakeApi({
      deleteBot: jest.fn(async () => {
        throw new ApiError(0, 'NETWORK');
      }),
    });
    const { onClose } = renderDialog(api);

    await user.click(screen.getByTestId('bot-delete-confirm'));
    expect(await screen.findByTestId('bot-delete-error')).toHaveTextContent(
      'Não foi possível excluir agora. Tente de novo.',
    );
    await user.keyboard('{Escape}');

    expect(onClose).toHaveBeenCalledTimes(1);
  });
});
