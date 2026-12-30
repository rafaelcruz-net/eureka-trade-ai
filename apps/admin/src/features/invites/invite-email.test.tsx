import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { Invite, InvitePage } from '@/lib/api/admin-api';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { InvitesPage } from '@/features/invites/InvitesPage';
import { AdminShell } from '@/features/layout/AdminShell';
import { Providers, fakeAdminApi } from '@/test-support';

/** 261229-cadastro-usuario U2 (BR5.1 to BR5.3; boards 16 and 17): the invitation tied to an e-mail. */
const text = messages.invites;
const NOW = Date.parse('2026-12-30T12:00:00Z');
const EMAIL = 'pessoa.um@example.test';

function invite(id: string, overrides: Partial<Invite> = {}): Invite {
  return {
    inviteId: id,
    tenantId: 't-1',
    status: 'PENDING',
    codeSuffix: 'TST1',
    email: EMAIL,
    createdAt: '2026-12-30T12:00:00Z',
    expiresAt: '2027-01-06T12:00:00Z',
    usedAt: null,
    revokedAt: null,
    ...overrides,
  };
}

const ISSUED = invite('i-9', { code: 'CODIGO-COMPLETO-TST1' });
const page = (registrationRequired: boolean, items: Invite[] = []): InvitePage => ({
  items,
  nextCursor: null,
  registrationRequired,
});
const refusal = (status: number) =>
  new ApiError(status, 'VALIDATION_FAILED', undefined, [{ field: 'email', message: 'english' }]);

type Overrides = Parameters<typeof fakeAdminApi>[0];

function renderPage(overrides: Overrides, now: () => number = () => NOW) {
  const api = fakeAdminApi(overrides);
  render(
    <Providers api={api}>
      <AdminShell title={text.title} titleId="invites-title">
        <InvitesPage guestAppOrigin="http://localhost:3000" timeZone="UTC" now={now} />
      </AdminShell>
    </Providers>,
  );
  return api;
}

beforeEach(() => tokenStore.clear());

describe('the list with the registration on (BR5.3, NFR9.2, NFR9.3)', () => {
  const row = async (id: string) => within(await screen.findByTestId(`invite-row-${id}`));

  it('has the column "E-mail" after the state and keeps the others', async () => {
    renderPage({ listInvites: jest.fn(async () => page(true, [invite('i-1')])) });
    await row('i-1');

    expect(screen.getAllByRole('columnheader').map((header) => header.textContent)).toEqual([
      'Estado',
      'E-mail',
      'Final do código',
      'Validade',
      'Emitido em',
      'Ações',
    ]);
    const region = screen.getByRole('region', { name: 'Tabela de convites' });
    expect(region).toHaveAttribute('tabindex', '0');
    expect(region).toContainElement(screen.getByTestId('invites-table'));
  });

  it('shows the e-mail of an open invitation as text, never as a link', async () => {
    renderPage({
      listInvites: jest.fn(async () =>
        page(true, [invite('i-1', { email: 'a\u202Eb<i>@example.test' })]),
      ),
    });

    const cells = await row('i-1');
    expect(cells.getByTestId('invite-status')).toHaveTextContent('PENDENTE');
    expect(cells.getByTestId('invite-email')).toHaveTextContent('a\uFFFDb<i>@example.test');
    expect(cells.queryByRole('link')).toBeNull();
  });

  it('says that an open invitation without e-mail is no longer valid, and still revokes it', async () => {
    renderPage({ listInvites: jest.fn(async () => page(true, [invite('i-1', { email: null })])) });

    const cells = await row('i-1');
    const badge = cells.getByTestId('invite-status').querySelector('[data-slot="badge"]');
    expect(badge).toHaveTextContent('NÃO VALE MAIS');
    expect(badge).toHaveClass('bg-badge-warning-bg');
    expect(cells.getByTestId('invite-email')).toHaveTextContent('sem e-mail: emita outro');
    expect(cells.getByTestId('invite-revoke-i-1')).toBeInTheDocument();
  });

  it.each([
    ['USED', 'USADO', 'apagado após o uso'],
    ['EXPIRED', 'EXPIRADO', 'apagado'],
    ['REVOKED', 'REVOGADO', 'apagado'],
  ] as const)('an invitation %s says that its e-mail was erased', async (status, label, erased) => {
    renderPage({
      listInvites: jest.fn(async () => page(true, [invite('i-1', { status, email: null })])),
    });

    const cells = await row('i-1');
    expect(cells.getByTestId('invite-status')).toHaveTextContent(label);
    expect(cells.getByTestId('invite-email').textContent).toBe(erased);
    expect(cells.queryByTestId('invite-revoke-i-1')).toBeNull();
  });

  it('with the registration off, an open invitation without e-mail is PENDENTE and there is no column', async () => {
    renderPage({ listInvites: jest.fn(async () => page(false, [invite('i-1', { email: null })])) });

    const cells = await row('i-1');
    expect(cells.getByTestId('invite-status')).toHaveTextContent('PENDENTE');
    expect(cells.queryByTestId('invite-email')).toBeNull();
    expect(screen.queryByRole('columnheader', { name: 'E-mail' })).toBeNull();
  });
});

