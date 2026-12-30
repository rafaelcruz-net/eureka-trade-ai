import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { Invite, WaitlistPage as Page, WaitlistRequest } from '@/lib/api/admin-api';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { AdminShell } from '@/features/layout/AdminShell';
import { ADMIN_NAV_ITEMS } from '@/features/layout/AdminNav';
import { WaitlistPage } from '@/features/waitlist/WaitlistPage';
import { Providers, fakeAdminApi } from '@/test-support';

const text = messages.waitlist;
const NOW = Date.parse('2026-12-22T12:00:00Z');

function request(id: string, overrides: Partial<WaitlistRequest> = {}): WaitlistRequest {
  return {
    requestId: id,
    email: `${id}@example.com`,
    requestedAt: '2026-12-21T12:00:00Z',
    deleteBy: '2027-03-21T12:00:00Z',
    ...overrides,
  };
}

const page = (ids: string[], nextCursor: string | null = null): Page => ({
  items: ids.map((id) => request(id)),
  nextCursor,
});

const INVITE: Invite = {
  inviteId: 'i-1',
  tenantId: 't-1',
  status: 'PENDING',
  codeSuffix: 'Cd34',
  email: 'ana@example.com',
  createdAt: '2026-12-22T12:00:00Z',
  expiresAt: '2026-12-29T12:00:00Z',
  usedAt: null,
  revokedAt: null,
};
const ISSUED: Invite = { ...INVITE, code: 'CODIGO-COMPLETO-Cd34' };
const NOT_FOUND = new ApiError(404, 'WAITLIST_REQUEST_NOT_FOUND');

type Overrides = Parameters<typeof fakeAdminApi>[0];

/** The screen with the given pages, one per reading. */
async function open(
  pages: Array<Page | Error>,
  overrides: Overrides = {},
  now: () => number = () => NOW,
) {
  const listWaitlist = jest.fn(async () => {
    const answer = pages.length > 1 ? pages.shift()! : pages[0]!;
    if (answer instanceof Error) {
      throw answer;
    }
    return answer;
  });
  const api = fakeAdminApi({ listWaitlist, ...overrides });
  render(
    <Providers api={api}>
      <AdminShell title={text.title} titleId="waitlist-title">
        <WaitlistPage guestAppOrigin="http://localhost:3000/" timeZone="UTC" now={now} />
      </AdminShell>
    </Providers>,
  );
  await screen.findByTestId('waitlist-page');
  return api;
}

const row = (id: string) => screen.findByTestId(`waitlist-row-${id}`);
const inviteButton = (id: string) => screen.getByTestId(`waitlist-invite-${id}`);
const deleteButton = (id: string) => screen.getByTestId(`waitlist-delete-${id}`);
const title = () => screen.getByRole('heading', { level: 1 });

/** A promise resolved by the test, to look at the screen while an action runs. */
function pending<T>() {
  let resolve!: (value: T) => void;
  let reject!: (failure: unknown) => void;
  const promise = new Promise<T>((onResolve, onReject) => {
    resolve = onResolve;
    reject = onReject;
  });
  return { promise, resolve, reject };
}

function clipboard(writeText: jest.Mock) {
  Object.defineProperty(navigator, 'clipboard', { configurable: true, value: { writeText } });
  return writeText;
}

beforeEach(() => tokenStore.clear());

