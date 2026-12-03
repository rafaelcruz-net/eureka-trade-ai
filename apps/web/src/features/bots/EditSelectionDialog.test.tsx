import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { BotDetail, BotState, GuestApi } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import {
  EditSelectionButton,
  EditSelectionDialog,
  selectionEditable,
} from '@/features/bots/EditSelectionDialog';
import { BOT_ID, detail, MINT, summary } from '@/features/bots/fixtures';
import { botMessages } from '@/features/bots/messages';

const text = botMessages.discovery;

function renderDialog(
  api: jest.Mocked<GuestApi>,
  bot: BotDetail = detail({ state: 'PAUSED', version: 7 }),
) {
  tokenStore.set('access-token-value');
  const onSaved = jest.fn();
  const onCancel = jest.fn();
  render(
    <Providers api={api}>
      <EditSelectionDialog bot={bot} returnFocusTo={null} onCancel={onCancel} onSaved={onSaved} />
    </Providers>,
  );
  return { onSaved, onCancel };
}

describe('EditSelectionButton (261201-bot-delete-discovery U1, BR4.3)', () => {
  it.each<[BotState, boolean]>([
    ['VALIDATED', true],
    ['PAUSED', true],
    ['STOPPED', true],
    ['ACTIVE', false],
    ['CLOSING_PENDING', false],
  ])('in %s the edit is available: %s', (state, available) => {
    render(<EditSelectionButton state={state} busy={false} onOpen={jest.fn()} />);

    const button = screen.getByRole('button', { name: text.edit });
    expect(selectionEditable(state)).toBe(available);
    if (available) {
      expect(button).toBeEnabled();
      expect(screen.queryByTestId('bot-edit-selection-blocked')).toBeNull();
    } else {
      expect(button).toBeDisabled();
      expect(button).toHaveAccessibleDescription(text.editBlocked);
      expect(screen.getByTestId('bot-edit-selection-blocked')).toHaveTextContent(
        'Pause o bot para editar a seleção.',
      );
    }
  });

  it('does not exist for a draft, which the wizard edits', () => {
    render(<EditSelectionButton state="DRAFT" busy={false} onOpen={jest.fn()} />);

    expect(screen.queryByRole('button', { name: text.edit })).toBeNull();
  });
});

describe('EditSelectionDialog (261201-bot-delete-discovery U1, US1.4)', () => {
  it('saves the discovery with the version the screen saw', async () => {
    const user = userEvent.setup();
    const api = fakeApi({ changeBotSelection: jest.fn(async () => summary({ state: 'PAUSED' })) });
    const { onSaved } = renderDialog(api);

    expect(await screen.findByTestId('bot-selection-filter-version')).toHaveTextContent(
      'Filtro padrão (versão 1)',
    );
    await user.click(screen.getByTestId('bot-selection-save'));

    await waitFor(() => expect(onSaved).toHaveBeenCalledTimes(1));
    expect(api.changeBotSelection).toHaveBeenCalledWith(
      BOT_ID,
      { kind: 'DISCOVERY', tokens: [], rules: [] },
      7,
      expect.any(String),
    );
  });

  it('a repeated attempt reuses the key of the first one', async () => {
    const user = userEvent.setup();
    const changeBotSelection = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValueOnce(summary({ state: 'PAUSED' }));
    const api = fakeApi({ changeBotSelection });
    renderDialog(api);

    await screen.findByTestId('bot-selection-filter-version');
    await user.click(screen.getByTestId('bot-selection-save'));
    expect(await screen.findByTestId('bot-selection-notice')).toHaveTextContent(text.editError);
    await user.click(screen.getByTestId('bot-selection-save'));

    await waitFor(() => expect(changeBotSelection).toHaveBeenCalledTimes(2));
    expect(changeBotSelection.mock.calls[0]?.[3]).toBe(changeBotSelection.mock.calls[1]?.[3]);
  });

  it('says when the bot changed on the server and when its state forbids the edit', async () => {
    const user = userEvent.setup();
    const changeBotSelection = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(409, 'BOT_CONFLICT'))
      .mockRejectedValueOnce(new ApiError(409, 'BOT_STATE_FORBIDS_EDIT'));
    renderDialog(fakeApi({ changeBotSelection }));

    await screen.findByTestId('bot-selection-filter-version');
    await user.click(screen.getByTestId('bot-selection-save'));
    expect(await screen.findByTestId('bot-selection-notice')).toHaveTextContent(text.editConflict);
    await user.click(screen.getByTestId('bot-selection-save'));
    await waitFor(() =>
      expect(screen.getByTestId('bot-selection-notice')).toHaveTextContent(text.editBlocked),
    );
  });

  it('shows the field errors of the server and refuses an invalid selection before sending', async () => {
    const user = userEvent.setup();
    const changeBotSelection = jest.fn(async () => {
      throw new ApiError(422, 'BOT_SELECTION_INVALID', undefined, 'c', [
        { field: 'tokenSelection.tokens', message: 'Recusado pelo servidor.' },
      ]);
    });
    renderDialog(
      fakeApi({ changeBotSelection }),
      detail({
        state: 'STOPPED',
        version: 2,
        tokenSelection: { kind: 'TOKENS', tokens: [{ chain: 'solana', mint: MINT }], rules: [] },
      }),
    );

    expect(screen.getByRole('radio', { name: text.kinds.TOKENS })).toBeChecked();
    await user.click(screen.getByTestId('bot-selection-save'));
    expect(await screen.findByTestId('bot-selection-tokens-error')).toHaveTextContent(
      'Recusado pelo servidor.',
    );

    await user.click(screen.getByTestId('bot-selection-token-remove-0'));
    expect(screen.getByTestId('bot-selection-save')).toBeDisabled();
    expect(screen.getByTestId('bot-selection-reason')).toHaveTextContent(text.tokensNeeded);
    expect(changeBotSelection).toHaveBeenCalledTimes(1);
  });

  it('refuses a repeated field of the own filters before sending', async () => {
    const user = userEvent.setup();
    const api = fakeApi();
    renderDialog(
      api,
      detail({
        state: 'VALIDATED',
        tokenSelection: {
          kind: 'CUSTOM_RULES',
          tokens: [],
          rules: [
            { field: 'HOLDERS', operator: 'GTE', value: '1' },
            { field: 'HOLDERS', operator: 'LTE', value: '9' },
          ],
        },
      }),
    );

    await user.click(screen.getByTestId('bot-selection-save'));

    expect(screen.getByTestId('bot-selection-rule-1-error')).toHaveTextContent(text.repeatedField);
    expect(api.changeBotSelection).not.toHaveBeenCalled();
  });

  it('keeps the discovery disabled for a bot of the real mode and cancels without sending', async () => {
    const user = userEvent.setup();
    const api = fakeApi();
    const { onCancel } = renderDialog(
      api,
      detail({
        state: 'PAUSED',
        market: 'REAL',
        mode: 'REAL',
        tokenSelection: { kind: 'TOKENS', tokens: [{ chain: 'solana', mint: MINT }], rules: [] },
      }),
    );

    expect(screen.getByRole('radio', { name: text.kinds.DISCOVERY })).toBeDisabled();
    await user.click(screen.getByTestId('bot-selection-cancel'));
    expect(onCancel).toHaveBeenCalledTimes(1);
    expect(api.changeBotSelection).not.toHaveBeenCalled();
  });
});
