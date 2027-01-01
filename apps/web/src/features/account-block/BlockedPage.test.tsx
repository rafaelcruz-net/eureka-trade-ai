import { act, cleanup, screen, within } from '@testing-library/react';
import { walletDto } from '@/features/real/test-support';
import {
  mountPage,
  recordingFetch,
  standingAnswer,
  STANDINGS,
  type Answers,
} from '@/features/standing/test-support';
import { LEGAL_CURRENT } from '@/features/auth/test-support';
import { tokenStore } from '@/lib/auth/token-store';
import BlockedRoute from '@/app/conta-bloqueada/page';
import ScannerRoute from '@/app/scanner/page';

/**
 * 261229-cadastro-usuario U7, Step 11, written right after the page (BR7.1, BR7.2; US6.2, US6.3; NFR3.1, NFR9.1 to
 * NFR9.3): screen 10, over the real client of the API and a fake `fetch`.
 */
const replace = jest.fn();
const router = { replace, push: replace, refresh: jest.fn(), back: jest.fn() };
const noParams = new URLSearchParams();

jest.mock('next/navigation', () => ({
  useRouter: () => router,
  useSearchParams: () => noParams,
  usePathname: () => '/conta-bloqueada',
}));

const SUPPORT = 'suporte@example.test';
const NO_ITEMS = { status: 200, body: { items: [], total: 0 } };
const BLOCKED: Answers = {
  'GET account-standing': standingAnswer(STANDINGS.blocked),
  'GET legal/current': {
    status: 200,
    body: { ...LEGAL_CURRENT, deployment: { ...LEGAL_CURRENT.deployment, dpoEmail: SUPPORT } },
  },
};
const originalFetch = global.fetch;

async function open(answers: Answers = {}, page = <BlockedRoute />) {
  const { impl, calls } = recordingFetch({ ...BLOCKED, ...answers });
  global.fetch = impl;
  await mountPage(page);
  await act(async () => void (await jest.advanceTimersByTimeAsync(100)));
  return calls;
}

const actions = () =>
  within(screen.getByTestId('exit-actions'))
    .getAllByRole('link')
    .map((link) => link.getAttribute('href'));

beforeEach(() => {
  jest.useFakeTimers();
  jest.spyOn(console, 'warn').mockImplementation(() => undefined);
  replace.mockReset();
  tokenStore.set('token-1');
});

afterEach(() => {
  cleanup();
  jest.useRealTimers();
  jest.restoreAllMocks();
  tokenStore.clear();
  global.fetch = originalFetch;
});

it('says that the account is blocked, that the withdrawal goes on and who to talk to', async () => {
  const calls = await open();

  const title = screen.getByRole('heading', { level: 1 });
  expect(title).toHaveTextContent('Sua conta está bloqueada');
  expect(title).toHaveFocus();
  const main = screen.getByRole('main', { name: 'Sua conta está bloqueada' });
  expect(main).toHaveTextContent(
    'Você não pode criar bots nem comprar. O saque continua disponível.',
  );
  expect(screen.getByTestId('account-blocked-notice')).toHaveTextContent(
    'As saídas automáticas das posições abertas continuam. Para entender o motivo, fale com o suporte.',
  );
  expect(screen.getByRole('link', { name: SUPPORT })).toHaveAttribute('href', `mailto:${SUPPORT}`);
  expect(screen.queryByTestId('registration-form')).not.toBeInTheDocument();
  expect(screen.queryByTestId('app-shell')).not.toBeInTheDocument();
  expect(calls.every(({ method }) => method === 'GET')).toBe(true);
  expect(replace).not.toHaveBeenCalled();
});

it('without an e-mail of the support, leads to the policy', async () => {
  await open({ 'GET legal/current': { status: 503, body: { code: 'SERVICE_UNAVAILABLE' } } });

  expect(screen.getByTestId('registration-support')).toHaveAttribute('href', '/privacidade');
});

it('lists the ways out with a bot wallet, and without one never offers a withdrawal of nothing', async () => {
  await open({
    'GET real/bot-wallet': { status: 200, body: walletDto() },
    'GET real/orders': NO_ITEMS,
    'GET real/conditional-orders': NO_ITEMS,
  });
  expect(actions()).toEqual(['/real/deposito-saque', '/real/deposito-saque', '/bots', '/conta']);
  cleanup();

  await open();
  expect(screen.getByTestId('exit-no-wallet')).toBeInTheDocument();
  expect(actions()).toEqual(['/bots', '/conta']);
});

it('a wallet that cannot be read never hides the withdrawal', async () => {
  await open({
    'GET real/bot-wallet': { status: 503, body: { code: 'SERVICE_UNAVAILABLE' } },
    'GET real/orders': NO_ITEMS,
    'GET real/conditional-orders': NO_ITEMS,
  });

  // The reading is repeated before it counts as a failure.
  await act(async () => void (await jest.advanceTimersByTimeAsync(20_000)));

  expect(actions()).toContain('/real/deposito-saque');
  expect(screen.getByTestId('exit-wallet-failed')).toBeInTheDocument();
});

it('a block with the session open: the first refusal takes the person from the screen to the page', async () => {
  let standing: 'active' | 'blocked' = 'active';
  const refused = () => {
    standing = 'blocked';
    return { status: 403, body: { code: 'ACCOUNT_BLOCKED' } };
  };
  await open(
    {
      'GET account-standing': () => ({ status: 200, body: STANDINGS[standing] }),
      'GET scanner/tokens': refused,
      'GET bots': refused,
      'GET account': refused,
    },
    <ScannerRoute />,
  );

  expect(standing).toBe('blocked');
  expect(screen.queryByTestId('app-shell')).not.toBeInTheDocument();
  expect(replace).toHaveBeenCalledWith('/conta-bloqueada');
  expect(replace).not.toHaveBeenCalledWith('/cadastro');
});
