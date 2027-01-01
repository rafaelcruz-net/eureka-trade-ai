import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ADMIN_NAV_ITEMS } from '@/features/layout/AdminNav';
import { AdminShell } from '@/features/layout/AdminShell';
import { UsersPage } from '@/features/users/UsersPage';
import type { Registration, UserPage, UserRow, UserSearch } from '@/lib/api/admin-api';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { Providers, fakeAdminApi } from '@/test-support';

const text = messages.users;
const dialogText = text.dialog;
const WALLET = 'Tst1111111111111111111111111111111111119xYz';

function user(id: string, overrides: Partial<UserRow> = {}): UserRow {
  return {
    userId: id,
    walletAddress: WALLET,
    createdAt: '2026-12-29T12:00:00Z',
    state: 'ACTIVE',
    registration: {
      fullName: `Pessoa ${id}`,
      email: `${id}@example.test`,
      country: 'BR',
      age: 36,
      cpfMasked: '***.000.001-**',
    },
    ...overrides,
  };
}

const page = (items: UserRow[], nextCursor: string | null = null): UserPage => ({
  items,
  nextCursor,
});

const REGISTRATION: Registration = {
  fullName: 'Pessoa u-1',
  email: 'u-1@example.test',
  country: 'BR',
  birthDate: '1990-12-31',
  cpfMasked: '***.000.001-**',
  version: 3,
};

type Overrides = Parameters<typeof fakeAdminApi>[0];

/** The screen with the given answers, one per reading; the last one repeats. */
async function open(answers: Array<UserPage | Error>, overrides: Overrides = {}) {
  const searchUsers = jest.fn(async (search: UserSearch) => {
    void search;
    const answer = answers.length > 1 ? answers.shift()! : answers[0]!;
    if (answer instanceof Error) {
      throw answer;
    }
    return answer;
  });
  const api = fakeAdminApi({
    searchUsers,
    getUserRegistration: jest.fn(async () => REGISTRATION),
    ...overrides,
  });
  const view = render(
    <Providers api={api}>
      <AdminShell title={text.title} titleId="users-title">
        <UsersPage timeZone="UTC" />
      </AdminShell>
    </Providers>,
  );
  await screen.findByTestId('users-page');
  return { api, view };
}

const row = (id: string) => screen.findByTestId(`users-row-${id}`);
const cell = async (id: string, testId: string) => within(await row(id)).getByTestId(testId);
const lastSearch = (api: ReturnType<typeof fakeAdminApi>) =>
  api.searchUsers.mock.calls.at(-1)![0] as UserSearch;

function pending<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((onResolve) => {
    resolve = onResolve;
  });
  return { promise, resolve };
}

beforeEach(() => {
  tokenStore.clear();
  localStorage.clear();
  sessionStorage.clear();
});

