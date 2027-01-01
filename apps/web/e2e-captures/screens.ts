/**
 * 261216-web-canvas-fidelity U1 (BR1.9; US1.6; team.md "Capturas por parte"): the filter of screens of the capture
 * suite. CAPTURE_SCREENS holds the names of the captures to take, separated by commas (for example
 * `W01-entrar,W02-painel`); empty or absent, the suite takes every screen of both apps. A name the suite does not know
 * fails the run before any screen is taken, instead of running with no screen at all. Spaces around a name and empty
 * entries (two commas, a comma at the end) are ignored; a repeated name counts once.
 *
 * The names are those of the PNG files (`<name>-<width>.png`), one closed list per test of captures.spec.ts.
 */
export const CAPTURE_GROUPS = {
  /** The entry, the dashboard, the scanner and its states (the test "U1" of the web app). */
  U1: [
    'W01-entrar',
    'W02-painel',
    'W02-painel-menu',
    'W03-scanner',
    'W03-scanner-detalhe',
    'W03-scanner-unknown',
    'W03-scanner-vazio',
    'W03-scanner-erro',
  ],
  /** The screens of the PAPER, the account, the invitation, the new acceptance and the legal pages ("U2"). */
  U2: [
    'W04-bots',
    'W05-bots-novo',
    'W06-assistente',
    'W07-bot',
    'W08-pnl',
    'W09-conta',
    'W10-convite',
    'W11-convite-codigo',
    'W12-novo-aceite',
    'W13-termos',
    'W14-privacidade',
  ],
  /** The screens of the REAL ("U3"; the test also takes W02, W03, W04 and W09 again with the REAL wallet). */
  U3: [
    'W15-real',
    'W16-real-ativacao',
    'W17-real-carteira',
    'W18-real-deposito-saque',
    'W19-real-modo',
    'W20-real-ordens',
  ],
  /** The administrator app ("U4"). */
  U4: [
    'A00-entrar',
    'A01-estado',
    'A01-estado-menu',
    'A02-convites',
    'A02-convites-emitir',
    'A03-feedback',
    'A04-filtro-padrao',
    'A05-metas',
    'A06-kill-switch',
    'A07-pedidos',
    'A08-pedidos-novo',
    'A09-pedido',
    'A10-real',
    'A11-real-usuario',
    'A12-real-divergencias',
    'A13-real-kill-switch',
    'A14-real-restauracao',
    'A15-real-tokens',
    'A16-termos',
    'A17-privacidade',
    'A18-lista-de-espera',
    // 261229-cadastro-usuario U6 (boards 14 to 16 and 18).
    'A19-usuarios',
    'A20-usuarios-vazio',
    'A21-usuarios-sem-resultado',
    'A22-usuarios-erro',
    'A23-usuarios-corrigir',
    'A24-usuarios-corrigir-mudou',
    'A25-usuarios-corrigir-falhou',
    'A26-usuarios-corrigido',
    // 261229-cadastro-usuario U7 (board 16); A19 shows the blocked row and the buttons (board 14).
    'A27-usuarios-bloquear',
    'A28-usuarios-bloqueado',
    'A29-usuarios-desbloquear',
  ],
  /** The screens of an account that can only leave (261229-cadastro-usuario "U5"; boards 8 to 11 and 19 to 22). */
  U5: [
    'W21-cadastro-pendente',
    'W22-cadastro-recusado',
    'W23-bots-so-saidas',
    'W24-bot-so-saidas',
    'W25-saque-so-saidas',
    'W26-ordens-so-saidas',
    'W27-conta-so-pedidos',
    // 261229-cadastro-usuario U7 (board 10).
    'W33-conta-bloqueada',
  ],
  /** The registration inside the account (261229-cadastro-usuario "U6"; boards 12, 13 and 18). */
  U6: [
    'W28-conta-cadastro',
    'W29-conta-cadastro-alterar',
    'W30-conta-cadastro-salvo',
    'W31-conta-cadastro-mudou',
    'W32-conta-cadastro-falhou',
  ],
} as const;

export type CaptureGroup = keyof typeof CAPTURE_GROUPS;

/** Every capture name the suite can take, in the order of the suite. */
export const ALL_CAPTURE_NAMES: ReadonlyArray<string> = Object.values(CAPTURE_GROUPS).flat();

/** The screens a run takes: every screen (`all`) or the closed set the filter names. */
export type ScreenFilter = { all: true } | { all: false; names: ReadonlySet<string> };

/**
 * Reads the value of CAPTURE_SCREENS. Throws an Error naming every unknown name (and the known ones), so the run fails
 * before it starts.
 */
export function parseScreenFilter(
  raw: string | undefined,
  known: ReadonlyArray<string> = ALL_CAPTURE_NAMES,
): ScreenFilter {
  const names = (raw ?? '')
    .split(',')
    .map((name) => name.trim())
    .filter((name) => name !== '');
  if (names.length === 0) {
    return { all: true };
  }
  const unknown = [...new Set(names.filter((name) => !known.includes(name)))];
  if (unknown.length > 0) {
    throw new Error(
      `CAPTURE_SCREENS names screens the capture suite does not know: ${unknown.join(', ')}. ` +
        `Known screens: ${known.join(', ')}.`,
    );
  }
  return { all: false, names: new Set(names) };
}

/** Whether the run takes this capture. */
export function wants(filter: ScreenFilter, name: string): boolean {
  return filter.all || filter.names.has(name);
}

/**
 * Whether the run takes any capture of a test of the suite; a test with none is skipped with the reason, so a run of
 * one part never signs in to an app it does not photograph. U3 also takes W02, W03, W04 and W09 again.
 */
export function wantsAny(filter: ScreenFilter, group: CaptureGroup): boolean {
  const names: ReadonlyArray<string> =
    group === 'U3'
      ? [...CAPTURE_GROUPS.U3, 'W02-painel', 'W03-scanner', 'W04-bots', 'W09-conta']
      : CAPTURE_GROUPS[group];
  return names.some((name) => wants(filter, name));
}