describe('the waitlist (US4.1; BR1.2 to BR1.6, BR4.8)', () => {
  it('shows the e-mail, the day of the request and the day it is deleted by, in the order of the API', async () => {
    await open([page(['ana', 'bia'])]);

    const first = await row('ana');
    expect(within(first).getAllByRole('cell').slice(0, 3)).toMatchObject([
      { textContent: 'ana@example.com' },
      { textContent: '21/12/2026' },
      { textContent: 'até 21/03/2027' },
    ]);
    const region = screen.getByRole('region', { name: 'Pedidos de convite' });
    expect(region).toHaveAttribute('tabindex', '0');
    expect(
      within(region)
        .getAllByRole('columnheader')
        .map((header) => header.textContent),
    ).toEqual(['E-mail', 'Pedido em', 'Apagado em', 'Ações']);
    expect(screen.getAllByTestId('waitlist-email').map((cell) => cell.textContent)).toEqual([
      'ana@example.com',
      'bia@example.com',
    ]);
    expect(screen.getByText(text.intro)).toBeInTheDocument();
  });

  it('shows the dates in the time zone of the browser', async () => {
    render(
      <Providers
        api={fakeAdminApi({
          listWaitlist: jest.fn(async () => ({
            items: [request('ana', { requestedAt: '2026-12-21T01:00:00Z' })],
            nextCursor: null,
          })),
        })}
      >
        <AdminShell title={text.title} titleId="waitlist-title">
          <WaitlistPage timeZone="America/Sao_Paulo" />
        </AdminShell>
      </Providers>,
    );

    expect(await row('ana')).toHaveTextContent('20/12/2026');
  });

  it('names each button of a row with its e-mail', async () => {
    await open([page(['ana'])]);
    await row('ana');

    expect(
      screen.getByRole('button', { name: 'Emitir convite para ana@example.com' }),
    ).toHaveTextContent('Emitir convite');
    expect(
      screen.getByRole('button', { name: 'Apagar o pedido de ana@example.com' }),
    ).toHaveTextContent('Apagar');
  });

  it('shows the loading before the first page', async () => {
    const answer = pending<Page>();
    await open([], { listWaitlist: jest.fn(() => answer.promise) });

    expect(screen.getByTestId('waitlist-loading')).toHaveTextContent(text.loading);
    await act(async () => answer.resolve(page(['ana'])));

    expect(await row('ana')).toBeInTheDocument();
    expect(screen.queryByTestId('waitlist-loading')).toBeNull();
  });

  it('explains an empty list', async () => {
    await open([page([])]);

    expect(await screen.findByTestId('waitlist-empty')).toHaveTextContent(
      'Nenhum pedido na lista de espera. Os pedidos feitos no site aparecem aqui.',
    );
    expect(screen.queryByTestId('waitlist-table')).toBeNull();
  });

  it('shows the error of the first page, and "Tentar de novo" reads from the beginning', async () => {
    const api = await open([new ApiError(503, 'SERVICE_UNAVAILABLE'), page(['ana'])]);

    expect(await screen.findByTestId('waitlist-error')).toHaveTextContent(
      'Não foi possível carregar a lista.',
    );
    await userEvent.click(screen.getByRole('button', { name: 'Tentar de novo' }));

    expect(await row('ana')).toBeInTheDocument();
    expect(screen.queryByTestId('waitlist-error')).toBeNull();
    expect(api.listWaitlist).toHaveBeenLastCalledWith(null);
  });

  it('"Carregar mais" adds the next page and leaves with the last one', async () => {
    const api = await open([page(['ana'], 'c-2'), page(['bia'])]);
    await row('ana');

    await userEvent.click(screen.getByRole('button', { name: 'Carregar mais' }));

    expect(await row('bia')).toBeInTheDocument();
    expect(await row('ana')).toBeInTheDocument();
    expect(api.listWaitlist).toHaveBeenLastCalledWith('c-2');
    expect(screen.queryByTestId('waitlist-more')).toBeNull();
  });

  it('a failure of "Carregar mais" keeps the rows, and "Tentar de novo" repeats that page', async () => {
    const api = await open([page(['ana'], 'c-2'), new ApiError(0, 'NETWORK'), page(['bia'])]);
    await row('ana');
    await userEvent.click(screen.getByTestId('waitlist-more'));

    expect(await screen.findByTestId('waitlist-error')).toBeInTheDocument();
    expect(await row('ana')).toBeInTheDocument();
    await userEvent.click(screen.getByTestId('waitlist-retry'));

    expect(await row('bia')).toBeInTheDocument();
    expect(api.listWaitlist).toHaveBeenLastCalledWith('c-2');
  });

  // S10
  it('shows an e-mail with markup as text, and a control or direction character as "\uFFFD"', async () => {
    const writeText = clipboard(jest.fn(async () => undefined));
    const stored = 'a\u202Eb\u0007\u200Bc@example.com';
    await open([
      {
        items: [
          request('x', { email: '<img src=x>@example.com' }),
          request('y', { email: stored }),
        ],
        nextCursor: null,
      },
    ]);

    const markup = await row('x');
    expect(markup).toHaveTextContent('<img src=x>@example.com');
    expect(markup.querySelector('img, a')).toBeNull();
    expect(within(await row('y')).getByTestId('waitlist-email').textContent).toBe(
      'a\uFFFDb\uFFFD\uFFFDc@example.com',
    );
    expect(deleteButton('y')).toHaveAccessibleName(
      'Apagar o pedido de a\uFFFDb\uFFFD\uFFFDc@example.com',
    );

    // "Copiar e-mail" copies the stored value (BR1.5).
    await userEvent.click(inviteButton('y'));
    clipboard(writeText);
    fireEvent.click(screen.getByTestId('waitlist-copy-email'));
    await waitFor(() => expect(writeText).toHaveBeenCalledWith(stored));
  });

  it('shows "Acesso restrito" to another role and nothing of the list', async () => {
    const api = fakeAdminApi({
      listWaitlist: jest.fn(async () => {
        throw new ApiError(403, 'FORBIDDEN_ROLE');
      }),
    });
    render(
      <Providers api={api}>
        <AdminShell title={text.title} titleId="waitlist-title">
          <WaitlistPage />
        </AdminShell>
      </Providers>,
    );

    expect(await screen.findByText(messages.restricted.title)).toBeInTheDocument();
    expect(screen.queryByTestId('waitlist-page')).toBeNull();
  });

  it('has its own item right after "Convites", apart from the data subject requests', () => {
    const labels = ADMIN_NAV_ITEMS.map((item) => item.label);

    expect(labels[labels.indexOf('Convites') + 1]).toBe('Lista de espera');
    expect(ADMIN_NAV_ITEMS.find((item) => item.label === 'Lista de espera')).toMatchObject({
      href: '/lista-de-espera',
      testId: 'admin-nav-waitlist',
    });
    expect(labels).toContain('Pedidos LGPD');
  });
});

