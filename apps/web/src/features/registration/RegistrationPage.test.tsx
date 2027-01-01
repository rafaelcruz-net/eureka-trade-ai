import { act, fireEvent, render, screen, within } from '@testing-library/react';
import { ApiError } from '@/lib/api/client';
import type { AccountStanding, GuestApi, RegistrationInput } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { fakeApi, LEGAL_CURRENT, Providers } from '@/features/auth/test-support';
import { SaleToSignProvider } from '@/features/real/exits/SaleToSignProvider';
import RegistrationRoute from '@/app/cadastro/page';
import { PERSON, testCpf } from '@/features/registration/test-support';

/**
 * 261229-cadastro-usuario U5, Step 6, written right after the page (F3, F4; US3.1, US3.3; NFR2.1, NFR3.1, NFR3.2,
 * NFR4.1, NFR6.1, NFR6.2, NFR9.1 to NFR9.3): screens 8 and 9 of `/cadastro`, with every answer of the API.
 */
const replace = jest.fn();
const router = { replace, push: replace };

jest.mock('next/navigation', () => ({
  useRouter: () => router,
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/cadastro',
}));

const PENDING: AccountStanding = { state: 'REGISTRATION_PENDING', refusalReason: null };
const ACTIVE: AccountStanding = { state: 'ACTIVE', refusalReason: null };
const refusal = (refusalReason: string): AccountStanding => ({
  state: 'REGISTRATION_REFUSED',
  refusalReason: refusalReason as AccountStanding['refusalReason'],
});

const SUPPORT = 'suporte@example.test';
const UNDERAGE_TEXT = 'O MemeTrade é só para maiores de 18 anos.';
const NEUTRAL_TEXT = 'Não foi possível concluir o cadastro com estes dados. Fale com o suporte.';

const flush = () => act(async () => void (await jest.advanceTimersByTimeAsync(0)));
const title = () => screen.getByRole('heading', { level: 1 });
const field = (id: string) => screen.getByTestId(`registration-${id}`) as HTMLInputElement;

async function open(standings: AccountStanding[], overrides: Partial<GuestApi> = {}) {
  const left = [...standings];
  const api = fakeApi({
    getAccountStanding: jest.fn(async () =>
      left.length > 1 ? (left.shift() as AccountStanding) : (left[0] as AccountStanding),
    ),
    getCurrentLegalDocuments: jest.fn(async () => ({
      ...LEGAL_CURRENT,
      deployment: { ...LEGAL_CURRENT.deployment, dpoEmail: SUPPORT },
    })),
    ...overrides,
  });
  const view = render(
    <Providers api={api} readStanding>
      <SaleToSignProvider>
        <RegistrationRoute />
      </SaleToSignProvider>
    </Providers>,
  );
  await flush();
  return { ...view, api };
}

function fill(person = PERSON) {
  fireEvent.change(field('full-name'), { target: { value: person.fullName } });
  fireEvent.change(field('email'), { target: { value: person.email } });
  fireEvent.change(field('birth-date'), { target: { value: person.birthDate } });
  fireEvent.change(field('cpf'), { target: { value: person.cpf } });
}

async function send() {
  await act(async () => fireEvent.click(screen.getByTestId('registration-submit')));
  await flush();
}

/** The registration answers with this failure, always. */
const refusing = (failure: ApiError) =>
  jest.fn<Promise<void>, [RegistrationInput]>(async () => {
    throw failure;
  });

beforeEach(() => {
  jest.useFakeTimers();
  replace.mockReset();
  tokenStore.set('token-1');
});

afterEach(() => {
  jest.useRealTimers();
  tokenStore.clear();
});