describe('the dialog "Emitir convite" (BR5.1, BR5.2; SD-7, RD-3)', () => {
  async function open(overrides: Overrides = {}, required = true, now?: () => number) {
    const api = renderPage({ listInvites: jest.fn(async () => page(required)), ...overrides }, now);
    await screen.findByTestId('invites-empty');
    await userEvent.click(screen.getByTestId('invites-issue'));
    await screen.findByRole('option', { name: 'Beta' });
    return api;
  }

  const emailField = () => screen.getByLabelText('E-mail da pessoa');
  const type = (value: string) => fireEvent.change(emailField(), { target: { value } });
  const choose = () => userEvent.selectOptions(screen.getByTestId('issue-invite-tenant'), 't-1');
  const submit = () => userEvent.click(screen.getByTestId('issue-invite-submit'));
  const error = () => screen.findByTestId('issue-invite-error');

  it('the e-mail is the first field, has the focus and says what it is for', async () => {
    await open();

    expect(emailField()).toHaveFocus();
    expect(emailField()).toHaveAttribute('type', 'text');
    expect(emailField()).toHaveAttribute('inputmode', 'email');
    expect(emailField()).toHaveAttribute('autocomplete', 'off');
    expect(emailField()).toHaveAttribute('placeholder', 'pessoa@exemplo.com');
    expect(emailField()).toHaveAccessibleDescription(
      'Só quem informar este e-mail no cadastro consegue entrar.',
    );
    expect(emailField()).not.toHaveAttribute('aria-invalid');
  });

  it.each(['', 'sem-arroba', 'a@b', 'a b@example.test'])(
    'the e-mail "%s" is refused at the field and nothing is sent',
    async (value) => {
      const api = await open();
      await choose();
      type(value);
      await submit();

      expect(await error()).toHaveTextContent('E-mail inválido. Confira o endereço.');
      expect(emailField()).toHaveAttribute('aria-invalid', 'true');
      expect(emailField()).toHaveAccessibleDescription(/E-mail inválido\. Confira o endereço\./);
      expect(emailField()).toHaveFocus();
      expect(emailField()).toHaveValue(value);
      expect(api.issueInvite).not.toHaveBeenCalled();
    },
  );

  it('the errors of the tenant and of the validity take the focus to their field', async () => {
    await open();
    type(EMAIL);
    await submit();
    expect(await error()).toHaveTextContent(text.tenantRequired);
    expect(screen.getByLabelText('Tenant')).toHaveFocus();
    expect(screen.getByLabelText('Tenant')).toHaveAccessibleDescription(text.tenantRequired);

    await choose();
    fireEvent.change(screen.getByLabelText('Validade (horas)'), { target: { value: '0' } });
    await submit();
    expect(await error()).toHaveTextContent(text.validityInvalid);
    expect(screen.getByLabelText('Validade (horas)')).toHaveFocus();
  });

  it('sends the normalized e-mail, shows the link once and keeps nothing in the browser', async () => {
    const store = jest.spyOn(Storage.prototype, 'setItem');
    const api = await open({ issueInvite: jest.fn(async () => ISSUED) });
    await choose();
    type(' Pessoa.Um@Example.test ');
    await submit();

    expect(await screen.findByTestId('issue-invite-link')).toHaveValue(
      'http://localhost:3000/convite/CODIGO-COMPLETO-TST1',
    );
    expect(screen.getByTestId('issue-invite-copy')).toHaveFocus();
    expect(api.issueInvite).toHaveBeenCalledWith(
      { email: EMAIL, tenantId: 't-1', expiresAt: '2027-01-06T12:00:00.000Z' },
      expect.stringMatching(/^key-/),
    );
    await userEvent.click(screen.getByTestId('issue-invite-close'));
    expect(screen.getByTestId('invite-row-i-9')).toHaveTextContent(EMAIL);
    expect(screen.getByTestId('invites-issue')).toHaveFocus();
    expect(store.mock.calls.flat().join(' ')).not.toMatch(/example\.test|CODIGO/i);
    expect(document.cookie).not.toContain('example');
    expect(window.location.href).not.toContain('example');
    store.mockRestore();
  });

  it('forgets the typed e-mail when it closes', async () => {
    await open();
    type(EMAIL);
    await userEvent.click(screen.getByTestId('issue-invite-cancel'));
    await userEvent.click(screen.getByTestId('invites-issue'));
    expect(emailField()).toHaveValue('');
  });

  it('while it runs, the fields are locked and nothing closes it', async () => {
    let answer!: (value: Invite) => void;
    const api = await open({
      issueInvite: jest.fn(() => new Promise<Invite>((resolve) => (answer = resolve))),
    });
    await choose();
    type(EMAIL);
    await submit();

    expect(emailField()).toBeDisabled();
    fireEvent.click(screen.getByTestId('issue-invite-submit'));
    fireEvent.click(screen.getByTestId('issue-invite-cancel'));
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' });
    expect(screen.getByRole('dialog')).toBeInTheDocument();
    expect(api.issueInvite).toHaveBeenCalledTimes(1);
    await act(async () => answer(ISSUED));
    expect(await screen.findByTestId('issue-invite-link')).toBeInTheDocument();
  });

  it.each([0, 500, 502, 503, 504])(
    'after an answer lost (%s) the same call is repeated, and the lost link is told',
    async (status) => {
      let clock = NOW;
      const issue = jest
        .fn()
        .mockRejectedValueOnce(new ApiError(status, 'X'))
        .mockResolvedValueOnce(invite('i-9'));
      await open({ issueInvite: issue }, true, () => (clock += 45_000));
      await choose();
      type(EMAIL);
      await submit();
      expect(await error()).toHaveTextContent(text.uncertain);
      expect(screen.getByTestId('issue-invite-submit')).toHaveFocus();

      await submit();

      const notice = await screen.findByTestId('issue-invite-lost');
      expect(notice).toHaveTextContent('Revogue esse convite na lista e emita outro.');
      expect(notice).toHaveTextContent('final TST1, emitido em 30/12/2026, 12:00');
      expect(screen.queryByTestId('issue-invite-link')).toBeNull();
      expect(issue.mock.calls[1]).toEqual(issue.mock.calls[0]);
      expect(screen.getAllByTestId('invite-row-i-9')).toHaveLength(1);
    },
  );

  it('after a sure refusal the validity counts from the next attempt', async () => {
    let clock = NOW;
    const issue = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(429, 'RATE_LIMITED'))
      .mockResolvedValueOnce(ISSUED);
    await open({ issueInvite: issue }, true, () => clock);
    await choose();
    type(EMAIL);
    await submit();
    await error();
    clock += 2 * 3_600_000;
    await submit();

    expect(await screen.findByTestId('issue-invite-link')).toBeInTheDocument();
    expect(issue.mock.calls[0][0].expiresAt).toBe('2027-01-06T12:00:00.000Z');
    expect(issue.mock.calls[1][0].expiresAt).toBe('2027-01-06T14:00:00.000Z');
  });

  it('a refusal after a lost answer keeps the same call, because the first one may have worked', async () => {
    let clock = NOW;
    const issue = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockRejectedValueOnce(new ApiError(429, 'RATE_LIMITED'))
      .mockResolvedValueOnce(ISSUED);
    await open({ issueInvite: issue }, true, () => (clock += 45_000));
    await choose();
    type(EMAIL);
    await submit();
    await error();
    await submit();
    await error();
    await submit();

    expect(await screen.findByTestId('issue-invite-link')).toBeInTheDocument();
    expect(issue.mock.calls[2]).toEqual(issue.mock.calls[0]);
  });

  it('one still running can be repeated without a change', async () => {
    const issue = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(409, 'IDEMPOTENCY_CONFLICT', 'IN_PROGRESS'))
      .mockResolvedValueOnce(ISSUED);
    await open({ issueInvite: issue });
    await choose();
    type(EMAIL);
    await submit();
    expect(await error()).toHaveTextContent(text.inProgress);

    await submit();

    expect(await screen.findByTestId('issue-invite-link')).toBeInTheDocument();
    expect(issue.mock.calls[1]).toEqual(issue.mock.calls[0]);
  });

  it('a changed e-mail after a lost answer closes the form, says an invitation may exist and reads the list', async () => {
    const issue = jest
      .fn()
      .mockRejectedValueOnce(new TypeError('body cut'))
      .mockRejectedValueOnce(new ApiError(409, 'IDEMPOTENCY_CONFLICT', 'DIFFERENT_CONTENT'));
    const api = await open({ issueInvite: issue });
    await choose();
    type(EMAIL);
    await submit();
    await error();
    type('pessoa.dois@example.test');
    await submit();

    const notice = await screen.findByTestId('issue-invite-lost');
    expect(notice).toHaveTextContent('Um convite pode já ter sido emitido');
    expect(notice).toHaveTextContent('por volta de 30/12/2026, 12:00');
    expect(screen.queryByTestId('issue-invite-submit')).toBeNull();
    expect(screen.getByTestId('issue-invite-close')).toHaveFocus();
    expect(issue.mock.calls[1][1]).toBe(issue.mock.calls[0][1]);
    await waitFor(() => expect(api.listInvites).toHaveBeenCalledTimes(2));
    await userEvent.click(screen.getByTestId('issue-invite-close'));
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('a conflict without a lost answer is a common failure', async () => {
    const api = await open({
      issueInvite: jest.fn(async () => {
        throw new ApiError(409, 'IDEMPOTENCY_CONFLICT', 'DIFFERENT_CONTENT');
      }),
    });
    await choose();
    type(EMAIL);
    await submit();
    expect(await error()).toHaveTextContent(text.issueError);
    await userEvent.click(screen.getByTestId('issue-invite-cancel'));
    expect(api.listInvites).toHaveBeenCalledTimes(1);
  });

  it('closed without a sure result, the list is read again', async () => {
    const api = await open({
      issueInvite: jest.fn(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }),
    });
    await choose();
    type(EMAIL);
    await submit();
    await error();
    await userEvent.click(screen.getByTestId('issue-invite-cancel'));
    await waitFor(() => expect(api.listInvites).toHaveBeenCalledTimes(2));
  });

  it('opens without the field while the list has no answer', async () => {
    renderPage({ listInvites: jest.fn(() => new Promise<InvitePage>(() => undefined)) });
    await userEvent.click(await screen.findByTestId('invites-issue'));
    expect(screen.getByTestId('issue-invite-tenant')).toHaveFocus();
    expect(screen.queryByTestId('issue-invite-email')).toBeNull();
  });

  it('the switch turned on meanwhile: the field appears with the error and the list is read again', async () => {
    const listInvites = jest
      .fn()
      .mockResolvedValueOnce(page(false))
      .mockResolvedValue(page(true, [invite('i-1')]));
    const issue = jest.fn().mockRejectedValueOnce(refusal(422)).mockResolvedValueOnce(ISSUED);
    await open({ listInvites, issueInvite: issue }, false);
    expect(screen.queryByTestId('issue-invite-email')).toBeNull();
    await choose();
    await submit();

    expect(await error()).toHaveTextContent('E-mail inválido. Confira o endereço.');
    expect(issue.mock.calls[0][0]).not.toHaveProperty('email');
    expect(emailField()).toHaveFocus();
    expect(screen.getByTestId('issue-invite-tenant')).toHaveValue('t-1');
    expect(await screen.findByTestId('invite-email')).toHaveTextContent(EMAIL);

    type(EMAIL);
    await submit();
    expect(await screen.findByTestId('issue-invite-link')).toBeInTheDocument();
    expect(issue.mock.calls[1][0]).toMatchObject({ email: EMAIL });
  });

  it('the switch turned off meanwhile: the field goes, the screen says why, and the next call has no e-mail', async () => {
    const listInvites = jest.fn().mockResolvedValueOnce(page(true)).mockResolvedValue(page(false));
    const issue = jest
      .fn()
      .mockRejectedValueOnce(refusal(400))
      .mockResolvedValueOnce({ ...ISSUED, email: null });
    await open({ listInvites, issueInvite: issue });
    await choose();
    type(EMAIL);
    await submit();

    expect(await error()).toHaveTextContent('O cadastro está desligado');
    expect(screen.queryByTestId('issue-invite-email')).toBeNull();
    expect(screen.getByTestId('issue-invite-submit')).toHaveFocus();
    await waitFor(() => expect(listInvites).toHaveBeenCalledTimes(2));

    await submit();
    expect(await screen.findByTestId('issue-invite-link')).toBeInTheDocument();
    expect(issue.mock.calls[1][0]).not.toHaveProperty('email');
  });

  it('an e-mail refused by the API stays typed, with the error at the field', async () => {
    const api = await open({
      issueInvite: jest.fn(async () => {
        throw refusal(422);
      }),
    });
    await choose();
    type(EMAIL);
    await submit();

    expect(await error()).toHaveTextContent('E-mail inválido. Confira o endereço.');
    expect(emailField()).toHaveValue(EMAIL);
    expect(emailField()).toHaveFocus();
    expect(api.listInvites).toHaveBeenCalledTimes(1);
  });
});