/** 261229-cadastro-usuario U6 (US5.1, US5.2; BR6.2, BR6.4; boards 14 and 15). */
describe('the list of users', () => {
  it('has its item in the menu, after the waitlist and before the kill switch', () => {
    const hrefs = ADMIN_NAV_ITEMS.map((item) => item.href);
    const at = hrefs.indexOf('/usuarios');

    expect(hrefs.slice(at - 1, at + 2)).toEqual(['/lista-de-espera', '/usuarios', '/kill-switch']);
    expect(ADMIN_NAV_ITEMS[at]).toMatchObject({ label: 'Usuários', testId: 'admin-nav-users' });
  });

  it('shows the person, the masked CPF, the short wallet and the situation', async () => {
    const { api } = await open([page([user('u-1')])]);

    expect(await cell('u-1', 'users-person')).toHaveTextContent('Pessoa u-1u-1@example.test');
    expect(await cell('u-1', 'users-country')).toHaveTextContent('Brasil36 anos');
    expect(await cell('u-1', 'users-cpf')).toHaveTextContent('***.000.001-**');
    expect(await cell('u-1', 'users-wallet')).toHaveTextContent('Tst1…9xYzentrou em 29/12/2026');
    expect(await cell('u-1', 'users-state-badge')).toHaveTextContent('Ativa');
    expect(document.body.textContent).not.toContain(WALLET);
    expect(screen.getByRole('region', { name: text.tableLabel })).toHaveAttribute('tabindex', '0');
    expect(screen.getByTestId('users-count')).toHaveTextContent('1 usuário na tela.');
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(lastSearch(api)).toEqual({ limit: 50 });
  });

  it('says what is missing in a row without a registration and never offers to correct it', async () => {
    await open([
      page([
        user('pending', { state: 'REGISTRATION_PENDING', registration: null }),
        user('refused', { state: 'REGISTRATION_REFUSED', registration: null }),
        user('off', { registration: null }),
        user('abroad', {
          registration: { ...user('x').registration!, country: 'PT', cpfMasked: null },
        }),
      ]),
    ]);

    expect(await cell('pending', 'users-person')).toHaveTextContent('Sem cadastro');
    expect(await cell('pending', 'users-country')).toHaveTextContent('—');
    expect(await cell('pending', 'users-cpf')).toHaveTextContent('cadastro pendente');
    expect(await cell('refused', 'users-cpf')).toHaveTextContent('cadastro recusado');
    expect(await cell('refused', 'users-state-badge')).toHaveTextContent('Cadastro recusado');
    expect(await cell('off', 'users-cpf')).toHaveTextContent('sem cadastro');
    expect(await cell('abroad', 'users-cpf')).toHaveTextContent('sem CPF (mora fora)');
    expect(screen.getAllByRole('button', { name: /^Corrigir/ })).toHaveLength(1);
  });

  it('shows a name as text, with its markup and its invisible characters in sight', async () => {
    const tricky = user('u-1');
    tricky.registration = { ...tricky.registration!, fullName: '<b>Ana</b>\u202e Teste' };
    await open([page([tricky])]);

    expect(await cell('u-1', 'users-person')).toHaveTextContent('<b>Ana</b>\ufffd Teste');
    expect(screen.getByTestId('users-correct-u-1')).toHaveAccessibleName(
      'Corrigir o cadastro de <b>Ana</b>\ufffd Teste',
    );
  });

  it('searches only on the button or Enter, with the filter, and keeps the term out of the address', async () => {
    const { api } = await open([page([user('u-1')])]);
    await row('u-1');
    const user_ = userEvent.setup();

    await user_.type(screen.getByTestId('users-term'), ' marcador ');
    await user_.selectOptions(screen.getByTestId('users-state'), 'REGISTRATION_PENDING');
    expect(api.searchUsers).toHaveBeenCalledTimes(1);
    await user_.click(screen.getByTestId('users-search'));

    await waitFor(() => expect(api.searchUsers).toHaveBeenCalledTimes(2));
    expect(lastSearch(api)).toEqual({ limit: 50, state: 'REGISTRATION_PENDING', term: 'marcador' });
    await row('u-1');
    await user_.type(screen.getByTestId('users-term'), '{Enter}');
    await waitFor(() => expect(api.searchUsers).toHaveBeenCalledTimes(3));
    expect(window.location.href).not.toContain('marcador');
    expect(localStorage).toHaveLength(0);
    expect(sessionStorage).toHaveLength(0);
  });

  it('offers the situations of today only', async () => {
    await open([page([])]);

    expect(
      within(screen.getByTestId('users-state'))
        .getAllByRole('option')
        .map((option) => option.textContent),
    ).toEqual(['Todas', 'Ativa', 'Cadastro pendente', 'Cadastro recusado', 'Bloqueada']);
  });

  it('refuses a term too short without asking the API, with the focus on the field', async () => {
    const { api } = await open([page([user('u-1')])]);
    await row('u-1');

    await userEvent.type(screen.getByTestId('users-term'), 'a{Enter}');

    expect(screen.getByTestId('users-term-error')).toHaveTextContent(text.termTooShort);
    expect(screen.getByTestId('users-term')).toHaveFocus();
    expect(screen.getByTestId('users-term')).toHaveAccessibleDescription(text.termTooShort);
    expect(api.searchUsers).toHaveBeenCalledTimes(1);
  });

  it('adds the next page of what is on the screen, not of what was typed after', async () => {
    const { api } = await open([page([user('u-1')], 'c-1'), page([user('u-2')])]);
    await row('u-1');
    expect(screen.getByTestId('users-count')).toHaveTextContent('1 usuário na tela. Há mais.');
    await userEvent.type(screen.getByTestId('users-term'), 'outro');

    await userEvent.click(screen.getByTestId('users-more'));

    await row('u-2');
    await row('u-1');
    expect(lastSearch(api)).toEqual({ limit: 50, cursor: 'c-1' });
    expect(screen.queryByTestId('users-more')).not.toBeInTheDocument();
    expect(screen.getByTestId('users-count')).toHaveTextContent('2 usuários na tela.');
  });

  it('keeps only the answer of the last request', async () => {
    const slow = pending<UserPage>();
    const searchUsers = jest
      .fn()
      .mockReturnValueOnce(slow.promise)
      .mockResolvedValue(page([user('new')]));
    await open([page([])], { searchUsers });

    await userEvent.type(screen.getByTestId('users-term'), 'novo{Enter}');
    await row('new');
    await act(async () => slow.resolve(page([user('old')])));

    expect(screen.queryByTestId('users-row-old')).not.toBeInTheDocument();
  });

  it('says that nobody entered yet and shows the way to the invitations', async () => {
    await open([page([])]);

    expect(await screen.findByRole('heading', { name: text.emptyTitle })).toBeInTheDocument();
    expect(screen.getByTestId('users-issue-invite')).toHaveAttribute('href', '/convites');
  });

  it('says that nobody was found and cleans the search', async () => {
    const { api } = await open([page([user('u-1')]), page([]), page([user('u-1')])]);
    await row('u-1');
    await userEvent.type(screen.getByTestId('users-term'), 'ninguem{Enter}');
    expect(await screen.findByRole('heading', { name: text.nobodyTitle })).toBeInTheDocument();

    await userEvent.click(screen.getByTestId('users-clear'));

    await row('u-1');
    expect(screen.getByTestId('users-term')).toHaveValue('');
    expect(screen.getByTestId('users-term')).toHaveFocus();
    expect(lastSearch(api)).toEqual({ limit: 50 });
  });

  it('says that the list did not come and tries again', async () => {
    await open([new ApiError(503, 'X'), page([user('u-1')])]);
    expect(await screen.findByRole('alert')).toHaveTextContent(text.error);

    await userEvent.click(screen.getByTestId('users-retry'));

    await row('u-1');
    expect(screen.queryByTestId('users-error')).not.toBeInTheDocument();
  });
});

