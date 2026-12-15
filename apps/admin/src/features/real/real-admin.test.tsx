import { act, fireEvent, render, screen, within } from '@testing-library/react';
import type { AdminApi, RealAdminDivergence, RealAdminUser } from '@/lib/api/admin-api';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { contrastRatio, themePalettes } from '@/lib/theme/contrast';
import { fakeAdminApi, Providers, screenCalls } from '@/test-support';
import { isCurrentPart } from '@/features/real/components/RealSection';
import {
  AdminActionDialog,
  reasonLength,
  reasonProblem,
} from '@/features/real/components/AdminActionDialog';
import { toAdminRealError } from '@/features/real/errors';
import { adminRealMessages as text } from '@/features/real/messages';
import {
  RealDivergencesScreen,
  compensationItems,
} from '@/features/real/screens/RealDivergencesScreen';
import { RealKillSwitchScreen } from '@/features/real/screens/RealKillSwitchScreen';
import { RealRestoreScreen } from '@/features/real/screens/RealRestoreScreen';
import {
  RealUserDetailScreen,
  orderStateText,
  sideText,
} from '@/features/real/screens/RealUserDetailScreen';
import { RealUsersScreen, solText } from '@/features/real/screens/RealUsersScreen';
import RealUsersRoute from '@/app/real/page';
import RealTokensRoute from '@/app/real/tokens/page';
import RealKillSwitchRoute from '@/app/real/kill-switch/page';
import RealDivergencesRoute from '@/app/real/divergencias/page';
import RealRestoreRoute from '@/app/real/restauracao/page';
import RealUserRoute from '@/app/real/usuarios/[id]/page';