describe('screen 8: complete the registration', () => {
  it('opens empty, with Brazil, the texts of who already has an account and the focus on the title', async () => {
    await open([PENDING]);

    expect(title()).toHaveTextContent('Complete o seu cadastro');
    expect(title()).toHaveFocus();
    expect(field('full-name')).toHaveValue('');
    expect(field('country')).toHaveValue('BR');
    expect(screen.getByText('Para falarmos com você sobre a conta.')).toBeInTheDocument();
    expect(screen.getByText(/Se você recarregar ou fechar a página/)).toBeInTheDocument();
    expect(screen.getByTestId('registration-submit')).toHaveTextContent('Salvar e continuar');
    expect(screen.queryByText(/recebeu o convite/)).not.toBeInTheDocument();
    expect(screen.getByTestId('app-sign-out-button')).toBeInTheDocument();
  });

  it('checks the fields first and takes the focus to the first refused one, without sending', async () => {
    const { api } = await open([PENDING]);

    await send();

    expect(api.completeRegistration).not.toHaveBeenCalled();
    expect(field('full-name')).toHaveFocus();
    expect(screen.getByTestId('registration-summary')).toHaveTextContent('Confira 4 campos.');
  });

  it('sends what was typed and goes to the dashboard, with nothing left on the page', async () => {
    const { api } = await open([PENDING, ACTIVE]);
    fill();

    await send();

    expect(api.completeRegistration).toHaveBeenCalledTimes(1);
    expect(api.completeRegistration).toHaveBeenCalledWith({
      fullName: PERSON.fullName,
      email: PERSON.email,
      country: 'BR',
      birthDate: '1990-12-31',
      cpf: PERSON.cpf,
    });
    expect(replace.mock.calls).toEqual([['/']]);
    expect(screen.queryByTestId('registration-form')).not.toBeInTheDocument();
  });

  it('goes to the dashboard even when the confirmation of the standing fails', async () => {
    const getAccountStanding = jest
      .fn<Promise<AccountStanding>, []>()
      .mockResolvedValueOnce(PENDING)
      .mockRejectedValue(new ApiError(503, 'SERVICE_UNAVAILABLE'));
    await open([], { getAccountStanding });
    fill();

    await send();

    expect(replace.mock.calls).toEqual([['/']]);
  });

  it('a registration another tab already recorded counts as success', async () => {
    await open([PENDING, ACTIVE], {
      completeRegistration: refusing(new ApiError(409, 'REGISTRATION_ALREADY_COMPLETE')),
    });
    fill();

    await send();

    expect(replace.mock.calls).toEqual([['/']]);
  });

  it('marks the fields the server refused, keeps what was typed and focuses the first', async () => {
    await open([PENDING], {
      completeRegistration: refusing(
        new ApiError(422, 'VALIDATION_FAILED', undefined, undefined, [
          { field: 'cpf', message: 'x' },
          { field: 'email', message: 'x' },
        ]),
      ),
    });
    fill();

    await send();

    expect(field('email')).toHaveAttribute('aria-invalid', 'true');
    expect(field('cpf')).toHaveAttribute('aria-invalid', 'true');
    expect(field('email')).toHaveFocus();
    expect(field('full-name')).toHaveValue(PERSON.fullName);
    expect(field('cpf')).toHaveValue(PERSON.cpf);
  });

  it('says how long to wait after too many attempts and keeps what was typed', async () => {
    await open([PENDING], {
      completeRegistration: refusing(
        new ApiError(429, 'RATE_LIMITED', undefined, undefined, [], [], 40),
      ),
    });
    fill();

    await send();

    expect(screen.getByRole('alert')).toHaveTextContent(
      'Muitas tentativas. Tente de novo em 40 s.',
    );
    expect(field('cpf')).toHaveValue(PERSON.cpf);
  });

  it.each([
    ['no answer', new ApiError(0, 'NETWORK')],
    ['503', new ApiError(503, 'SERVICE_UNAVAILABLE')],
    ['a refusal without a known field', new ApiError(400, 'VALIDATION_FAILED')],
  ])('%s keeps what was typed and is sent again only by the person', async (_name, failure) => {
    const completeRegistration = jest
      .fn<Promise<void>, [RegistrationInput]>()
      .mockRejectedValueOnce(failure)
      .mockResolvedValueOnce(undefined);
    await open([PENDING, ACTIVE], { completeRegistration });
    fill();

    await send();
    await act(async () => void (await jest.advanceTimersByTimeAsync(60_000)));
    expect(completeRegistration).toHaveBeenCalledTimes(1);
    expect(field('full-name')).toHaveValue(PERSON.fullName);

    await act(async () => fireEvent.click(screen.getByTestId('registration-check-retry')));
    await flush();
    expect(completeRegistration).toHaveBeenCalledTimes(2);
    expect(replace.mock.calls).toEqual([['/']]);
  });

  it('ignores a second press while the first sending waits', async () => {
    let finish: () => void = () => undefined;
    const completeRegistration = jest.fn(
      () =>
        new Promise<void>((resolve) => {
          finish = resolve;
        }),
    );
    await open([PENDING, ACTIVE], { completeRegistration });
    fill();

    await send();
    expect(screen.getByTestId('registration-checking')).toHaveAttribute('role', 'status');
    await send();
    await act(async () => finish());
    await flush();

    expect(completeRegistration).toHaveBeenCalledTimes(1);
  });

  it('with the registration turned off meanwhile, reads the standing and goes on', async () => {
    const { api } = await open([PENDING, ACTIVE], {
      completeRegistration: refusing(new ApiError(404, 'NOT_FOUND')),
    });
    fill();

    await send();

    expect(api.getAccountStanding).toHaveBeenCalledTimes(2);
    expect(replace.mock.calls).toEqual([['/']]);
  });

  it('never bounces when the API says 404 and still "pending"', async () => {
    await open([PENDING], { completeRegistration: refusing(new ApiError(404, 'NOT_FOUND')) });
    fill();

    await send();

    expect(replace).not.toHaveBeenCalled();
    expect(screen.getByTestId('registration-check-failed')).toBeInTheDocument();
  });

  it('a block that came while the form was open takes the person to the page of the block', async () => {
    const blocked: AccountStanding = { state: 'BLOCKED', refusalReason: null };
    const { api } = await open([PENDING, blocked], {
      completeRegistration: refusing(new ApiError(403, 'ACCOUNT_BLOCKED')),
    });
    fill();
    await send();

    expect(api.completeRegistration).toHaveBeenCalledTimes(1);
    expect(replace.mock.calls).toEqual([['/conta-bloqueada']]);
    expect(screen.queryByTestId('registration-form')).not.toBeInTheDocument();
  });

  it('an ended session goes to the entry', async () => {
    await open([PENDING], {
      completeRegistration: refusing(new ApiError(401, 'UNAUTHENTICATED')),
    });
    fill();

    await send();

    expect(replace.mock.calls).toEqual([['/entrar?origem=%2Fcadastro&expirada=1']]);
    expect(screen.queryByTestId('registration-form')).not.toBeInTheDocument();
  });

  it('leaves the new acceptance to the handler of the API, without a notice of its own', async () => {
    await open([PENDING], {
      completeRegistration: refusing(new ApiError(403, 'TERMS_REACCEPTANCE_REQUIRED')),
    });
    fill();

    await send();

    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(replace).not.toHaveBeenCalled();
  });

  it('puts nothing of what was typed in the browser, the address or the console', async () => {
    const logs = ['log', 'info', 'warn', 'error', 'debug'].map((name) =>
      jest.spyOn(console, name as 'log').mockImplementation(() => undefined),
    );
    const stored = jest.spyOn(Storage.prototype, 'setItem');
    await open([PENDING, refusal('NOT_ACCEPTED')], {
      completeRegistration: refusing(new ApiError(409, 'REGISTRATION_NOT_ACCEPTED')),
    });
    fill();

    await send();

    const seen = JSON.stringify([
      ...logs.flatMap((log) => log.mock.calls.map((call) => call.map(String))),
      stored.mock.calls,
      Object.entries(localStorage),
      Object.entries(sessionStorage),
      document.cookie,
      window.location.href,
      document.body.innerHTML,
    ]);
    for (const value of [PERSON.fullName, PERSON.email, PERSON.cpf, testCpf(1), PERSON.birthDate]) {
      expect(seen).not.toContain(value);
    }
    logs.forEach((log) => log.mockRestore());
    stored.mockRestore();
  });

  it('forgets what was typed when the person leaves the page', async () => {
    const first = await open([PENDING]);
    fill();
    first.unmount();

    await open([PENDING]);

    expect(field('full-name')).toHaveValue('');
    expect(field('cpf')).toHaveValue('');
  });
});

