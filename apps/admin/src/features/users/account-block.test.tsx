import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { badgeVariants } from '@/components/ui/badge';
import { AdminShell } from '@/features/layout/AdminShell';
import { UsersPage } from '@/features/users/UsersPage';
import { adminApi, type UserRow } from '@/lib/api/admin-api';
import { ApiError, type ApiClient } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { Providers, fakeAdminApi } from '@/test-support';

/**
 * 261229-cadastro-usuario U7, Step 12, written right after the screen (US6.1; BR6.2, BR7.2; NFR2.5, NFR9.1 to NFR9.4;
 * boards 14 and 16): the block and the unblock of an account in "Usuários".
 */
const text = messages.users;
const WALLET = 'Tst1111111111111111111111111111111111119xYz';
const REASON = 'Motivo interno de teste';

const active: UserRow = {
  userId: 'u-1',
  walletAddress: WALLET,
  createdAt: '2026-12-29T12:00:00Z',
  state: 'ACTIVE',
  registration: {
    fullName: 'Pessoa u-1',
    email: 'u-1@example.test',
    country: 'BR',
    age: 36,
    cpfMasked: '***.000.001-**',
  },
};
const blocked: UserRow = { ...active, state: 'BLOCKED' };

type Overrides = Parameters<typeof fakeAdminApi>[0];

/** The screen with one answer per reading; the last one repeats. */
async function open(readings: UserRow[][], overrides: Overrides = {}) {
  const searchUsers = jest.fn(async () => ({
    items: readings.length > 1 ? readings.shift()! : readings[0]!,
    nextCursor: null,
  }));
  const api = fakeAdminApi({ searchUsers, ...overrides });
  render(
    <Providers api={api}>
      <AdminShell title={text.title} titleId="users-title">
        <UsersPage timeZone="UTC" />
      </AdminShell>
    </Providers>,
  );
  await screen.findByTestId('users-table');
  return api;
}

const button = (action: 'block' | 'unblock', id = 'u-1') =>
  screen.getByTestId(`users-${action}-${id}`);
const reason = () => screen.getByTestId('block-reason');
const confirm = () => userEvent.click(screen.getByTestId('block-confirm'));

async function openDialog(row: UserRow, readings: UserRow[][] = [], overrides: Overrides = {}) {
  const api = await open([[row], ...readings], overrides);
  await userEvent.click(button(row.state === 'BLOCKED' ? 'unblock' : 'block'));
  return api;
}

beforeEach(() => {
  tokenStore.clear();
  localStorage.clear();
  sessionStorage.clear();
});

describe('the rows', () => {
  it('have one of the two buttons, with the name of the person, next to the correction', async () => {
    await open([
      [active, { ...blocked, userId: 'u-2' }, { ...active, userId: 'u-3', registration: null }],
    ]);

    expect(button('block')).toHaveAccessibleName('Bloquear a conta de Pessoa u-1');
    expect(screen.queryByTestId('users-unblock-u-1')).not.toBeInTheDocument();
    expect(button('unblock', 'u-2')).toHaveAccessibleName('Desbloquear a conta de Pessoa u-1');
    expect(screen.queryByTestId('users-block-u-2')).not.toBeInTheDocument();
    expect(screen.getByTestId('users-correct-u-2')).toBeInTheDocument();
    expect(button('block', 'u-3')).toHaveAccessibleName('Bloquear a conta de Tst1…9xYz');
    expect(screen.queryByTestId('users-correct-u-3')).not.toBeInTheDocument();
  });

  it('say "Bloqueada" in the error badge, and what is missing without a registration', async () => {
    await open([[blocked, { ...blocked, userId: 'u-2', registration: null }]]);

    const badge = within(screen.getByTestId('users-row-u-1')).getByTestId('users-state-badge');
    expect(badge).toHaveTextContent('Bloqueada');
    expect(badge.className).toContain(badgeVariants({ variant: 'error' }));
    expect(screen.getByTestId('users-row-u-2')).toHaveTextContent('sem cadastro');
  });

  it('can be filtered by the blocked ones', async () => {
    const api = await open([[blocked]]);

    await userEvent.selectOptions(screen.getByTestId('users-state'), 'Bloqueada');
    await userEvent.click(screen.getByTestId('users-search'));

    await waitFor(() =>
      expect(api.searchUsers).toHaveBeenLastCalledWith({ limit: 50, state: 'BLOCKED' }),
    );
  });
});

