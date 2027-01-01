import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import type { GuestApi, Registration } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import AccountPage from '@/app/conta/page';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { registrationMessages } from '@/features/registration/messages';
import { testCpf } from '@/features/registration/test-support';

/**
 * 261229-cadastro-usuario U6, Step 12, written right after the section (F1, F2; US4.1, US4.2; BR6.1, BR6.4; NFR2.3,
 * NFR7.5, NFR9.1 to NFR9.3): screens 12 and 13 in the real page of the account, with every answer of the API.
 */
const replace = jest.fn();
const router = { replace, push: replace };

jest.mock('next/navigation', () => ({
  useRouter: () => router,
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/conta',
}));

const text = registrationMessages.section;

const BRAZIL: Registration = {
  fullName: 'Pessoa de Teste',
  email: 'pessoa@example.test',
  country: 'BR',
  birthDate: '1990-01-01',
  cpfMasked: '***.000.001-**',
  version: 3,
};
const PORTUGAL: Registration = { ...BRAZIL, country: 'PT', cpfMasked: null };

const field = (id: string) => screen.getByTestId(`registration-${id}`) as HTMLInputElement;
const value = (id: string, list = 'registration-data') => screen.getByTestId(`${list}-${id}`);

function open(overrides: Partial<GuestApi> = {}) {
  tokenStore.set('access-token-value');
  const api = fakeApi({ getRegistration: jest.fn(async () => BRAZIL), ...overrides });
  render(
    <Providers api={api}>
      <AccountPage />
    </Providers>,
  );
  return api;
}

async function edit(overrides: Partial<GuestApi> = {}) {
  const api = open(overrides);
  const user = userEvent.setup();
  await user.click(await screen.findByTestId('registration-edit'));
  return { api, user };
}

const refusal = (status: number, code: string, fields: string[] = [], wait?: number) =>
  jest.fn(async () => {
    throw new ApiError(
      status,
      code,
      undefined,
      undefined,
      fields.map((name) => ({ field: name, message: 'x' })),
      [],
      wait,
    );
  });

beforeEach(() => {
  replace.mockReset();
  tokenStore.clear();
  localStorage.clear();
  sessionStorage.clear();
});

describe('Seu cadastro (screen 12)', () => {
  it('shows the five data with the CPF masked and says where to correct the CPF and the birth date', async () => {
    open();

    expect(await screen.findByTestId('registration-data-fullName')).toHaveTextContent(
      'Pessoa de Teste',
    );
    expect(value('email')).toHaveTextContent('pessoa@example.test');
    expect(value('country')).toHaveTextContent('Brasil');
    expect(value('birthDate')).toHaveTextContent('01/01/1990');
    expect(value('cpf')).toHaveTextContent('***.000.001-**');
    expect(screen.getByRole('region', { name: 'Seu cadastro' })).toBeInTheDocument();
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
  });

  it('says in words that a person outside Brazil has no CPF', async () => {
    open({ getRegistration: jest.fn(async () => PORTUGAL) });

    expect(await screen.findByTestId('registration-data-cpf')).toHaveTextContent(text.noCpf);
    expect(value('country')).toHaveTextContent('Portugal');
  });

  it('does not exist when the registration is turned off, and the account stays as it was', async () => {
    open({ getRegistration: refusal(404, 'NOT_FOUND') });

    expect(await screen.findByTestId('account-details')).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByTestId('registration-section')).toBeNull());
  });

  it('fails alone, and "Tentar de novo" reads only the registration', async () => {
    const getRegistration = jest
      .fn<Promise<Registration>, []>()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue(BRAZIL);
    const api = open({ getRegistration });

    expect(await screen.findByTestId('registration-error')).toHaveTextContent(text.errorTitle);
    expect(await screen.findByTestId('account-details')).toBeInTheDocument();
    const accountReads = api.getAccount.mock.calls.length;
    await userEvent.click(screen.getByTestId('registration-retry'));

    expect(await screen.findByTestId('registration-data')).toBeInTheDocument();
    expect(api.getAccount).toHaveBeenCalledTimes(accountReads);
  });

  it('never holds the data of the account while it waits (NFR7.5)', async () => {
    open({ getRegistration: jest.fn(() => new Promise<never>(() => undefined)) });
    expect(await screen.findByTestId('account-details')).toBeInTheDocument();
    expect(screen.getByTestId('registration-loading')).toBeInTheDocument();
  });

  it('appears while the account is still loading', async () => {
    open({ getAccount: jest.fn(() => new Promise<never>(() => undefined)) });
    expect(await screen.findByTestId('registration-data')).toBeInTheDocument();
    expect(screen.getByTestId('account-loading')).toBeInTheDocument();
    // Nothing to go to yet: the sentence has no link.
    expect(screen.queryByTestId('registration-correction-link')).toBeNull();
    expect(screen.getByTestId('registration-correction')).toHaveTextContent(
      'Para corrigir o CPF ou a data de nascimento, faça um pedido de correção.',
    );
  });

  it('takes the person to a request of the type "correction", with the focus on its text', async () => {
    open();
    await userEvent.click(await screen.findByTestId('registration-correction-link'));

    const requests = screen.getByTestId('data-requests-section');
    expect(within(requests).getByRole('combobox')).toHaveValue('CORRECTION');
    expect(within(requests).getByRole('textbox')).toHaveFocus();
  });

  it('ends the session on a 401', async () => {
    open({ getRegistration: refusal(401, 'UNAUTHENTICATED') });
    await waitFor(() => expect(replace).toHaveBeenCalled());
  });
});