describe('screen 9: the refusal', () => {
  it.each([
    ['UNDERAGE', 422, UNDERAGE_TEXT],
    ['REGISTRATION_NOT_ACCEPTED', 409, NEUTRAL_TEXT],
  ])('%s shows its text at once, with the focus on the new title', async (code, status, reason) => {
    await open([PENDING, refusal(code === 'UNDERAGE' ? 'UNDERAGE' : 'NOT_ACCEPTED')], {
      completeRegistration: refusing(new ApiError(status, code)),
    });
    fill();

    await send();

    expect(title()).toHaveTextContent('Não foi possível concluir o cadastro');
    expect(title()).toHaveFocus();
    expect(screen.getByTestId('registration-refused-reason')).toHaveTextContent(reason);
    expect(screen.queryByTestId('registration-form')).not.toBeInTheDocument();
    expect(replace).not.toHaveBeenCalled();
  });

  it('a reason the app does not know is the neutral text, and no text speaks of a CPF', async () => {
    await open([refusal('SOMETHING_NEW')]);

    expect(screen.getByTestId('registration-refused-reason')).toHaveTextContent(NEUTRAL_TEXT);
    expect(document.body).not.toHaveTextContent(/CPF/);
    expect(screen.getByTestId('registration-no-purchases')).toHaveTextContent(
      'Seus bots não compram mais.',
    );
  });

  it('shows the contact of the support, or the policy when it cannot be read', async () => {
    const first = await open([refusal('NOT_ACCEPTED')]);
    expect(screen.getByTestId('registration-support')).toHaveTextContent(SUPPORT);
    first.unmount();

    await open([refusal('NOT_ACCEPTED')], {
      getCurrentLegalDocuments: jest.fn(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }),
    });
    expect(screen.getByTestId('registration-support')).toHaveAttribute('href', '/privacidade');
  });

  it('"Preencher de novo" opens an empty form in place, and "Voltar" returns to the refusal', async () => {
    await open([PENDING, refusal('UNDERAGE')], {
      completeRegistration: refusing(new ApiError(422, 'UNDERAGE')),
    });
    fill();
    await send();

    fireEvent.click(screen.getByTestId('registration-refill'));
    expect(title()).toHaveTextContent('Complete o seu cadastro');
    expect(title()).toHaveFocus();
    expect(field('full-name')).toHaveValue('');
    expect(field('birth-date')).toHaveValue('');

    fireEvent.click(screen.getByTestId('registration-cancel-refill'));
    expect(screen.getByTestId('registration-refused-reason')).toHaveTextContent(UNDERAGE_TEXT);
  });

  it('a new refusal shows the new reason, and an accepted registration opens the app', async () => {
    const completeRegistration = jest
      .fn<Promise<void>, [RegistrationInput]>()
      .mockRejectedValueOnce(new ApiError(409, 'REGISTRATION_NOT_ACCEPTED'))
      .mockResolvedValueOnce(undefined);
    await open([refusal('UNDERAGE'), refusal('NOT_ACCEPTED'), ACTIVE], { completeRegistration });

    fireEvent.click(screen.getByTestId('registration-refill'));
    fill();
    await send();
    expect(screen.getByTestId('registration-refused-reason')).toHaveTextContent(NEUTRAL_TEXT);

    fireEvent.click(screen.getByTestId('registration-refill'));
    fill();
    await send();
    expect(replace.mock.calls).toEqual([['/']]);
  });

  it('is reached by keyboard: the actions are buttons and links with a name', async () => {
    await open([refusal('NOT_ACCEPTED')]);

    const main = screen.getByRole('main');
    expect(main).toHaveAccessibleName('Não foi possível concluir o cadastro');
    expect(within(main).getByRole('button', { name: 'Preencher de novo' })).toBeEnabled();
    expect(within(main).getByRole('link', { name: SUPPORT })).toHaveAttribute(
      'href',
      `mailto:${SUPPORT}`,
    );
  });
});