/**
 * 261113-trading-real-bot U6, Step 15, written after the code (A1; US6.2, US7.1 to US7.3, US8.1, US8.2; BR9.1 to BR9.6;
 * S33 to S35; U6-NFR1.8, U6-NFR1.10, U6-NFR1.11, U6-NFR3.6, U6-NFR6.2): the REAL section of the administrator app.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/real',
  useParams: () => ({ id: USER_ID }),
}));

const USER_ID = '0a0a0000-0000-4000-8000-000000000001';
const ZONE = 'America/Sao_Paulo';
const MAIN_FULL = 'MainWa11et111111111111111111111111111111111';
const MINT = 'TestMint111111111111111111111111111111111111';

const USER: RealAdminUser = {
  userId: USER_ID,
  botWalletId: '0b0b0000-0000-4000-8000-000000000001',
  botWalletAddress: 'BotWa11et1111111111111111111111111111111111',
  mainWalletShort: 'Main…1111',
  mode: 'AUTO_FULL',
  capLamports: '3000000000',
  balance: { totalLamports: '8400000000' },
  walletStatus: 'ACTIVE',
  pausedReasons: [],
  openDivergences: [],
  recentOrders: [
    {
      realOrderId: 'o1',
      createdAt: '2026-11-16T13:02:00Z',
      mint: MINT,
      side: 'BUY',
      state: 'CONFIRMED',
    },
  ],
  release: { state: 'ACTIVE', network: 'LOCALNET', effectiveAt: '2026-11-10T12:00:00Z' },
};

const DIVERGENCE: RealAdminDivergence = {
  divergenceId: '0d0d0000-0000-4000-8000-000000000001',
  botWalletId: '0b0b0000-0000-4000-8000-000000000001',
  state: 'OPEN',
  openedAt: '2026-11-16T11:00:00Z',
  lamportsDiff: '0',
  tokenDiffs: [
    { mint: MINT, chainBaseUnits: '1000000', ledgerBaseUnits: '0', diffBaseUnits: '1000000' },
  ],
};

function problem(status: number, code: string, detail?: string) {
  return new ApiError(status, code, undefined, [], undefined, detail, 'corr-admin-1');
}

async function renderIn(node: React.ReactNode, api: jest.Mocked<AdminApi>) {
  tokenStore.set('admin-access-token');
  render(<Providers api={api}>{node}</Providers>);
  await act(async () => {
    for (let index = 0; index < 20; index++) {
      await Promise.resolve();
    }
  });
}

async function click(testId: string) {
  await act(async () => {
    fireEvent.click(screen.getByTestId(testId));
  });
  await act(async () => {
    for (let index = 0; index < 20; index++) {
      await Promise.resolve();
    }
  });
}

function reason(dialog: string, value = 'motivo da ação') {
  fireEvent.change(screen.getByTestId(`${dialog}-reason`), { target: { value } });
}

afterEach(() => tokenStore.clear());

describe('AdminActionDialog', () => {
  function Harness({ onSubmit }: { onSubmit: (reason: string) => void }) {
    return (
      <AdminActionDialog
        title="Ação"
        effect="Efeito"
        testId="d"
        state={{ kind: 'idle' }}
        onSubmit={onSubmit}
        onClose={() => undefined}
      />
    );
  }

  it('counts the reason in characters and accepts 1 and 500, refusing 0 and 501 before sending (U6-NFR1.11)', () => {
    expect(reasonLength('😀😀')).toBe(2);
    expect(reasonProblem('')).toBe(text.reason.empty);
    expect(reasonProblem('   ')).toBe(text.reason.empty);
    expect(reasonProblem('a')).toBeNull();
    expect(reasonProblem('😀'.repeat(500))).toBeNull();
    expect(reasonProblem('a'.repeat(501))).toBe(text.reason.tooLong);
    const onSubmit = jest.fn();
    render(<Harness onSubmit={onSubmit} />);

    fireEvent.click(screen.getByTestId('d-submit'));
    expect(screen.getByTestId('d-reason-error')).toHaveTextContent(text.reason.empty);
    fireEvent.change(screen.getByTestId('d-reason'), { target: { value: 'a'.repeat(501) } });
    fireEvent.click(screen.getByTestId('d-submit'));
    expect(onSubmit).not.toHaveBeenCalled();
    fireEvent.change(screen.getByTestId('d-reason'), { target: { value: ' certo ' } });
    fireEvent.click(screen.getByTestId('d-submit'));
    expect(onSubmit).toHaveBeenCalledWith('certo');
  });

  it('is a modal with the first focus on "Cancelar" (U6-NFR6.2)', () => {
    render(<Harness onSubmit={jest.fn()} />);

    // 261206-frontend-redesign U4 (BR4.9): the Radix AlertDialog marks an open modal with data-state="open" (the
    // native <dialog> had the `open` attribute).
    expect(screen.getByRole('alertdialog')).toHaveAttribute('data-state', 'open');
    expect(screen.getByRole('alertdialog')).toHaveAttribute('aria-modal', 'true');
    expect(screen.getByTestId('d-cancel')).toHaveFocus();
  });

  it('a refusal without its own text shows the detail and the id for support (BR9.3)', () => {
    const error = toAdminRealError(problem(422, 'SOMETHING', 'Detalhe do servidor'));

    expect(error.text).toBe('Detalhe do servidor');
    expect(toAdminRealError(new Error('x')).text).toBe(text.genericError);
    expect(toAdminRealError(problem(409, 'PILOT_FULL')).text).toBe(
      'Limite de 20 convidados atingido',
    );
  });
});

describe('A1 users', () => {
  it('the route lists the people 20 per page, without the main wallet (U6-NFR3.6, U6-NFR1.8)', async () => {
    const api = fakeAdminApi({
      listRealUsers: jest.fn(async () => ({ items: [USER], nextCursor: 'c1' })),
    });
    await renderIn(<RealUsersRoute />, api);

    const row = await screen.findByTestId(`admin-real-user-${USER_ID}`);
    expect(api.listRealUsers).toHaveBeenCalledWith(null);
    expect(row).toHaveTextContent('Automática');
    expect(row).toHaveTextContent('3,000000000 SOL');
    expect(row).toHaveTextContent('8,400000000 SOL');
    // 261213-canvas-fidelity U5 (FR22.1; BR10.1, BR1.2; BR12.1 table): "Vigente" in place of "Ativa"; the label says
    // "REAL" without the hidden "◆".
    expect(within(row).getByTestId(`admin-real-user-release-${USER_ID}`)).toHaveTextContent(
      'Vigente',
    );
    expect(document.body.innerHTML).not.toContain(MAIN_FULL);
    expect(screen.getByTestId('admin-real-badge').textContent).toBe('REAL');
    expect(screen.getByTestId('admin-real-badge').querySelector('[aria-hidden="true"]')).toBeNull();
  });

  it('"Carregar mais" reads the next page by cursor', async () => {
    const listRealUsers = jest
      .fn()
      .mockResolvedValueOnce({ items: [USER], nextCursor: 'c1' })
      .mockResolvedValueOnce({ items: [{ ...USER, userId: 'u2' }] });
    await renderIn(<RealUsersScreen />, fakeAdminApi({ listRealUsers }));
    await click('admin-real-users-more');

    expect(listRealUsers).toHaveBeenLastCalledWith('c1');
    expect(screen.getByTestId('admin-real-user-u2')).toBeInTheDocument();
  });

  it('an empty list and an error with "Tentar de novo" are states in text (BR8.1)', async () => {
    const listRealUsers = jest
      .fn()
      .mockRejectedValueOnce(problem(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue({ items: [] });
    await renderIn(<RealUsersScreen />, fakeAdminApi({ listRealUsers }));

    expect(screen.getByTestId('admin-real-users-error')).toHaveTextContent(text.users.error);
    await click('admin-real-users-error-retry');
    expect(screen.getByTestId('admin-real-users-empty')).toHaveTextContent(text.users.empty);
  });

  it('a missing amount is "sem dado", never zero', () => {
    expect(solText(undefined)).toBe('sem dado');
    expect(solText('1')).toBe('0,000000001 SOL');
  });
});

describe('A1 detail', () => {
  it('the route shows the main wallet abbreviated and no key field (BR9.5, U6-NFR1.8)', async () => {
    await renderIn(<RealUserRoute />, fakeAdminApi({ getRealUser: jest.fn(async () => USER) }));

    expect(await screen.findByTestId('admin-real-detail-main')).toHaveTextContent('Main…1111');
    // 261213-canvas-fidelity U5 (Q7 A; BR10.4; BR12.1 table): the state of the order in Portuguese.
    expect(screen.getByTestId('admin-real-detail-orders')).toHaveTextContent('Confirmada');
    expect(screen.queryByLabelText(/chave|seed|privada/i)).toBeNull();
  });

  it('"Liberar" a 21st guest shows "Limite de 20 convidados atingido" (S33, BR9.3)', async () => {
    const releaseRealUser = jest.fn(async () => {
      throw problem(409, 'PILOT_FULL');
    });
    await renderIn(
      <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />,
      fakeAdminApi({ getRealUser: jest.fn(async () => USER), releaseRealUser }),
    );
    await click('admin-real-release');
    fireEvent.change(screen.getByTestId('admin-real-network'), { target: { value: 'MAINNET' } });
    reason('admin-real-release-dialog');
    await click('admin-real-release-dialog-submit');

    expect(releaseRealUser).toHaveBeenCalledWith(
      USER_ID,
      { network: 'MAINNET', reason: 'motivo da ação' },
      'key-1',
    );
    expect(screen.getByTestId('admin-real-release-dialog-error')).toHaveTextContent(
      'Limite de 20 convidados atingido',
    );
    expect(screen.getByTestId('admin-real-release-dialog-error')).toHaveTextContent('corr-admin-1');
  });

  it('a retry of the same action reuses the key; the success closes and reads the person again (BR9.2)', async () => {
    const revokeRealUser = jest
      .fn()
      .mockRejectedValueOnce(problem(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValue({ userId: USER_ID, revoked: true, cancelledOrders: 0 });
    const getRealUser = jest.fn(async () => USER);
    await renderIn(
      <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />,
      fakeAdminApi({ getRealUser, revokeRealUser }),
    );
    await click('admin-real-revoke');
    reason('admin-real-revoke-dialog');
    await click('admin-real-revoke-dialog-submit');
    await click('admin-real-revoke-dialog-submit');

    expect(revokeRealUser.mock.calls[0]?.[2]).toBe(revokeRealUser.mock.calls[1]?.[2]);
    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(getRealUser).toHaveBeenCalledTimes(2);
  });

  it('"Baixar teto" only lowers: a higher cap cannot be confirmed; a lower one is sent in lamports', async () => {
    const lowerRealCap = jest.fn(async () => ({ userId: USER_ID, capLamports: '500000000' }));
    await renderIn(
      <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />,
      fakeAdminApi({ getRealUser: jest.fn(async () => USER), lowerRealCap }),
    );
    await click('admin-real-cap');
    fireEvent.change(screen.getByTestId('admin-real-cap-input'), { target: { value: '5' } });
    expect(screen.getByTestId('admin-real-cap-dialog-submit')).toBeDisabled();
    fireEvent.change(screen.getByTestId('admin-real-cap-input'), { target: { value: '0,5' } });
    reason('admin-real-cap-dialog');
    await click('admin-real-cap-dialog-submit');

    expect(lowerRealCap).toHaveBeenCalledWith(
      USER_ID,
      { capLamports: '500000000', reason: 'motivo da ação' },
      'key-1',
    );
  });
});

describe('A1 kill switch REAL', () => {
  it('has its own title "Kill switch REAL", apart from the PAPER one (BR9.4)', async () => {
    await renderIn(<RealKillSwitchRoute />, fakeAdminApi());

    expect(await screen.findByRole('heading', { level: 1 })).toHaveTextContent('Kill switch REAL');
    expect(screen.getByText(text.killSwitch.separate)).toBeInTheDocument();
    expect(screen.getByTestId('admin-real-kill-switch-state')).toHaveTextContent('Desligado');
  });

  it('switching it on with a reason says "Novas ordens REAL bloqueadas para todos; saques liberados" (S35)', async () => {
    const api = fakeAdminApi();
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, api);
    // 261213-canvas-fidelity U5 (Q10 A; BR10.6; BR12.1 table): the reason is typed on the screen, before the button.
    reason('admin-real-kill-switch', 'teste');
    await click('admin-real-kill-switch-toggle');
    await click('admin-real-kill-switch-dialog-submit');

    expect(api.activateRealKillSwitch).toHaveBeenCalledWith({ reason: 'teste' }, 'key-1');
    expect(screen.getByTestId('admin-real-kill-switch-state')).toHaveTextContent(
      'Ligado · Novas ordens REAL bloqueadas para todos; saques liberados',
    );
  });

  it('switching it off sends the DELETE with the reason', async () => {
    const api = fakeAdminApi({
      getRealKillSwitch: jest.fn(async () => ({
        active: true,
        version: 3,
        activatedAt: '2026-11-16T12:00:00Z',
        reason: 'incidente',
      })),
    });
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, api);
    expect(screen.getByTestId('admin-real-kill-switch-state')).toHaveTextContent('Ligado');
    // 261213-canvas-fidelity U5 (Q10 A; BR10.6; BR12.1 table): the reason is typed on the screen, before the button.
    reason('admin-real-kill-switch', 'fim');
    await click('admin-real-kill-switch-toggle');
    await click('admin-real-kill-switch-dialog-submit');

    expect(api.deactivateRealKillSwitch).toHaveBeenCalledWith({ reason: 'fim' }, 'key-1');
    expect(screen.getByTestId('admin-real-kill-switch-state')).toHaveTextContent(
      'Desligado · As carteiras do bot podem operar.',
    );
  });
});

describe('A1 divergences', () => {
  it('fills the compensation with the measure; the person confirms and types no value (S34, BR9.6)', async () => {
    const compensateRealDivergence = jest.fn(async () => ({ ...DIVERGENCE, state: 'COMPENSATED' }));
    await renderIn(
      <RealDivergencesRoute />,
      fakeAdminApi({
        listRealDivergences: jest.fn(async () => ({ items: [DIVERGENCE] })),
        compensateRealDivergence,
      }),
    );
    await click(`admin-real-divergence-compensate-${DIVERGENCE.divergenceId}`);

    expect(screen.getByTestId('admin-real-compensation-items')).toHaveTextContent(
      '1000000 Test…1111',
    );
    expect(within(screen.getByRole('alertdialog')).getAllByRole('textbox')).toHaveLength(1);
    reason('admin-real-compensation-dialog', 'token recebido sem ordem');
    await click('admin-real-compensation-dialog-submit');
    expect(compensateRealDivergence).toHaveBeenCalledWith(
      DIVERGENCE.divergenceId,
      { items: [{ asset: MINT, amount: '1000000' }], reason: 'token recebido sem ordem' },
      'key-1',
    );
  });

  it('a wrong measure is refused in text (COMPENSATION_MISMATCH)', async () => {
    await renderIn(
      <RealDivergencesScreen timeZone={ZONE} />,
      fakeAdminApi({
        listRealDivergences: jest.fn(async () => ({ items: [DIVERGENCE] })),
        compensateRealDivergence: jest.fn(async () => {
          throw problem(422, 'COMPENSATION_MISMATCH');
        }),
      }),
    );
    await click(`admin-real-divergence-compensate-${DIVERGENCE.divergenceId}`);
    reason('admin-real-compensation-dialog');
    await click('admin-real-compensation-dialog-submit');

    expect(screen.getByTestId('admin-real-compensation-dialog-error')).toHaveTextContent(
      text.errors.COMPENSATION_MISMATCH as string,
    );
  });

  it('the items keep SOL in lamports and skip zero measures', () => {
    expect(compensationItems({ ...DIVERGENCE, lamportsDiff: '-5000', tokenDiffs: [] })).toEqual([
      { asset: 'SOL', amount: '-5000' },
    ]);
    expect(
      compensationItems({
        ...DIVERGENCE,
        lamportsDiff: '0',
        tokenDiffs: [{ mint: MINT, diffBaseUnits: '0' }],
      }),
    ).toEqual([]);
  });

  it('a resolved divergence shows its state and no action', async () => {
    await renderIn(
      <RealDivergencesScreen timeZone={ZONE} />,
      fakeAdminApi({
        listRealDivergences: jest.fn(async () => ({
          items: [{ ...DIVERGENCE, state: 'RESOLVED' }],
        })),
      }),
    );

    expect(
      screen.getByTestId(`admin-real-divergence-${DIVERGENCE.divergenceId}`),
    ).toHaveTextContent('Resolvida');
    expect(
      screen.queryByTestId(`admin-real-divergence-compensate-${DIVERGENCE.divergenceId}`),
    ).toBeNull();
  });
});

describe('A1 tokens and restore', () => {
  it('blocks a token with mint and reason, and unblocks it with the confirmation', async () => {
    const blockRealToken = jest.fn(async () => ({ mint: MINT, reason: 'golpe' }));
    const unblockRealToken = jest.fn(async () => ({ mint: MINT, unblocked: true }));
    await renderIn(
      <RealTokensRoute />,
      fakeAdminApi({
        listRealTokenBlocks: jest.fn(async () => ({
          items: [{ mint: MINT, reason: 'golpe', blockedAt: '2026-11-16T12:00:00Z' }],
        })),
        blockRealToken,
        unblockRealToken,
      }),
    );
    await click('admin-real-token-block');
    fireEvent.change(screen.getByTestId('admin-real-token-mint'), {
      target: { value: 'not a mint' },
    });
    expect(screen.getByTestId('admin-real-token-block-dialog-submit')).toBeDisabled();
    fireEvent.change(screen.getByTestId('admin-real-token-mint'), { target: { value: MINT } });
    reason('admin-real-token-block-dialog', 'golpe');
    await click('admin-real-token-block-dialog-submit');
    expect(blockRealToken).toHaveBeenCalledWith({ mint: MINT, reason: 'golpe' }, 'key-1');

    await click(`admin-real-token-unblock-${MINT}`);
    await click('admin-real-token-unblock-dialog-submit');
    expect(unblockRealToken).toHaveBeenCalledWith(MINT, 'key-2');
  });

  it('a restore not clean yet is refused in text; a confirmation with a reason is recorded', async () => {
    const confirmRealRestore = jest
      .fn()
      .mockRejectedValueOnce(problem(409, 'RESTORE_NOT_CLEAN'))
      .mockResolvedValue({ markerId: 'm1' });
    await renderIn(<RealRestoreRoute />, fakeAdminApi({ confirmRealRestore }));
    await click('admin-real-restore-confirm');
    reason('admin-real-restore-dialog', 'banco restaurado');
    await click('admin-real-restore-dialog-submit');
    expect(screen.getByTestId('admin-real-restore-dialog-error')).toHaveTextContent(
      text.errors.RESTORE_NOT_CLEAN as string,
    );
    await click('admin-real-restore-dialog-submit');

    expect(screen.getByTestId('admin-real-restore-notice')).toHaveTextContent(text.restore.done);
  });

  it('without a restore pending it says so', async () => {
    await renderIn(
      <RealRestoreScreen />,
      fakeAdminApi({
        confirmRealRestore: jest.fn(async () => {
          throw problem(404, 'NOT_FOUND');
        }),
      }),
    );
    await click('admin-real-restore-confirm');
    reason('admin-real-restore-dialog', 'x');
    await click('admin-real-restore-dialog-submit');

    expect(screen.getByTestId('admin-real-restore-dialog-effect')).toHaveTextContent(
      text.restore.none,
    );
  });
});

describe('A1 safety', () => {
  it('nothing of the REAL section goes to the browser storage (U6-NFR1.10)', async () => {
    await renderIn(
      <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />,
      fakeAdminApi({ getRealUser: jest.fn(async () => USER) }),
    );
    await click('admin-real-revoke');

    expect(window.localStorage.length).toBe(0);
    expect(window.sessionStorage.length).toBe(0);
    expect(document.cookie).toBe('');
  });

  it('the REAL label keeps 4.5:1 on its background, in both palettes (U6-NFR6.4)', () => {
    // 261206-frontend-redesign U4 (BR4.1): the colors come from theme.css, which replaced tokens.ts.
    // 261210-restyle-v2 U4 (BR2.1): the label is now the `real` variant of the six-variant badge, so the pair it prints
    // is --badge-real-fg on --badge-real-bg (no longer --background on --real); the same 4.5:1, in both palettes.
    const palettes = themePalettes(
      readFileSync(join(__dirname, '..', '..', 'app', 'theme.css'), 'utf8'),
    );
    for (const colors of [palettes.light, palettes.dark]) {
      expect(
        contrastRatio(colors['badge-real-fg'] as string, colors['badge-real-bg'] as string),
      ).toBeGreaterThanOrEqual(4.5);
    }
  });

  it('Esc closes the dialog without any call and the focus goes back', async () => {
    const api = fakeAdminApi();
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, api);
    // 261213-canvas-fidelity U5 (Q10 A; BR12.1 table): a valid reason on the screen opens the confirmation.
    reason('admin-real-kill-switch', 'teste');
    screen.getByTestId('admin-real-kill-switch-toggle').focus();
    await click('admin-real-kill-switch-toggle');

    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' });

    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(screen.getByTestId('admin-real-kill-switch-toggle')).toHaveFocus();
    expect(api.activateRealKillSwitch).not.toHaveBeenCalled();
  });
});

/**
 * 261210-restyle-v2 U4 (BR3.3 to BR3.5, BR4.3; Q1; US4.3, AC4.3.1): the rail of the REAL tabs and the states in the
 * six-variant badge, with the labels, the test ids and the texts of today.
 */