describe('the block', () => {
  it('asks in an alert dialog, says what goes on and starts in the reason', async () => {
    await openDialog(active);

    const dialog = screen.getByRole('alertdialog', { name: 'Bloquear a conta de Pessoa u-1?' });
    expect(dialog).toHaveAccessibleDescription(
      'O saque continua disponível. Os bots param de comprar, as saídas automáticas continuam e a pessoa ainda pode vender.',
    );
    expect(reason()).toHaveFocus();
    expect(screen.getByLabelText('Motivo (uso interno)')).toBe(reason());
    expect(reason()).toHaveAccessibleDescription(
      'A pessoa não vê o motivo. Não escreva CPF nem outros dados pessoais.',
    );
    expect(screen.getByTestId('block-confirm')).toHaveTextContent('Bloquear conta');
  });

  it('blocks, says so, shows the row as it is now and leaves the focus in the button that took its place', async () => {
    const api = await openDialog(active, [[blocked]]);
    await userEvent.type(reason(), `  ${REASON} `);
    await confirm();

    await waitFor(() => expect(button('unblock')).toHaveFocus());
    expect(api.blockUser.mock.calls).toEqual([['u-1', REASON, 'key-1']]);
    expect(api.unblockUser).not.toHaveBeenCalled();
    expect(api.searchUsers).toHaveBeenLastCalledWith({ term: WALLET, limit: 1 });
    expect(screen.getByTestId('users-notice')).toHaveTextContent('Conta bloqueada.');
    expect(screen.getByTestId('users-state-badge')).toHaveTextContent('Bloqueada');
    expect(screen.queryByTestId('block-dialog')).not.toBeInTheDocument();
    expect(document.body.innerHTML).not.toContain(REASON);
  });

  it.each([
    ['', text.dialog.errors.reasonMissing],
    ['   ', text.dialog.errors.reasonMissing],
    ['á'.repeat(501), text.dialog.errors.reasonTooLong],
  ])('refuses a reason that is empty or too long without asking the API', async (typed, error) => {
    const api = await openDialog(active);
    if (typed) {
      await userEvent.click(reason());
      await userEvent.paste(typed);
    }
    await confirm();

    expect(screen.getByTestId('block-reason-error')).toHaveTextContent(error);
    expect(reason()).toHaveFocus();
    expect(reason()).toBeInvalid();
    expect(api.blockUser).not.toHaveBeenCalled();
  });

  it('takes 500 characters, counted as the API counts them', async () => {
    const api = await openDialog(active, [[blocked]]);
    await userEvent.click(reason());
    await userEvent.paste('\u{1F600}'.repeat(500));
    await confirm();

    await waitFor(() => expect(api.blockUser).toHaveBeenCalledTimes(1));
  });

  it('puts the refusal of a reason with a CPF in the field', async () => {
    await openDialog(active, [], {
      blockUser: jest.fn(async () => {
        throw new ApiError(422, 'VALIDATION_FAILED', undefined, [
          { field: 'reason', message: 'invalid' },
        ]);
      }),
    });
    await userEvent.type(reason(), REASON);
    await confirm();

    expect(await screen.findByTestId('block-reason-error')).toHaveTextContent(
      text.dialog.errors.reasonRefused,
    );
    expect(reason()).toHaveFocus();
    expect(reason()).toHaveValue(REASON);
  });

  it('says that an administrator cannot be blocked', async () => {
    await openDialog(active, [], {
      blockUser: jest.fn(async () => {
        throw new ApiError(409, 'ADMIN_ACCOUNT_NOT_BLOCKABLE');
      }),
    });
    await userEvent.type(reason(), REASON);
    await confirm();

    const alert = await screen.findByTestId('block-failed');
    expect(alert).toHaveTextContent('Uma conta de administrador não pode ser bloqueada.');
    expect(alert).not.toHaveTextContent(text.dialog.failedHelp);
  });

  it('a failure keeps the reason and repeats with the same key; another reason has another key', async () => {
    let key = 0;
    const api = await openDialog(active, [], {
      newKey: jest.fn(() => `key-${++key}`),
      blockUser: jest.fn(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }),
    });
    await userEvent.type(reason(), REASON);
    await confirm();

    expect(await screen.findByTestId('block-failed')).toHaveTextContent(
      'Não foi possível salvar.Nada mudou. Tente de novo.',
    );
    await waitFor(() => expect(screen.getByTestId('block-confirm')).toHaveFocus());
    await confirm();
    await waitFor(() => expect(api.blockUser).toHaveBeenCalledTimes(2));
    await userEvent.type(reason(), ' dois');
    await confirm();
    await waitFor(() => expect(api.blockUser).toHaveBeenCalledTimes(3));

    expect(api.blockUser.mock.calls.map((call) => call[2])).toEqual(['key-1', 'key-1', 'key-2']);
  });

  it('two clicks send once, and nothing closes the dialog while it is sending', async () => {
    let finish!: () => void;
    const api = await openDialog(active, [[blocked]], {
      blockUser: jest.fn(
        () => new Promise<undefined>((resolve) => (finish = () => resolve(undefined))),
      ),
    });
    await userEvent.type(reason(), REASON);
    await userEvent.dblClick(screen.getByTestId('block-confirm'));
    await userEvent.keyboard('{Escape}');

    expect(api.blockUser).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('block-dialog')).toBeInTheDocument();
    await act(async () => finish());
    await waitFor(() => expect(screen.queryByTestId('block-dialog')).not.toBeInTheDocument());
  });

  it('an account that left says so and reads the list again', async () => {
    const api = await openDialog(active, [[]], {
      blockUser: jest.fn(async () => {
        throw new ApiError(404, 'NOT_FOUND');
      }),
    });
    await userEvent.type(reason(), REASON);
    await confirm();

    await waitFor(() =>
      expect(screen.getByTestId('users-notice')).toHaveTextContent(
        'Esta conta não está mais na lista.',
      ),
    );
    expect(screen.queryByTestId('block-dialog')).not.toBeInTheDocument();
    expect(screen.getByTestId('users-list')).toHaveFocus();
    expect(api.searchUsers).toHaveBeenCalledTimes(2);
  });

  it('Esc and "Cancelar" change nothing, return the focus and forget the reason', async () => {
    const api = await openDialog(active);
    await userEvent.type(reason(), REASON);
    await userEvent.keyboard('{Escape}');

    await waitFor(() => expect(button('block')).toHaveFocus());
    await userEvent.click(button('block'));
    expect(reason()).toHaveValue('');
    await userEvent.type(reason(), REASON);
    await userEvent.click(screen.getByTestId('block-cancel'));

    await waitFor(() => expect(button('block')).toHaveFocus());
    expect(api.blockUser).not.toHaveBeenCalled();
    expect(localStorage).toHaveLength(0);
    expect(sessionStorage).toHaveLength(0);
    expect(window.location.href).not.toContain('Motivo');
  });
});