describe('the invitation of a request (US4.2; BR2.6, BR2.7, BR4.1 to BR4.4)', () => {
  async function openDialog(
    pages: Array<Page | Error>,
    overrides: Overrides = {},
    id = 'ana',
    now?: () => number,
  ) {
    const api = await open(pages, overrides, now);
    await row(id);
    await userEvent.click(inviteButton(id));
    await screen.findByRole('option', { name: 'Beta' });
    return api;
  }

  async function choose(tenant = 't-1') {
    await userEvent.selectOptions(screen.getByTestId('waitlist-invite-tenant'), tenant);
  }

  const submit = () => userEvent.click(screen.getByTestId('waitlist-invite-submit'));
  const error = () => screen.findByTestId('waitlist-invite-error');

  it('shows the e-mail, the warning and the choices of the dialog of "Convites", and checks them before the call', async () => {
    const api = await openDialog([page(['ana'])]);

    const dialog = screen.getByRole('dialog', { name: 'Emitir convite' });
    expect(dialog).toHaveTextContent('E-mail do pedido ana@example.com');
    // 261229-cadastro-usuario U2 (BR5.4): the e-mail is text only.
    expect(dialog).toHaveTextContent('O e-mail vem do pedido e não pode ser mudado aqui.');
    expect(within(dialog).getAllByRole('textbox')).toEqual([
      screen.getByLabelText('Validade (horas)'),
    ]);
    expect(dialog).toHaveTextContent(
      'Ao emitir, o pedido sai da lista. Copie o e-mail antes, se precisar.',
    );
    expect(screen.getByLabelText('Validade (horas)')).toHaveValue('168');

    await submit();
    expect(await error()).toHaveTextContent(text.inviteDialog.tenantRequired);
    await choose();
    for (const hours of ['0', '721', 'x']) {
      fireEvent.change(screen.getByLabelText('Validade (horas)'), { target: { value: hours } });
      await submit();
      expect(await error()).toHaveTextContent(text.inviteDialog.validityInvalid);
    }
    expect(api.inviteFromWaitlist).not.toHaveBeenCalled();
  });

  it('shows the link once with the e-mail, and the row leaves behind the dialog', async () => {
    const api = await openDialog([page(['ana', 'bia'])], {
      inviteFromWaitlist: jest.fn(async () => ISSUED),
    });
    await choose();
    const writeText = clipboard(jest.fn(async () => undefined));

    await submit();

    expect(await screen.findByRole('dialog', { name: 'Convite emitido' })).toHaveTextContent(
      'Mande o link para esse e-mail.',
    );
    expect(screen.getByTestId('waitlist-invite-link')).toHaveValue(
      'http://localhost:3000/convite/CODIGO-COMPLETO-Cd34',
    );
    expect(screen.getByTestId('waitlist-dialog-email')).toHaveTextContent('ana@example.com');
    expect(screen.queryByTestId('waitlist-row-ana')).toBeNull();
    expect(api.inviteFromWaitlist).toHaveBeenCalledWith(
      'ana',
      { tenantId: 't-1', expiresAt: '2026-12-29T12:00:00.000Z' },
      expect.stringMatching(/^key-/),
    );
    expect(screen.getByTestId('waitlist-invite-copy')).toHaveFocus();
    fireEvent.click(screen.getByTestId('waitlist-invite-copy'));
    await waitFor(() =>
      expect(screen.getByTestId('waitlist-invite-copied')).toHaveTextContent('Link copiado.'),
    );
    expect(writeText).toHaveBeenCalledWith('http://localhost:3000/convite/CODIGO-COMPLETO-Cd34');

    await userEvent.click(screen.getByTestId('waitlist-invite-close'));
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(document.body.innerHTML).not.toContain('CODIGO-COMPLETO');
    await waitFor(() => expect(inviteButton('bia')).toHaveFocus());
    expect(api.listWaitlist).toHaveBeenCalledTimes(1);
  });

  it('says to copy by hand when the copy fails', async () => {
    await openDialog([page(['ana'])], { inviteFromWaitlist: jest.fn(async () => ISSUED) });
    clipboard(
      jest.fn(async () => {
        throw new Error('denied');
      }),
    );
    fireEvent.click(screen.getByTestId('waitlist-copy-email'));
    await waitFor(() =>
      expect(screen.getByTestId('waitlist-email-copied')).toHaveTextContent(text.emailCopyFailed),
    );
    await choose();
    clipboard(
      jest.fn(async () => {
        throw new Error('denied');
      }),
    );
    fireEvent.click(screen.getByTestId('waitlist-invite-submit'));
    fireEvent.click(await screen.findByTestId('waitlist-invite-copy'));
    await waitFor(() =>
      expect(screen.getByTestId('waitlist-invite-copied')).toHaveTextContent(
        text.inviteDialog.linkCopyFailed,
      ),
    );
  });

  it('while it runs, a second click, "Cancelar" and Esc do nothing', async () => {
    const answer = pending<Invite>();
    const api = await openDialog([page(['ana'])], {
      inviteFromWaitlist: jest.fn(() => answer.promise),
    });
    await choose();
    await submit();

    const button = screen.getByTestId('waitlist-invite-submit');
    expect(button).toHaveTextContent('Emitindo…');
    expect(button).toBeDisabled();
    fireEvent.click(button);
    fireEvent.click(screen.getByTestId('waitlist-invite-cancel'));
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' });

    expect(screen.getByRole('dialog')).toBeInTheDocument();
    expect(api.inviteFromWaitlist).toHaveBeenCalledTimes(1);
    await act(async () => answer.resolve(ISSUED));
    expect(await screen.findByTestId('waitlist-invite-link')).toBeInTheDocument();
  });

  it.each([
    ['tenantId', text.inviteDialog.tenantRefused],
    ['expiresAt', text.inviteDialog.validityRefused],
  ])('a refusal of %s says which choice, keeps the choices and the row', async (field, message) => {
    const api = await openDialog([page(['ana'])], {
      inviteFromWaitlist: jest.fn(async () => {
        throw new ApiError(422, 'VALIDATION_FAILED', undefined, [{ field, message: 'english' }]);
      }),
    });
    await choose();
    await submit();

    expect(await error()).toHaveTextContent(message);
    expect(screen.getByTestId('waitlist-invite-tenant')).toHaveValue('t-1');
    await userEvent.click(screen.getByTestId('waitlist-invite-cancel'));
    expect(await row('ana')).toBeInTheDocument();
    expect(inviteButton('ana')).toHaveFocus();
    expect(api.listWaitlist).toHaveBeenCalledTimes(1);
  });

  // F5, S12: decision R-02 of the plan.
  it.each([0, 500, 502, 503, 504])(
    'without a sure result (%s), the new attempt repeats the key and the instant, and the lost link is told',
    async (status) => {
      let clock = NOW;
      const invite = jest
        .fn()
        .mockRejectedValueOnce(new ApiError(status, 'X'))
        .mockResolvedValueOnce(INVITE);
      const api = fakeAdminApi({
        listWaitlist: jest.fn(async () => page(['ana'])),
        inviteFromWaitlist: invite,
      });
      render(
        <Providers api={api}>
          <AdminShell title={text.title} titleId="waitlist-title">
            <WaitlistPage timeZone="UTC" now={() => (clock += 45_000)} />
          </AdminShell>
        </Providers>,
      );
      await row('ana');
      await userEvent.click(inviteButton('ana'));
      await screen.findByRole('option', { name: 'Beta' });
      await choose();
      await submit();
      expect(await error()).toHaveTextContent(text.uncertain);

      await submit();

      const notice = await screen.findByTestId('waitlist-invite-lost');
      expect(notice).toHaveTextContent('o link não pode mais ser mostrado');
      expect(notice).toHaveTextContent('final Cd34, emitido em 22/12/2026, 12:00');
      expect(screen.getByTestId('waitlist-dialog-email')).toHaveTextContent('ana@example.com');
      expect(screen.queryByTestId('waitlist-invite-link')).toBeNull();
      expect(invite.mock.calls[1]).toEqual(invite.mock.calls[0]);
      expect(screen.queryByTestId('waitlist-row-ana')).toBeNull();
    },
  );

  it('after a sure refusal the validity counts from the next attempt', async () => {
    let clock = NOW;
    const invite = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(429, 'RATE_LIMITED'))
      .mockResolvedValueOnce(ISSUED);
    await openDialog([page(['ana'])], { inviteFromWaitlist: invite }, 'ana', () => clock);
    await choose();
    await submit();
    await error();
    clock += 2 * 3_600_000;
    await submit();

    expect(await screen.findByTestId('waitlist-invite-link')).toBeInTheDocument();
    expect(invite.mock.calls[0][1].expiresAt).toBe('2026-12-29T12:00:00.000Z');
    expect(invite.mock.calls[1][1].expiresAt).toBe('2026-12-29T14:00:00.000Z');
  });

  it('another choice after an attempt without answer is a new instant with the same key; its conflict tells the lost link', async () => {
    const invite = jest
      .fn()
      .mockRejectedValueOnce(new TypeError('body cut'))
      .mockRejectedValueOnce(new ApiError(409, 'IDEMPOTENCY_CONFLICT', 'DIFFERENT_CONTENT'));
    await openDialog([page(['ana'])], { inviteFromWaitlist: invite });
    await choose();
    await submit();
    await error();
    fireEvent.change(screen.getByLabelText('Validade (horas)'), { target: { value: '24' } });

    await submit();

    expect(await screen.findByTestId('waitlist-invite-lost')).toHaveTextContent(
      'Procure em Convites o mais recente, emitido por volta de 22/12/2026, 12:00.',
    );
    expect(invite.mock.calls[1][1].expiresAt).toBe('2026-12-23T12:00:00.000Z');
    expect(invite.mock.calls[1][2]).toBe(invite.mock.calls[0][2]);
  });

  it('a conflict without a previous uncertain attempt is a common failure; one still running asks to wait', async () => {
    const api = await openDialog([page(['ana'])], {
      inviteFromWaitlist: jest
        .fn()
        .mockRejectedValueOnce(new ApiError(409, 'IDEMPOTENCY_CONFLICT', 'DIFFERENT_CONTENT'))
        .mockRejectedValueOnce(new ApiError(409, 'IDEMPOTENCY_CONFLICT', 'IN_PROGRESS')),
    });
    await choose();
    await submit();
    expect(await error()).toHaveTextContent(text.inviteDialog.failed);

    await submit();
    await waitFor(() =>
      expect(screen.getByTestId('waitlist-invite-error')).toHaveTextContent(text.inProgress),
    );

    // Closed without a sure result: the list is read again.
    await userEvent.click(screen.getByTestId('waitlist-invite-cancel'));
    await waitFor(() => expect(api.listWaitlist).toHaveBeenCalledTimes(2));
  });

  it('a request that already left closes the dialog, says it and reads the same pages again', async () => {
    const api = await openDialog(
      [page(['ana'], 'c-2'), page(['bia', 'caio']), page(['bia'], 'c-3'), page(['caio'])],
      {
        inviteFromWaitlist: jest.fn(async () => {
          throw NOT_FOUND;
        }),
      },
    );
    await userEvent.click(screen.getByTestId('waitlist-invite-cancel'));
    await userEvent.click(screen.getByTestId('waitlist-more'));
    await row('caio');
    await userEvent.click(inviteButton('ana'));
    await screen.findByRole('option', { name: 'Beta' });
    await choose();
    await submit();

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    expect(screen.getByTestId('waitlist-notice')).toHaveTextContent(
      'Este pedido já não está na lista.',
    );
    expect(screen.queryByTestId('waitlist-loading')).toBeNull();
    await waitFor(() => expect(api.listWaitlist).toHaveBeenCalledTimes(4));
    expect(screen.queryByTestId('waitlist-row-ana')).toBeNull();
    expect(inviteButton('bia')).toHaveFocus();
    expect(await row('caio')).toBeInTheDocument();
  });
});