describe('the REAL section in the canvas style', () => {
  it('the tabs are a rail of pills with the names, order, test ids and aria-current of today', async () => {
    await renderIn(<RealUsersRoute />, fakeAdminApi());

    // 261213-canvas-fidelity U5 (BR1.3; BR12.1 table): the rail is named "Áreas do REAL".
    const nav = screen.getByRole('navigation', { name: 'Áreas do REAL' });
    expect(nav).toHaveAttribute('data-testid', 'admin-real-nav');
    expect(nav).toHaveClass('rounded-full', 'bg-muted');
    const links = within(nav).getAllByRole('link');
    expect(links.map((link) => link.textContent)).toEqual([
      'Usuários',
      'Tokens bloqueados',
      'Kill switch REAL',
      'Divergências',
      'Restauração',
    ]);
    expect(links.map((link) => link.getAttribute('data-testid'))).toEqual([
      'admin-real-nav-users',
      'admin-real-nav-tokens',
      'admin-real-nav-kill-switch',
      'admin-real-nav-divergences',
      'admin-real-nav-restore',
    ]);
    const current = screen.getByTestId('admin-real-nav-users');
    expect(current).toHaveAttribute('aria-current', 'page');
    expect(current).toHaveClass('rounded-full', 'bg-card', 'text-foreground');
    expect(screen.getByTestId('admin-real-nav-tokens')).not.toHaveAttribute('aria-current');
    expect(screen.getByTestId('admin-real-nav-tokens')).not.toHaveClass('bg-card');
  });

  // 261213-canvas-fidelity U5 (BR1.2; BR12.1 table): the hidden "◆" leaves; the badge says only "REAL".
  it('the REAL label is the real badge of the kit, with its text', async () => {
    await renderIn(<RealUsersRoute />, fakeAdminApi());

    const label = screen.getByTestId('admin-real-badge');
    expect(label).toHaveClass('bg-badge-real-bg', 'text-badge-real-fg');
    expect(label.textContent).toBe('REAL');
    expect(label.querySelector('[aria-hidden="true"]')).toBeNull();
  });

  // 261213-canvas-fidelity U5 (FR22.1; BR10.1; BR12.1 table): ACTIVE says "Vigente".
  it.each([
    ['ACTIVE', 'Vigente', 'success'],
    ['QUARANTINE', 'Em quarentena', 'warning'],
    ['NONE', 'Sem liberação', 'neutral'],
    ['BLOCKED', 'Bloqueada', 'error'],
    ['REVOKED', 'Revogada', 'error'],
  ])(
    'the release %s shows "%s" in the %s badge, in the list and in the detail',
    async (state, label, variant) => {
      const user = { ...USER, release: { ...USER.release, state } };
      await renderIn(
        <>
          <RealUsersScreen />
          <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />
        </>,
        fakeAdminApi({
          listRealUsers: jest.fn(async () => ({ items: [user] })),
          getRealUser: jest.fn(async () => user),
        }),
      );

      for (const cell of [
        screen.getByTestId(`admin-real-user-release-${USER_ID}`),
        screen.getByTestId('admin-real-detail-release'),
      ]) {
        const badge = cell.querySelector('[data-slot="badge"]');
        expect(badge).toHaveTextContent(label);
        expect(badge).toHaveClass(`bg-badge-${variant}-bg`);
      }
    },
  );

  it('the recent REAL orders of the detail stay text, never a badge (BR3.8)', async () => {
    await renderIn(
      <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />,
      fakeAdminApi({ getRealUser: jest.fn(async () => USER) }),
    );

    const orders = screen.getByTestId('admin-real-detail-orders');
    // 261213-canvas-fidelity U5 (Q7 A; BR10.4; BR12.1 table): the side and the state in Portuguese, in text.
    expect(orders).toHaveTextContent('Confirmada');
    expect(orders).toHaveTextContent('Compra');
    expect(orders.querySelector('[data-slot="badge"]')).toBeNull();
  });

  it.each([
    ['OPEN', 'Aberta', 'error'],
    ['COMPENSATED', 'Compensada', 'neutral'],
    ['RESOLVED', 'Resolvida', 'success'],
  ])('the divergence %s shows "%s" in the %s badge', async (state, label, variant) => {
    await renderIn(
      <RealDivergencesScreen timeZone={ZONE} />,
      fakeAdminApi({
        listRealDivergences: jest.fn(async () => ({ items: [{ ...DIVERGENCE, state }] })),
      }),
    );

    const badge = screen
      .getByTestId(`admin-real-divergence-state-${DIVERGENCE.divergenceId}`)
      .querySelector('[data-slot="badge"]');
    expect(badge).toHaveTextContent(label);
    expect(badge).toHaveClass(`bg-badge-${variant}-bg`);
  });

  it('the REAL kill switch wraps only the word of the state in the highlight badge, with the effect beside it', async () => {
    await renderIn(
      <RealKillSwitchScreen timeZone={ZONE} />,
      fakeAdminApi({
        getRealKillSwitch: jest.fn(async () => ({
          active: true,
          version: 3,
          activatedAt: '2026-11-16T12:00:00Z',
          reason: 'incidente',
        })),
      }),
    );

    const state = screen.getByTestId('admin-real-kill-switch-state');
    const badge = screen.getByTestId('admin-real-kill-switch-badge');
    expect(state).toContainElement(badge);
    expect(badge.textContent).toBe(text.killSwitch.on);
    expect(badge).toHaveClass('bg-badge-error-bg', 'text-base');
    expect(state).toHaveTextContent(`${text.killSwitch.on} · ${text.killSwitch.onEffect}`);
  });

  it('the REAL kill switch off is the success highlight badge', async () => {
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, fakeAdminApi());

    const badge = screen.getByTestId('admin-real-kill-switch-badge');
    expect(badge.textContent).toBe(text.killSwitch.off);
    expect(badge).toHaveClass('bg-badge-success-bg', 'text-base');
  });
});