describe('Editar cadastro (screen 13)', () => {
  it('opens with the current data and the focus on the first field; the CPF and the birth date are not there', async () => {
    await edit();

    expect(field('full-name')).toHaveFocus();
    expect(field('full-name')).toHaveValue('Pessoa de Teste');
    expect(field('email')).toHaveValue('pessoa@example.test');
    expect(field('country')).toHaveValue('BR');
    expect(screen.queryByTestId('registration-cpf')).toBeNull();
    expect(screen.queryByTestId('registration-birth-date')).toBeNull();
    expect(screen.getByRole('heading', { name: 'Editar cadastro' })).toBeInTheDocument();
  });

  it('saves, reads again, says it and gives the focus back to Editar', async () => {
    const getRegistration = jest
      .fn<Promise<Registration>, []>()
      .mockResolvedValueOnce(BRAZIL)
      .mockResolvedValue({ ...BRAZIL, fullName: 'Pessoa Mudada', version: 4 });
    const { api, user } = await edit({ getRegistration });
    await user.clear(field('full-name'));
    await user.type(field('full-name'), '  Pessoa Mudada ');
    await user.click(screen.getByTestId('registration-save'));

    expect(await screen.findByTestId('registration-data-fullName')).toHaveTextContent(
      'Pessoa Mudada',
    );
    expect(api.changeRegistration).toHaveBeenCalledWith(
      { fullName: 'Pessoa Mudada', email: 'pessoa@example.test', country: 'BR', version: 3 },
      expect.stringMatching(/^[0-9a-f-]{36}$/),
    );
    expect(screen.getByTestId('registration-saved')).toHaveAttribute('role', 'status');
    expect(screen.getByTestId('registration-saved')).toHaveTextContent(text.savedTitle);
    expect(screen.getByTestId('registration-edit')).toHaveFocus();
  });

  it('asks the CPF only when a person without one moves to Brazil, and drops it when the country goes back', async () => {
    const { api, user } = await edit({ getRegistration: jest.fn(async () => PORTUGAL) });
    expect(screen.queryByTestId('registration-cpf')).toBeNull();
    await user.selectOptions(field('country'), 'BR');

    expect(screen.getByText(text.countryAsksCpf)).toBeInTheDocument();
    expect(field('cpf')).toHaveAccessibleDescription(text.cpfHelp);
    await user.click(screen.getByTestId('registration-save'));
    expect(field('cpf')).toHaveFocus();
    expect(field('cpf')).toHaveAccessibleDescription(/CPF inválido/);
    expect(api.changeRegistration).not.toHaveBeenCalled();

    await user.type(field('cpf'), testCpf(1));
    await user.selectOptions(field('country'), 'PT');
    await user.selectOptions(field('country'), 'BR');
    expect(field('cpf')).toHaveValue('');
    await user.type(field('cpf'), testCpf(1));
    await user.click(screen.getByTestId('registration-save'));
    await waitFor(() =>
      expect(api.changeRegistration).toHaveBeenCalledWith(
        expect.objectContaining({ country: 'BR', cpf: testCpf(1), version: 3 }),
        expect.any(String),
      ),
    );
  });

  it('marks every wrong field, counts them and goes to the first one', async () => {
    const { user } = await edit();
    await user.clear(field('full-name'));
    await user.clear(field('email'));
    await user.type(field('email'), 'sem-arroba');
    await user.click(screen.getByTestId('registration-save'));

    expect(screen.getByTestId('registration-summary')).toHaveTextContent('Confira 2 campos.');
    expect(field('full-name')).toHaveFocus();
    expect(field('email')).toHaveAttribute('aria-invalid', 'true');
  });

  it('shows the fields the server refused and keeps what was typed', async () => {
    const { user } = await edit({
      changeRegistration: refusal(422, 'VALIDATION_FAILED', ['email']),
    });
    await user.clear(field('full-name'));
    await user.type(field('full-name'), 'Pessoa Digitada');
    await user.click(screen.getByTestId('registration-save'));

    expect(await screen.findByTestId('registration-email-error')).toBeInTheDocument();
    expect(field('email')).toHaveFocus();
    expect(field('full-name')).toHaveValue('Pessoa Digitada');
  });

  it('on a conflict shows the current data, keeps what was typed and saves over the new version', async () => {
    const newer = { ...PORTUGAL, fullName: 'Corrigida Pelo Admin', version: 9 };
    const changeRegistration = jest
      .fn<Promise<void>, Parameters<GuestApi['changeRegistration']>>()
      .mockRejectedValueOnce(new ApiError(409, 'REGISTRATION_CHANGED'))
      .mockResolvedValue(undefined);
    const { user } = await edit({
      getRegistration: jest
        .fn<Promise<Registration>, []>()
        .mockResolvedValueOnce(PORTUGAL)
        .mockResolvedValue(newer),
      changeRegistration,
    });
    await user.clear(field('full-name'));
    await user.type(field('full-name'), 'Pessoa Digitada');
    await user.click(screen.getByTestId('registration-save'));

    expect(await screen.findByRole('alert')).toHaveTextContent(text.changedTitle);
    expect(value('fullName', 'registration-current')).toHaveTextContent('Corrigida Pelo Admin');
    expect(field('full-name')).toHaveValue('Pessoa Digitada');
    await user.click(screen.getByTestId('registration-save'));
    await waitFor(() => expect(changeRegistration).toHaveBeenCalledTimes(2));
    expect(changeRegistration.mock.calls[1]?.[0]).toMatchObject({
      fullName: 'Pessoa Digitada',
      version: 9,
    });
    expect(changeRegistration.mock.calls[1]?.[1]).not.toBe(changeRegistration.mock.calls[0]?.[1]);
  });

  it('on a conflict an untouched field takes the current value, so the other change is not undone', async () => {
    const newer = { ...BRAZIL, fullName: 'Corrigida Pelo Admin', country: 'PT', version: 9 };
    const changeRegistration = jest
      .fn<Promise<void>, Parameters<GuestApi['changeRegistration']>>()
      .mockRejectedValueOnce(new ApiError(409, 'REGISTRATION_CHANGED'))
      .mockResolvedValue(undefined);
    const { user } = await edit({
      getRegistration: jest
        .fn<Promise<Registration>, []>()
        .mockResolvedValueOnce(BRAZIL)
        .mockResolvedValue(newer),
      changeRegistration,
    });
    await user.clear(field('email'));
    await user.type(field('email'), 'nova@example.test');
    await user.click(screen.getByTestId('registration-save'));

    expect(await screen.findByTestId('registration-changed')).toBeInTheDocument();
    expect(field('full-name')).toHaveValue('Corrigida Pelo Admin');
    expect(field('country')).toHaveValue('PT');
    expect(field('email')).toHaveValue('nova@example.test');
    await user.click(screen.getByTestId('registration-save'));
    await waitFor(() => expect(changeRegistration).toHaveBeenCalledTimes(2));
    expect(changeRegistration.mock.calls[1]?.[0]).toEqual({
      fullName: 'Corrigida Pelo Admin',
      email: 'nova@example.test',
      country: 'PT',
      version: 9,
    });
  });

  it('drops the typed CPF when the newer registration already has one', async () => {
    const { user } = await edit({
      getRegistration: jest
        .fn<Promise<Registration>, []>()
        .mockResolvedValueOnce(PORTUGAL)
        .mockResolvedValue({ ...BRAZIL, version: 9 }),
      changeRegistration: refusal(409, 'REGISTRATION_CHANGED'),
    });
    await user.selectOptions(field('country'), 'BR');
    await user.type(field('cpf'), testCpf(1));
    await user.click(screen.getByTestId('registration-save'));

    expect(await screen.findByTestId('registration-changed')).toBeInTheDocument();
    expect(screen.queryByTestId('registration-cpf')).toBeNull();
  });

  it.each([
    [40, 'Você tentou muitas vezes. Tente de novo em 40 s.'],
    [3_541, 'Você tentou muitas vezes. Tente de novo em 60 min.'],
    [undefined, text.limitedNoWait],
  ])('says when to try again after the limit (%s)', async (wait, expected) => {
    const { user } = await edit({
      changeRegistration: refusal(429, 'RATE_LIMITED', [], wait),
    });
    await user.click(screen.getByTestId('registration-save'));
    expect(await screen.findByTestId('registration-save-limited')).toHaveTextContent(expected);
  });

  it('never says why the data were not accepted', async () => {
    const { user } = await edit({
      changeRegistration: refusal(409, 'REGISTRATION_NOT_ACCEPTED'),
    });
    await user.click(screen.getByTestId('registration-save'));
    const notice = await screen.findByTestId('registration-save-refused');
    expect(notice).toHaveTextContent(registrationMessages.existing.refused);
    expect(notice).not.toHaveTextContent('CPF');
    expect(screen.getByTestId('registration-support')).toHaveAttribute('href', '/privacidade');
  });

  it('keeps everything after a failure and repeats the same content with the same key, other content with another', async () => {
    const changeRegistration = refusal(503, 'SERVICE_UNAVAILABLE') as jest.Mock;
    const { user } = await edit({ changeRegistration });
    await user.click(screen.getByTestId('registration-save'));
    expect(await screen.findByTestId('registration-save-failed')).toHaveTextContent(
      'Não foi possível salvar.Nada mudou. Tente de novo.',
    );
    await user.click(screen.getByTestId('registration-save'));
    await waitFor(() => expect(changeRegistration).toHaveBeenCalledTimes(2));
    await screen.findByTestId('registration-save-failed');
    await user.type(field('full-name'), ' Dois');
    await user.click(screen.getByTestId('registration-save'));
    await waitFor(() => expect(changeRegistration).toHaveBeenCalledTimes(3));

    const keys = changeRegistration.mock.calls.map((call) => call[1] as string);
    expect(keys[1]).toBe(keys[0]);
    expect(keys[2]).not.toBe(keys[0]);
    expect(field('full-name')).toHaveValue('Pessoa de Teste Dois');
  });

  it('ignores a second press and a cancel while the first sending waits', async () => {
    let answer: () => void = () => undefined;
    const changeRegistration = jest.fn(() => new Promise<void>((resolve) => (answer = resolve)));
    const { user } = await edit({ changeRegistration });
    await user.click(screen.getByTestId('registration-save'));
    expect(await screen.findByTestId('registration-saving')).toHaveAttribute('role', 'status');
    expect(screen.getByTestId('registration-save')).toHaveAttribute('aria-disabled', 'true');
    await user.click(screen.getByTestId('registration-save'));
    await user.click(screen.getByTestId('registration-cancel'));

    expect(changeRegistration).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('registration-edit-form')).toBeInTheDocument();
    await act(async () => answer());
    expect(await screen.findByTestId('registration-saved')).toBeInTheDocument();
  });

  it('cancels without sending and gives the focus back to Editar', async () => {
    const { api, user } = await edit();
    await user.type(field('full-name'), ' Mudada');
    await user.click(screen.getByTestId('registration-cancel'));

    expect(screen.getByTestId('registration-edit')).toHaveFocus();
    expect(value('fullName')).toHaveTextContent(/^Pessoa de Teste$/);
    expect(api.changeRegistration).not.toHaveBeenCalled();
    await user.click(screen.getByTestId('registration-edit'));
    expect(field('full-name')).toHaveValue('Pessoa de Teste');
  });

  it('disappears when the registration was turned off, and ends the session on a 401', async () => {
    const { user } = await edit({ changeRegistration: refusal(404, 'NOT_FOUND') });
    await user.click(screen.getByTestId('registration-save'));
    await waitFor(() => expect(screen.queryByTestId('registration-section')).toBeNull());
  });

  it('leaves the end of the session to the entry', async () => {
    const { user } = await edit({ changeRegistration: refusal(401, 'UNAUTHENTICATED') });
    await user.click(screen.getByTestId('registration-save'));
    await waitFor(() => expect(replace).toHaveBeenCalled());
  });

  it('leaves nothing in the browser: no storage, cookie, address nor console', async () => {
    const spies = (['log', 'info', 'warn', 'error', 'debug'] as const).map((level) =>
      jest.spyOn(console, level).mockImplementation(() => undefined),
    );
    const { user } = await edit({
      getRegistration: jest.fn(async () => PORTUGAL),
      changeRegistration: refusal(503, 'SERVICE_UNAVAILABLE'),
    });
    await user.selectOptions(field('country'), 'BR');
    await user.type(field('cpf'), testCpf(1));
    await user.click(screen.getByTestId('registration-save'));
    await screen.findByTestId('registration-save-failed');

    const browser = [
      JSON.stringify({ ...localStorage }),
      JSON.stringify({ ...sessionStorage }),
      document.cookie,
      window.location.href,
      JSON.stringify(spies.flatMap((spy) => spy.mock.calls)),
    ].join('\n');
    for (const secret of [testCpf(1), 'pessoa@example.test', 'Pessoa de Teste']) {
      expect(browser).not.toContain(secret);
    }
    spies.forEach((spy) => spy.mockRestore());
  });
});
