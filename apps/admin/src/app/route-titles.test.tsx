import { render, screen } from '@testing-library/react';
import type { ComponentType } from 'react';
import StatusRoute from '@/app/page';
import InvitesRoute from '@/app/convites/page';
import FeedbackRoute from '@/app/feedback/page';
import DefaultFilterRoute from '@/app/filtro-padrao/page';
import KillSwitchRoute from '@/app/kill-switch/page';
import BetaGoalsRoute from '@/app/metas/page';
import WaitlistRoute from '@/app/lista-de-espera/page';
import DataRequestsRoute from '@/app/pedidos/page';
import RegisterDataRequestRoute from '@/app/pedidos/novo/page';
import DataRequestRoute from '@/app/pedidos/[id]/page';
import RealUsersRoute from '@/app/real/page';
import RealUserRoute from '@/app/real/usuarios/[id]/page';
import RealTokensRoute from '@/app/real/tokens/page';
import RealKillSwitchRoute from '@/app/real/kill-switch/page';
import RealDivergencesRoute from '@/app/real/divergencias/page';
import RealRestoreRoute from '@/app/real/restauracao/page';
import UsersRoute from '@/app/usuarios/page';
import { tokenStore } from '@/lib/auth/token-store';
import { messages } from '@/lib/i18n/messages';
import { Providers, fakeAdminApi } from '@/test-support';

jest.mock('next/navigation', () => ({
  usePathname: () => '/',
  useRouter: () => ({ push: jest.fn(), replace: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  useParams: () => ({ id: 'req-1' }),
}));

/**
 * 261213-canvas-fidelity U1 (contract C4; BR2.3, BR2.10). The titles of the routes live beside routes.test.tsx, which
 * keeps the health route in the node environment; these render the pages in jsdom. Every route of the admin shows the h1 of today in the top
 * bar of the frame, with its id of today (`/pedidos/novo` gains data-request-new-title) and the REAL label inside the
 * h1 of the six screens of the REAL section. `/pedidos/[id]` is dynamic: the title of the list while it loads, then
 * the title of the request.
 */
const ROUTES: ReadonlyArray<[string, ComponentType, string | RegExp, string, boolean]> = [
  ['/', StatusRoute, messages.status.title, 'status-title', false],
  ['/convites', InvitesRoute, messages.invites.title, 'invites-title', false],
  // 261221-site-comercial U3 (BR4.8): the waitlist.
  ['/lista-de-espera', WaitlistRoute, messages.waitlist.title, 'waitlist-title', false],
  // 261229-cadastro-usuario U6 (US5.1): the people with an account.
  ['/usuarios', UsersRoute, messages.users.title, 'users-title', false],
  ['/feedback', FeedbackRoute, messages.feedback.title, 'feedback-title', false],
  [
    '/filtro-padrao',
    DefaultFilterRoute,
    messages.defaultFilter.title,
    'default-filter-title',
    false,
  ],
  ['/kill-switch', KillSwitchRoute, messages.killSwitch.title, 'kill-switch-title', false],
  ['/metas', BetaGoalsRoute, messages.betaGoals.title, 'beta-goals-title', false],
  ['/pedidos', DataRequestsRoute, messages.dataRequests.title, 'data-requests-title', false],
  [
    '/pedidos/novo',
    RegisterDataRequestRoute,
    messages.dataRequests.form.title,
    'data-request-new-title',
    false,
  ],
  ['/pedidos/[id]', DataRequestRoute, /^Pedido|^Pedidos de titular/, 'data-request-title', false],
  ['/real', RealUsersRoute, 'REAL · Usuários', 'admin-real-users-title', true],
  [
    '/real/usuarios/[id]',
    RealUserRoute,
    'REAL · Detalhe do usuário',
    'admin-real-detail-title',
    true,
  ],
  ['/real/tokens', RealTokensRoute, 'REAL · Tokens bloqueados', 'admin-real-tokens-title', true],
  [
    '/real/kill-switch',
    RealKillSwitchRoute,
    'Kill switch REAL',
    'admin-real-kill-switch-title',
    true,
  ],
  [
    '/real/divergencias',
    RealDivergencesRoute,
    'REAL · Divergências',
    'admin-real-divergences-title',
    true,
  ],
  ['/real/restauracao', RealRestoreRoute, 'REAL · Restauração', 'admin-real-restore-title', true],
];

describe('the title of each route of the admin', () => {
  beforeEach(() => tokenStore.clear());

  it('covers the 15 routes of BR2.10, the waitlist and the users', () => {
    expect(ROUTES).toHaveLength(17);
    expect(new Set(ROUTES.map(([path]) => path)).size).toBe(17);
  });

  it.each(ROUTES)('%s shows its h1 in the top bar', async (_path, Route, title, id, real) => {
    render(
      <Providers api={fakeAdminApi()}>
        <Route />
      </Providers>,
    );

    const heading = await screen.findByRole('heading', { level: 1 });
    expect(screen.getByRole('banner')).toContainElement(heading);
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(heading).toHaveAttribute('id', id);
    if (typeof title === 'string') {
      expect(heading.firstChild?.textContent).toBe(title);
    } else {
      expect(heading.textContent).toMatch(title);
    }
    expect(heading.querySelector('[data-testid="admin-real-badge"]') !== null).toBe(real);
    expect(screen.getByRole('main')).toHaveAttribute('aria-labelledby', id);
  });
});