/** 261229-cadastro-usuario U6 (US5.3; BR6.3; boards 16 and 18). */
describe('the correction dialog', () => {
  async function openDialog(answers: Array<UserPage | Error>, overrides: Overrides = {}) {
    const opened = await open(answers, overrides);
    await row('u-1');
    await userEvent.click(screen.getByTestId('users-correct-u-1'));
    return opened;
  }
  const field = (name: string) => screen.getByTestId(`correct-${name}`);
  async function ready() {
    await screen.findByTestId('correct-save');
  }
  async function saveWith(reason = 'Pedido da pessoa') {
    if (reason) {
      await userEvent.type(field('reason'), reason);
    }
    await userEvent.click(field('save'));
  }

  it('reads the registration, shows the CPF masked and starts in the first field', async () => {
    const { api } = await openDialog([page([user('u-1')])]);
    await ready();

    expect(api.getUserRegistration).toHaveBeenCalledWith('u-1');
    expect(screen.getByRole('dialog', { name: dialogText.title })).toBeInTheDocument();
    expect(field('full-name')).toHaveFocus();
    expect(field('birth-date')).toHaveValue('31/12/1990');
    expect(field('cpf')).toHaveValue('');
    expect(field('cpf')).toHaveAccessibleDescription(
      'Atual: ***.000.001-**. Deixe em branco para manter.',
    );
    expect(field('reason')).toHaveAccessibleDescription(dialogText.reasonHelp);
  });

  it('saves, shows the row as the API has it now and gives the focus back', async () => {
    const fresh = user('u-1');
    fresh.registration = { ...fresh.registration!, fullName: 'Pessoa Corrigida' };
    const { api } = await openDialog([page([user('u-1'), user('u-2')]), page([fresh])]);
    await ready();
    await userEvent.clear(field('full-name'));
    await userEvent.type(field('full-name'), 'Pessoa Corrigida');
    await saveWith();

    await waitFor(() =>
      expect(screen.getByTestId('users-row-u-1')).toHaveTextContent('Pessoa Corrigida'),
    );
    expect(api.correctUserRegistration).toHaveBeenCalledWith(
      'u-1',
      {
        fullName: 'Pessoa Corrigida',
        email: 'u-1@example.test',
        country: 'BR',
        birthDate: '1990-12-31',
        version: 3,
        reason: 'Pedido da pessoa',
      },
      'key-1',
    );
    expect(screen.queryByTestId('correct-dialog')).not.toBeInTheDocument();
    expect(screen.getByTestId('users-notice')).toHaveTextContent(text.corrected);
    expect(screen.getByTestId('users-correct-u-1')).toHaveFocus();
    expect(screen.getByTestId('users-row-u-2')).toBeInTheDocument();
  });

  it('asks for the reason before calling the API', async () => {
    const { api } = await openDialog([page([user('u-1')])]);
    await ready();
    await saveWith('');

    expect(field('reason-error')).toHaveTextContent('Escreva o motivo.');
    expect(field('reason')).toHaveFocus();
    expect(api.correctUserRegistration).not.toHaveBeenCalled();
  });

  it.each([
    ['UNDERAGE', 422, 'birth-date', dialogText.errors.underage],
    ['CPF_ALREADY_REGISTERED', 409, 'cpf', dialogText.errors.cpfInUse],
  ])('%s stays beside its field and nothing closes', async (code, status, name, message) => {
    await openDialog([page([user('u-1')])], {
      correctUserRegistration: jest.fn(async () => {
        throw new ApiError(status, code);
      }),
    });
    await ready();
    await saveWith();

    expect(await screen.findByTestId(`correct-${name}-error`)).toHaveTextContent(message);
    expect(field(name)).toHaveFocus();
    expect(field('reason')).toHaveValue('Pedido da pessoa');
  });

  it('puts the refusals of the API in their fields', async () => {
    await openDialog([page([user('u-1')])], {
      correctUserRegistration: jest.fn(async () => {
        throw Object.assign(new ApiError(422, 'VALIDATION_FAILED'), {
          fields: [
            { field: 'email', message: 'x' },
            { field: 'cpf', message: 'x' },
          ],
        });
      }),
    });
    await ready();
    await saveWith();

    expect(await screen.findByTestId('correct-summary')).toHaveTextContent('Confira 2 campos.');
    expect(field('email')).toHaveFocus();
    expect(field('cpf-error')).toHaveTextContent(dialogText.errors.cpfMissing);
  });

  it('a conflict shows the current data, cleans the CPF, keeps the reason and saves with the new version', async () => {
    const now: Registration = { ...REGISTRATION, fullName: 'Pessoa Mudada', version: 4 };
    const { api } = await openDialog([page([user('u-1')])], {
      getUserRegistration: jest.fn().mockResolvedValueOnce(REGISTRATION).mockResolvedValue(now),
      correctUserRegistration: jest
        .fn()
        .mockRejectedValueOnce(new ApiError(409, 'REGISTRATION_CHANGED'))
        .mockResolvedValue(undefined),
    });
    await ready();
    await userEvent.type(field('cpf'), '00000000191');
    await saveWith();

    expect(await screen.findByTestId('correct-changed')).toHaveTextContent(dialogText.changedTitle);
    expect(field('current')).toHaveTextContent('Pessoa Mudada');
    expect(field('full-name')).toHaveValue('Pessoa Mudada');
    expect(field('full-name')).toHaveFocus();
    expect(field('cpf')).toHaveValue('');
    expect(field('reason')).toHaveValue('Pedido da pessoa');

    await userEvent.click(field('save'));
    await waitFor(() => expect(api.correctUserRegistration).toHaveBeenCalledTimes(2));
    expect(api.correctUserRegistration.mock.calls[1]![1]).toMatchObject({ version: 4 });
    expect(api.correctUserRegistration.mock.calls[1]![2]).toBe('key-2');
  });

  it('a failure keeps what was typed and repeats with the same key while nothing changes', async () => {
    const { api } = await openDialog([page([user('u-1')])], {
      correctUserRegistration: jest.fn(async () => {
        throw new ApiError(503, 'X');
      }),
    });
    await ready();
    await saveWith();
    expect(await screen.findByTestId('correct-failed')).toHaveTextContent(dialogText.failedTitle);
    expect(field('save')).toHaveFocus();
    expect(field('reason')).toHaveValue('Pedido da pessoa');

    await userEvent.click(field('save'));
    await waitFor(() => expect(api.correctUserRegistration).toHaveBeenCalledTimes(2));
    await userEvent.type(field('reason'), '!');
    await userEvent.click(field('save'));
    await waitFor(() => expect(api.correctUserRegistration).toHaveBeenCalledTimes(3));

    expect(api.correctUserRegistration.mock.calls.map((call) => call[2])).toEqual([
      'key-1',
      'key-1',
      'key-2',
    ]);
  });

  it('an account that left while it was corrected closes the dialog and reads the list again', async () => {
    const { api } = await openDialog([page([user('u-1')]), page([user('u-2')])], {
      correctUserRegistration: jest.fn(async () => {
        throw new ApiError(404, 'USER_NOT_FOUND');
      }),
    });
    await ready();
    await saveWith();

    await row('u-2');
    expect(screen.queryByTestId('correct-dialog')).not.toBeInTheDocument();
    expect(screen.getByTestId('users-notice')).toHaveTextContent(text.gone);
    expect(api.searchUsers).toHaveBeenCalledTimes(2);
  });

  it('an account that had left says so and the list is read again on closing', async () => {
    await openDialog([page([user('u-1')]), page([user('u-2')])], {
      getUserRegistration: jest.fn(async () => {
        throw new ApiError(404, 'USER_NOT_FOUND');
      }),
    });

    expect(await screen.findByTestId('correct-gone')).toHaveTextContent(text.gone);
    await userEvent.click(field('cancel'));
    await row('u-2');
  });

  it('a registration that did not come can be read again', async () => {
    await openDialog([page([user('u-1')])], {
      getUserRegistration: jest
        .fn()
        .mockRejectedValueOnce(new ApiError(503, 'X'))
        .mockResolvedValue(REGISTRATION),
    });
    expect(await screen.findByTestId('correct-load-error')).toHaveTextContent(dialogText.loadError);

    await userEvent.click(field('retry'));

    await ready();
    expect(field('full-name')).toHaveValue('Pessoa u-1');
  });

  it('Esc closes without saving, returns the focus and leaves nothing in the browser', async () => {
    const { api, view } = await openDialog([page([user('u-1')])]);
    await ready();
    await userEvent.type(field('reason'), 'marcador do motivo{Escape}');

    expect(screen.queryByTestId('correct-dialog')).not.toBeInTheDocument();
    expect(screen.getByTestId('users-correct-u-1')).toHaveFocus();
    expect(api.correctUserRegistration).not.toHaveBeenCalled();
    expect(localStorage).toHaveLength(0);
    expect(sessionStorage).toHaveLength(0);
    expect(view.container.querySelectorAll('[style]')).toHaveLength(0);
  });
});