describe('the unblock', () => {
  it('asks in a plain dialog, says that the bots wait, and gives the account back', async () => {
    const api = await openDialog(blocked, [[active]]);

    const dialog = screen.getByRole('dialog', { name: 'Desbloquear a conta de Pessoa u-1?' });
    expect(dialog).toHaveAccessibleDescription(
      'A conta volta à situação em que estava. Os bots ficam pausados até a pessoa retomar cada um.',
    );
    expect(reason()).toHaveFocus();
    expect(reason()).not.toHaveAttribute('aria-describedby');
    await userEvent.type(reason(), REASON);
    await confirm();

    await waitFor(() => expect(button('block')).toHaveFocus());
    expect(api.unblockUser.mock.calls).toEqual([['u-1', REASON, 'key-1']]);
    expect(api.blockUser).not.toHaveBeenCalled();
    expect(screen.getByTestId('users-notice')).toHaveTextContent(
      'Conta desbloqueada. Os bots ficam pausados até a pessoa retomar.',
    );
  });

  it('also asks for a reason', async () => {
    const api = await openDialog(blocked);
    await confirm();

    expect(screen.getByTestId('block-reason-error')).toHaveTextContent('Escreva o motivo.');
    expect(api.unblockUser).not.toHaveBeenCalled();
  });
});

describe('the calls', () => {
  it.each(['block', 'unblock'] as const)('%s sends the reason only in the body', async (action) => {
    const request = jest.fn(async () => undefined);
    const api = adminApi({ request, newId: () => 'id' } as unknown as ApiClient);

    await api[action === 'block' ? 'blockUser' : 'unblockUser']('u/1', REASON, 'key-9');

    expect(request.mock.calls).toEqual([
      [
        `/api/v1/admin/users/u%2F1/${action}`,
        {
          method: 'POST',
          body: { reason: REASON },
          idempotencyKey: 'key-9',
          authenticated: true,
          retry: false,
        },
      ],
    ]);
  });
});