/** 261213-canvas-fidelity U5: n code points (the reason is counted in characters, not UTF-16 units). */
function codePointText(count: number): string {
  return '😀'.repeat(count);
}

function noStyle() {
  expect(document.body.querySelectorAll('[style]')).toHaveLength(0);
}

// 261213-canvas-fidelity U5 (BR1.2, BR1.3, BR10.1 to BR10.4; Q7 A, Q11 A, Q12 A; artboards AdminRealUsuarios and
// AdminRealDetalhe; NFR9.1, NFR10.5, NFR13.2, NFR15.5, NFR15.8 to NFR15.10).
describe('U5: REAL users and the detail of a person', () => {
  it('an open divergence is "Aberta" in the destructive text color; none, or no field, is "—"', async () => {
    const open = { ...USER, userId: 'u-open', openDivergences: [DIVERGENCE] };
    const none = { ...USER, userId: 'u-none', openDivergences: [] };
    const absent = { ...USER, userId: 'u-absent', openDivergences: undefined };
    await renderIn(
      <RealUsersScreen />,
      fakeAdminApi({ listRealUsers: jest.fn(async () => ({ items: [open, none, absent] })) }),
    );

    const cells = (id: string) =>
      within(screen.getByTestId(`admin-real-user-${id}`)).getAllByRole('cell');
    const divergence = (id: string) => cells(id)[5] as HTMLElement;
    expect(divergence('u-open')).toHaveTextContent('Aberta');
    expect(within(divergence('u-open')).getByText('Aberta')).toHaveClass('text-destructive');
    expect(divergence('u-none').textContent).toBe('—');
    expect(divergence('u-absent').textContent).toBe('—');
  });

  it('the list reads only the people, never the divergences, in the named list and table', async () => {
    const api = fakeAdminApi({
      listRealUsers: jest.fn(async () => ({
        items: [{ ...USER, openDivergences: [DIVERGENCE] }],
      })),
    });
    await renderIn(<RealUsersRoute />, api);

    expect(screenCalls(api, { inShell: true })).toEqual(['listRealUsers']);
    expect(api.listRealDivergences).not.toHaveBeenCalled();
    const list = screen.getByRole('region', { name: text.users.listLabel });
    expect(within(list).getByRole('region', { name: text.users.tableLabel })).toBeInTheDocument();
    noStyle();
  });

  it('the detail reads only the person, with the data before the recent orders', async () => {
    const api = fakeAdminApi({ getRealUser: jest.fn(async () => USER) });
    await renderIn(<RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />, api);

    expect(screenCalls(api, { inShell: true })).toEqual(['getRealUser']);
    const data = screen.getByRole('region', { name: text.detail.dataLabel });
    const orders = screen
      .getByRole('heading', { level: 2, name: text.detail.orders })
      .closest('section') as HTMLElement;
    expect(orders).toHaveAttribute('aria-labelledby', 'admin-real-detail-orders-title');
    expect(data.compareDocumentPosition(orders) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(within(data).getByTestId('admin-real-detail-data')).toBeInTheDocument();
    noStyle();
  });

  it('the release in force says "Vigente · <data e hora>" in the time zone of the test', async () => {
    await renderIn(
      <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />,
      fakeAdminApi({ getRealUser: jest.fn(async () => USER) }),
    );

    expect(screen.getByTestId('admin-real-detail-release')).toHaveTextContent(
      /^Vigente · 10\/11\/2026,? 09:00$/,
    );
  });

  it('the actions are Liberar, Baixar teto and Desligar REAL, in this order, under "Ações"', async () => {
    await renderIn(
      <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />,
      fakeAdminApi({ getRealUser: jest.fn(async () => USER) }),
    );

    const data = screen.getByRole('region', { name: text.detail.dataLabel });
    expect(within(data).getByRole('heading', { level: 2, name: text.detail.actions })).toBeTruthy();
    expect(
      within(data)
        .getAllByRole('button')
        .map((button) => button.getAttribute('data-testid')),
    ).toEqual(['admin-real-release', 'admin-real-cap', 'admin-real-revoke']);
  });

  it('an unknown side or state is shown as it came; without them the cells are empty', async () => {
    const user: RealAdminUser = {
      ...USER,
      recentOrders: [
        {
          realOrderId: 'o1',
          createdAt: '2026-11-16T13:02:00Z',
          mint: MINT,
          side: 'XYZ',
          state: 'NEW_STATE',
        },
        { realOrderId: 'o2', createdAt: '2026-11-16T13:03:00Z', mint: MINT },
      ],
    };
    await renderIn(
      <RealUserDetailScreen userId={USER_ID} timeZone={ZONE} />,
      fakeAdminApi({ getRealUser: jest.fn(async () => user) }),
    );

    const rows = within(screen.getByTestId('admin-real-detail-orders')).getAllByRole('row');
    const first = within(rows[1] as HTMLElement).getAllByRole('cell');
    expect(first[1]).toHaveTextContent('XYZ');
    expect(first[3]).toHaveTextContent('NEW_STATE');
    const second = within(rows[2] as HTMLElement).getAllByRole('cell');
    expect(second[1]?.textContent).toBe('');
    expect(second[3]?.textContent).toBe('');
  });

  it('sideText and orderStateText: empty, known and unknown codes', () => {
    expect(sideText(undefined)).toBe('');
    expect(sideText('SELL')).toBe('Venda');
    expect(sideText('XYZ')).toBe('XYZ');
    expect(orderStateText(undefined)).toBe('');
    expect(orderStateText('AMBIGUOUS')).toBe('Em conferência');
    expect(orderStateText('NEW_STATE')).toBe('NEW_STATE');
  });

  it('"Usuários" is the current part also on the detail of a person', () => {
    expect(isCurrentPart('/real', '/real/usuarios/abc')).toBe(true);
    expect(isCurrentPart('/real', '/real')).toBe(true);
    expect(isCurrentPart('/real/tokens', '/real/usuarios/abc')).toBe(false);
    expect(isCurrentPart('/real', '/real/tokens')).toBe(false);
  });
});

// 261213-canvas-fidelity U5 (Q10 A; BR10.6; NFR10.4, NFR10.5, NFR13.2, NFR13.3, NFR15.1, NFR15.4): the reason of the
// kill switch REAL on the screen, checked on the screen and in the confirmation, sent exactly trimmed.
describe('U5: the reason of the kill switch REAL on the screen (NFR15.4 cases 1 to 10)', () => {
  function screenReason(value: string) {
    fireEvent.change(screen.getByTestId('admin-real-kill-switch-reason'), { target: { value } });
  }

  it.each([
    ['empty', ''],
    ['501 characters', codePointText(501)],
  ])('(1) a reason %s shows the error on the field and opens nothing', async (_name, value) => {
    const api = fakeAdminApi();
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, api);
    screenReason(value);
    await click('admin-real-kill-switch-toggle');

    const field = screen.getByTestId('admin-real-kill-switch-reason');
    const error = screen.getByTestId('admin-real-kill-switch-reason-error');
    expect(field).toHaveAttribute('aria-invalid', 'true');
    expect(field.getAttribute('aria-describedby')).toContain(error.id);
    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(api.activateRealKillSwitch).not.toHaveBeenCalled();
    expect(api.deactivateRealKillSwitch).not.toHaveBeenCalled();
  });

  it.each([1, 500])('(2) a reason of %s character(s) opens the confirmation', async (count) => {
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, fakeAdminApi());
    screenReason(codePointText(count));
    await click('admin-real-kill-switch-toggle');

    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
    expect(screen.getByTestId('admin-real-kill-switch-dialog-submit')).toBeEnabled();
  });

  it('(3) and (4) the confirmation shows the trimmed reason as text, has no field, and sends it trimmed', async () => {
    const api = fakeAdminApi();
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, api);
    screenReason('  motivo  ');
    await click('admin-real-kill-switch-toggle');

    const dialog = screen.getByRole('alertdialog');
    expect(screen.getByTestId('admin-real-kill-switch-dialog-reason-text').textContent).toBe(
      'motivo',
    );
    expect(within(dialog).queryByRole('textbox')).toBeNull();
    await click('admin-real-kill-switch-dialog-submit');
    expect(api.activateRealKillSwitch).toHaveBeenCalledWith({ reason: 'motivo' }, 'key-1');
  });

  it('(5) an error of the server and "Tentar de novo" send the same key', async () => {
    const activateRealKillSwitch = jest
      .fn()
      .mockRejectedValueOnce(problem(503, 'SERVICE_UNAVAILABLE'))
      .mockResolvedValueOnce({ active: true, version: 1, changed: true });
    await renderIn(
      <RealKillSwitchScreen timeZone={ZONE} />,
      fakeAdminApi({ activateRealKillSwitch }),
    );
    screenReason('motivo');
    await click('admin-real-kill-switch-toggle');
    await click('admin-real-kill-switch-dialog-submit');
    expect(screen.getByTestId('admin-real-kill-switch-dialog-error')).toBeInTheDocument();
    expect(screen.getByTestId('admin-real-kill-switch-dialog-submit')).toHaveTextContent(
      text.retry,
    );
    await click('admin-real-kill-switch-dialog-submit');

    expect(activateRealKillSwitch).toHaveBeenCalledTimes(2);
    expect(activateRealKillSwitch.mock.calls[0]?.[1]).toBe(
      activateRealKillSwitch.mock.calls[1]?.[1],
    );
  });

  it.each([
    ['empty', ''],
    ['501 characters', codePointText(501)],
  ])(
    '(6) and (10) the dialog given a reason %s disables "Confirmar" and shows the error at once',
    (_name, value) => {
      const onSubmit = jest.fn();
      render(
        <AdminActionDialog
          title="Ação"
          effect="Efeito"
          testId="d"
          state={{ kind: 'idle' }}
          reasonText={value}
          onSubmit={onSubmit}
          onClose={() => undefined}
        />,
      );

      expect(screen.getByTestId('d-submit')).toBeDisabled();
      expect(screen.getByTestId('d-reason-error')).toHaveTextContent(
        value === '' ? text.reason.empty : text.reason.tooLong,
      );
      fireEvent.click(screen.getByTestId('d-submit'));
      expect(onSubmit).not.toHaveBeenCalled();
      expect(screen.queryByTestId('d-reason')).toBeNull();
    },
  );

  it('(7) the field is empty after a change that worked', async () => {
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, fakeAdminApi());
    screenReason('motivo');
    await click('admin-real-kill-switch-toggle');
    await click('admin-real-kill-switch-dialog-submit');

    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(screen.getByTestId('admin-real-kill-switch-reason')).toHaveValue('');
  });

  it('(7) the field keeps the text after Cancelar, after Esc and after an error with the dialog closed', async () => {
    const activateRealKillSwitch = jest.fn().mockRejectedValue(problem(503, 'SERVICE_UNAVAILABLE'));
    await renderIn(
      <RealKillSwitchScreen timeZone={ZONE} />,
      fakeAdminApi({ activateRealKillSwitch }),
    );
    screenReason('motivo');

    await click('admin-real-kill-switch-toggle');
    await click('admin-real-kill-switch-dialog-cancel');
    expect(screen.getByTestId('admin-real-kill-switch-reason')).toHaveValue('motivo');

    await click('admin-real-kill-switch-toggle');
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' });
    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(screen.getByTestId('admin-real-kill-switch-reason')).toHaveValue('motivo');

    await click('admin-real-kill-switch-toggle');
    await click('admin-real-kill-switch-dialog-submit');
    expect(screen.getByTestId('admin-real-kill-switch-dialog-error')).toBeInTheDocument();
    await click('admin-real-kill-switch-dialog-cancel');
    expect(screen.getByTestId('admin-real-kill-switch-reason')).toHaveValue('motivo');
  });

  it('(8) a reason with markup is shown as text', async () => {
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, fakeAdminApi());
    screenReason('<b>motivo</b>');
    await click('admin-real-kill-switch-toggle');

    const shown = screen.getByTestId('admin-real-kill-switch-dialog-reason-text');
    expect(shown.textContent).toBe('<b>motivo</b>');
    expect(shown.querySelector('b')).toBeNull();
  });

  it('(9) typing removes the error of the screen, and a valid click opens the confirmation without it', async () => {
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, fakeAdminApi());
    await click('admin-real-kill-switch-toggle');
    expect(screen.getByTestId('admin-real-kill-switch-reason-error')).toBeInTheDocument();

    screenReason('m');
    expect(screen.queryByTestId('admin-real-kill-switch-reason-error')).toBeNull();
    await click('admin-real-kill-switch-toggle');
    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
    expect(screen.queryByTestId('admin-real-kill-switch-reason-error')).toBeNull();
  });

  it('the card "O que muda" has the two effects and the named field before the button', async () => {
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, fakeAdminApi());

    const effect = screen.getByRole('region', { name: text.killSwitch.effectLabel });
    expect(within(effect).getByRole('heading', { level: 2 })).toHaveTextContent(
      text.killSwitch.whatChanges,
    );
    expect(effect).toHaveTextContent(text.killSwitch.onLine);
    expect(effect).toHaveTextContent(text.killSwitch.offLine);
    const field = screen.getByLabelText(text.reason.label);
    expect(field).toBe(screen.getByTestId('admin-real-kill-switch-reason'));
    expect(field).toHaveAccessibleDescription(text.reason.count(0));
    expect(
      field.compareDocumentPosition(screen.getByTestId('admin-real-kill-switch-toggle')) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(screen.getByRole('region', { name: text.killSwitch.stateLabel })).toBeInTheDocument();
    noStyle();
  });

  it('reads only the kill switch REAL on opening and after typing', async () => {
    const api = fakeAdminApi();
    await renderIn(<RealKillSwitchRoute />, api);
    expect(screenCalls(api, { inShell: true })).toEqual(['getRealKillSwitch']);

    screenReason('motivo');
    expect(screenCalls(api, { inShell: true })).toEqual(['getRealKillSwitch']);
    expect(api.getRealKillSwitch).toHaveBeenCalledTimes(1);
  });

  it('nothing of the reason goes to the browser storage', async () => {
    await renderIn(<RealKillSwitchScreen timeZone={ZONE} />, fakeAdminApi());
    screenReason('motivo');
    await click('admin-real-kill-switch-toggle');
    await click('admin-real-kill-switch-dialog-cancel');

    expect(window.localStorage.length).toBe(0);
    expect(window.sessionStorage.length).toBe(0);
    expect(document.cookie).toBe('');
  });
});

