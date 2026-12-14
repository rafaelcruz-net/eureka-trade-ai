import { GUEST_ROUTES, HOME, safeOrigin } from '@/features/auth/origin';
import { safeOrigin as reExported } from '@/features/auth/login-flow';

/** U3 Passo 19 (BR4.2, NFR6.11): the return after the entry accepts only internal guest routes. */
describe('safeOrigin', () => {
  it.each([
    ['//exemplo.com'],
    ['https://exemplo.com'],
    ['/\\exemplo.com'],
    ['/%2F%2Fexemplo.com'],
    ['/%2f%2fexemplo.com'],
    ['\t//exemplo.com'],
    ['\n//exemplo.com'],
    ['/scanner\n'],
    ['javascript:alert(1)'],
    ['/admin'],
    ['/admin/convites'],
    ['/rota-inexistente'],
    ['/entrar'],
    ['/convite/AAAA'],
    ['/%E0%A4%A'],
    // 261213-canvas-fidelity U2 (BR4.5, Q7): only the exact path /bots/new is a guest route.
    ['/bots/new/../admin'],
    ['/bots/newx'],
    ['/bots/new/3f2a'],
    ['/bots/3f2a'],
    [''],
    [null],
    [undefined],
  ])('turns %j into the home page', (value) => {
    expect(safeOrigin(value as string | null | undefined)).toBe(HOME);
  });

  it.each([
    ['/scanner'],
    ['/conta'],
    // Regression (Build and Test of 261109-termos-lgpd): /bots and /pnl went back to the dashboard.
    ['/bots'],
    ['/pnl'],
    ['/scanner?pagina=2'],
    ['/scanner#lista'],
    ['/scanner?minHolders=10&sort=AGE'],
    // 261213-canvas-fidelity U2 (BR4.5; founder decision Q7): the return of "Criar bot PAPER com este token".
    ['/bots/new'],
    ['/bots/new?chain=solana&mint=TestMintSearch111111111111111111111111111111'],
  ])('keeps the guest route %s', (value) => {
    expect(safeOrigin(value)).toBe(value);
  });

  it('the home page is the dashboard and the guest routes are listed (U9)', () => {
    expect(HOME).toBe('/');
    // 261213-canvas-fidelity U2 (BR4.5; founder decision Q7 of 2026-12-14): /bots/new joins the list.
    expect(GUEST_ROUTES).toEqual(['/', '/scanner', '/conta', '/bots', '/pnl', '/bots/new']);
    expect(reExported('/conta')).toBe('/conta');
    expect(safeOrigin('/')).toBe('/');
  });
});