describe('the deletion of a request (US4.3; BR3.1, BR4.1 to BR4.4)', () => {
  const confirm = () => userEvent.click(screen.getByTestId('waitlist-delete-confirm'));

  it('asks before; "Cancelar" and Esc change nothing and give the focus back', async () => {
    const api = await open([page(['ana'])]);
    await row('ana');
    await userEvent.click(deleteButton('ana'));

    expect(
      screen.getByRole('dialog', { name: 'Apagar o pedido de ana@example.com?' }),
    ).toHaveTextContent('O e-mail sai da lista e não volta.');
    await userEvent.click(screen.getByTestId('waitlist-delete-cancel'));
    expect(deleteButton('ana')).toHaveFocus();
    await userEvent.click(deleteButton('ana'));
    await userEvent.keyboard('{Escape}');

    expect(screen.queryByRole('dialog')).toBeNull();
    expect(deleteButton('ana')).toHaveFocus();
    expect(api.deleteWaitlistRequest).not.toHaveBeenCalled();
    expect(api.listWaitlist).toHaveBeenCalledTimes(1);
  });

  // S11
  it('moves the focus to the next row, to the previous one after the last, and to the title at the end', async () => {
    await open([page(['ana', 'bia', 'caio'])], {
      deleteWaitlistRequest: jest.fn(async () => undefined),
    });
    await row('ana');

    await userEvent.click(deleteButton('bia'));
    await confirm();
    await waitFor(() => expect(inviteButton('caio')).toHaveFocus());
    expect(screen.getByTestId('waitlist-notice')).toHaveTextContent('Pedido apagado.');
    expect(screen.queryByTestId('waitlist-row-bia')).toBeNull();

    await userEvent.click(deleteButton('caio'));
    expect(screen.getByTestId('waitlist-notice')).toBeEmptyDOMElement();
    await confirm();
    await waitFor(() => expect(inviteButton('ana')).toHaveFocus());

    await userEvent.click(deleteButton('ana'));
    await confirm();
    await waitFor(() => expect(title()).toHaveFocus());
    expect(screen.getByTestId('waitlist-empty')).toBeInTheDocument();
  });

  it('with no row left and more pages, reads from the beginning before choosing the focus', async () => {
    const api = await open([page(['ana'], 'c-2'), page(['bia'])], {
      deleteWaitlistRequest: jest.fn(async () => undefined),
    });
    await row('ana');
    await userEvent.click(deleteButton('ana'));
    await confirm();

    await waitFor(() => expect(inviteButton('bia')).toHaveFocus());
    expect(api.listWaitlist).toHaveBeenLastCalledWith(null);
    expect(screen.queryByTestId('waitlist-empty')).toBeNull();
  });

  it('a request that already left moves on, and the focus follows when its row does not come back', async () => {
    const refresh = pending<Page>();
    await open([], {
      listWaitlist: jest
        .fn()
        .mockResolvedValueOnce(page(['ana', 'bia', 'caio']))
        .mockReturnValueOnce(refresh.promise),
      deleteWaitlistRequest: jest.fn(async () => {
        throw NOT_FOUND;
      }),
    });
    await row('ana');
    await userEvent.click(deleteButton('ana'));
    await confirm();
    await waitFor(() => expect(inviteButton('bia')).toHaveFocus());

    // A reading that started before still has the row: it does not come back.
    await act(async () => refresh.resolve(page(['ana', 'caio'])));

    await waitFor(() => expect(inviteButton('caio')).toHaveFocus());
    expect(screen.queryByTestId('waitlist-row-ana')).toBeNull();
    expect(screen.getByTestId('waitlist-notice')).toHaveTextContent(text.gone);
  });

  it('"Carregar mais" during the update of the list loses no page, and the late answer is ignored', async () => {
    const late = pending<Page>();
    const listWaitlist = jest
      .fn()
      .mockResolvedValueOnce(page(['ana', 'bia'], 'c-2'))
      .mockReturnValueOnce(late.promise)
      .mockResolvedValueOnce(page(['bia'], 'c-3'))
      .mockResolvedValueOnce(page(['caio']));
    await open([], {
      listWaitlist,
      deleteWaitlistRequest: jest.fn(async () => {
        throw NOT_FOUND;
      }),
    });
    await row('ana');
    await userEvent.click(deleteButton('ana'));
    await confirm();
    await userEvent.click(await screen.findByTestId('waitlist-more'));

    expect(await row('caio')).toBeInTheDocument();
    await act(async () => late.resolve(page(['bia'], 'c-3')));
    expect(await row('caio')).toBeInTheDocument();
    expect(screen.getAllByTestId('waitlist-email')).toHaveLength(2);
    expect(screen.queryByTestId('waitlist-more')).toBeNull();
    expect(listWaitlist.mock.calls.map(([cursor]) => cursor)).toEqual([null, null, null, 'c-3']);
  });

  it('closing a dialog whose row left meanwhile puts the focus on the first row', async () => {
    const refresh = pending<Page>();
    await open([], {
      listWaitlist: jest
        .fn()
        .mockResolvedValueOnce(page(['ana', 'bia', 'caio']))
        .mockReturnValueOnce(refresh.promise),
      deleteWaitlistRequest: jest.fn(async () => {
        throw NOT_FOUND;
      }),
    });
    await row('ana');
    await userEvent.click(deleteButton('ana'));
    await confirm();
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    await userEvent.click(deleteButton('bia'));
    await act(async () => refresh.resolve(page(['caio'])));

    await userEvent.click(screen.getByTestId('waitlist-delete-cancel'));

    await waitFor(() => expect(inviteButton('caio')).toHaveFocus());
  });

  it('shows "Apagando…" and accepts nothing else while it runs', async () => {
    const answer = pending<void>();
    const api = await open([page(['ana'])], {
      deleteWaitlistRequest: jest.fn(() => answer.promise),
    });
    await row('ana');
    await userEvent.click(deleteButton('ana'));
    await confirm();

    const button = screen.getByTestId('waitlist-delete-confirm');
    expect(button).toHaveTextContent('Apagando…');
    expect(button).toBeDisabled();
    fireEvent.click(button);
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' });
    expect(screen.getByRole('dialog')).toBeInTheDocument();
    expect(api.deleteWaitlistRequest).toHaveBeenCalledTimes(1);
    await act(async () => answer.resolve(undefined));
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
  });

  it('a failure stays in the dialog and keeps the row; a new attempt repeats the key', async () => {
    const remove = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(429, 'RATE_LIMITED'))
      .mockRejectedValueOnce(new ApiError(0, 'TIMEOUT'))
      .mockRejectedValueOnce(new ApiError(409, 'IDEMPOTENCY_CONFLICT', 'IN_PROGRESS'));
    const api = await open([page(['ana'])], { deleteWaitlistRequest: remove });
    await row('ana');
    await userEvent.click(deleteButton('ana'));

    for (const message of [text.deleteDialog.failed, text.uncertain, text.inProgress]) {
      await confirm();
      await waitFor(() =>
        expect(screen.getByTestId('waitlist-delete-error')).toHaveTextContent(message),
      );
    }
    expect(new Set(remove.mock.calls.map(([, key]) => key)).size).toBe(1);
    expect(screen.getByTestId('waitlist-row-ana')).toBeInTheDocument();

    await userEvent.click(screen.getByTestId('waitlist-delete-cancel'));
    await waitFor(() => expect(api.listWaitlist).toHaveBeenCalledTimes(2));
  });
});