// 261213-canvas-fidelity U5 (BR10.5, BR10.7, BR10.8; artboards AdminRealTokens, AdminRealDivergencias,
// AdminRealRestaurar; NFR13.2, NFR15.3).
describe('U5: REAL tokens, divergences and restore', () => {
  it('the divergences have the five column headers in order, with "Estado", in the named list', async () => {
    const api = fakeAdminApi({
      listRealDivergences: jest.fn(async () => ({ items: [DIVERGENCE] })),
    });
    await renderIn(<RealDivergencesRoute />, api);

    const list = screen.getByRole('region', { name: text.divergences.listLabel });
    expect(
      within(list)
        .getAllByRole('columnheader')
        .map((header) => header.textContent),
    ).toEqual(['Estado', 'Carteira do bot', 'Aberta em', 'Medida (rede menos registro)', 'Ações']);
    expect(within(list).getByRole('region', { name: text.divergences.tableLabel })).toBeTruthy();
    expect(screenCalls(api, { inShell: true })).toEqual(['listRealDivergences']);
  });

  it.each([
    ['with a list', [{ mint: MINT, reason: 'golpe', blockedAt: '2026-11-16T12:00:00Z' }]],
    ['empty', []],
  ])(
    'the tokens say the effect on the screen, %s, and read only the blocks',
    async (_name, items) => {
      const api = fakeAdminApi({ listRealTokenBlocks: jest.fn(async () => ({ items })) });
      await renderIn(<RealTokensRoute />, api);

      expect(screen.getByText(text.tokens.effectOnScreen)).toBeInTheDocument();
      expect(screenCalls(api, { inShell: true })).toEqual(['listRealTokenBlocks']);
      noStyle();
    },
  );

  it('"+ Bloquear token" sits on the line of the tabs', async () => {
    await renderIn(<RealTokensRoute />, fakeAdminApi());

    const row = screen.getByTestId('admin-real-nav').parentElement as HTMLElement;
    expect(row).toContainElement(screen.getByTestId('admin-real-token-block'));
  });

  it('the restore says its effect on the screen and reads nothing on opening', async () => {
    const api = fakeAdminApi();
    await renderIn(<RealRestoreRoute />, api);

    const section = screen.getByRole('region', { name: text.sections.restore });
    expect(section).toHaveTextContent(text.restore.intro);
    expect(section).toHaveTextContent(text.restore.effect);
    expect(screen.getByTestId('admin-real-restore-confirm')).toBeEnabled();
    expect(screenCalls(api, { inShell: true })).toEqual([]);
  });
});
