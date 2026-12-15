/**
 * 261113-trading-real-bot U6 (BR9; A1; functional-spec.md F6): the pt-BR texts of the REAL section of the administrator
 * app. Every state is written, never color alone. Text received from the server is always rendered as text.
 */
export const adminRealMessages = {
  nav: 'REAL',
  badge: 'REAL',
  // 261213-canvas-fidelity U5 (BR1.3): the name of the rail of the parts of the REAL section.
  tabsLabel: 'Áreas do REAL',
  loading: 'Carregando…',
  retry: 'Tentar de novo',
  cancel: 'Cancelar',
  confirm: 'Confirmar',
  sending: 'Enviando…',
  noData: 'sem dado',
  more: 'Carregar mais',
  supportCode: (id: string) => `Código para o suporte: ${id}`,
  genericError: 'Não foi possível concluir. Tente de novo.',
  sections: {
    users: 'Usuários',
    tokens: 'Tokens bloqueados',
    killSwitch: 'Kill switch REAL',
    divergences: 'Divergências',
    restore: 'Restauração',
  },
  reason: {
    label: 'Motivo (obrigatório, de 1 a 500 caracteres)',
    count: (length: number) => `${length} de 500 caracteres`,
    empty: 'Escreva o motivo da ação.',
    tooLong: 'O motivo passa de 500 caracteres.',
  },
  /** BR9.3: the refusals of the server with their own text; any other shows the `detail` of the ProblemDetail. */
  errors: {
    FOUNDER_FIRST: 'Libere primeiro a carteira do fundador na mainnet.',
    PILOT_FULL: 'Limite de 20 convidados atingido',
    RELEASE_EXISTS: 'Esta pessoa já tem uma liberação aberta nesta rede.',
    NO_BOT_WALLET: 'Esta pessoa não tem carteira do bot ativa.',
    TERMS_V3_MISSING: 'Esta pessoa ainda não aceitou os termos do REAL.',
    CAP_ONLY_LOWERED: 'O administrador só pode baixar o teto.',
    COMPENSATION_MISMATCH: 'Os valores não conferem com a medida da divergência.',
    DIVERGENCE_NOT_OPEN: 'Esta divergência já não está aberta.',
    RESTORE_NOT_CLEAN:
      'Ainda há carteiras sem conferência limpa depois da restauração. Veja as divergências abertas.',
    NOT_FOUND: 'Não encontrado.',
    IDEMPOTENCY_CONFLICT: 'Este pedido já foi enviado com outros dados; tente de novo',
    NETWORK: 'Sem conexão com o servidor. Tente de novo.',
    TIMEOUT: 'O servidor demorou a responder. Tente de novo.',
  } as Record<string, string>,
  users: {
    title: 'REAL · Usuários',
    empty: 'Nenhuma pessoa com carteira do bot.',
    error: 'Não foi possível carregar os usuários.',
    columns: {
      user: 'Usuário',
      mode: 'Modo',
      cap: 'Teto',
      balance: 'Saldo REAL',
      release: 'Liberação',
      divergence: 'Divergência',
      detail: 'Detalhe',
    },
    detail: 'Detalhe',
    noDivergence: '—',
    // 261213-canvas-fidelity U5 (BR10.1; Q11 A): the names of the list and of its table, and an open divergence.
    listLabel: 'Usuários do REAL',
    tableLabel: 'Tabela de usuários do REAL',
    divergenceOpen: 'Aberta',
  },
  release: {
    NONE: 'Sem liberação',
    QUARANTINE: 'Em quarentena',
    // 261213-canvas-fidelity U5 (FR22.1; BR10.1): the release in force says "Vigente", as the artboard.
    ACTIVE: 'Vigente',
    BLOCKED: 'Bloqueada',
    REVOKED: 'Revogada',
  } as Record<string, string>,
  modes: {
    SIGNED: 'Assinada',
    AUTO_EXITS: 'Automática nas saídas',
    AUTO_FULL: 'Automática',
  } as Record<string, string>,
  detail: {
    title: 'REAL · Detalhe do usuário',
    error: 'Não foi possível carregar o usuário.',
    // 261213-canvas-fidelity U5 (BR10.2): the name of the section of the data of the person.
    dataLabel: 'Dados do usuário',
    mainWallet: 'Carteira principal',
    botWallet: 'Carteira do bot',
    mode: 'Modo',
    cap: 'Teto',
    balance: 'Saldo total',
    release: 'Liberação',
    pauses: 'Pausas',
    noPauses: 'Nenhuma',
    orders: 'Ordens recentes',
    noOrders: 'Nenhuma ordem.',
    // 261206-frontend-redesign U4 (BR4.10): the columns of the dense table of the recent orders.
    orderColumns: { createdAt: 'Data e hora', side: 'Lado', token: 'Token', state: 'Estado' },
    actions: 'Ações',
    releaseAction: 'Liberar',
    releaseTitle: 'Liberar o REAL',
    releaseEffect: (network: string) =>
      `A liberação na rede ${network} entra em quarentena de 24 horas e vale depois dos portões verdes.`,
    network: 'Rede',
    revokeAction: 'Desligar REAL',
    revokeTitle: 'Desligar o REAL desta pessoa',
    revokeEffect:
      'A liberação é revogada na hora; as ordens não enviadas são canceladas e o saque continua.',
    capAction: 'Baixar teto',
    capTitle: 'Baixar o teto',
    capLabel: 'Novo teto em SOL',
    capEffect: (cap: string) => `O teto passa a ${cap} na hora. O administrador só baixa o teto.`,
    capInvalid: 'Informe um teto em SOL, menor que o atual, com até 9 casas decimais.',
    done: 'Ação registrada.',
  },
  // 261213-canvas-fidelity U5 (BR10.4; Q7 A): the side and the state of a recent order in Portuguese, the texts of the
  // REAL catalog of apps/web; an unknown code is shown as it came.
  sides: { BUY: 'Compra', SELL: 'Venda' } as Readonly<Record<string, string>>,
  orderStates: {
    PROPOSED: 'Proposta',
    QUOTED: 'Cotada',
    SIGNED: 'Assinada',
    SENT: 'Enviada',
    CONFIRMED: 'Confirmada',
    FAILED: 'Falhou',
    AMBIGUOUS: 'Em conferência',
    CANCELLED: 'Cancelada',
  } as Readonly<Record<string, string>>,
  tokens: {
    title: 'REAL · Tokens bloqueados',
    empty: 'Nenhum token bloqueado.',
    error: 'Não foi possível carregar os tokens bloqueados.',
    block: '+ Bloquear token',
    blockTitle: 'Bloquear token',
    blockEffect: 'Nenhuma carteira do bot compra este token a partir do registro.',
    mintLabel: 'Endereço do token (mint)',
    mintInvalid: 'Informe um endereço de token válido.',
    unblock: 'Desbloquear',
    unblockTitle: 'Desbloquear token',
    unblockEffect: (mint: string) =>
      `O token ${mint} volta a poder ser comprado pelas carteiras do bot.`,
    reason: 'Motivo',
    blockedAt: 'Bloqueado em',
    // 261206-frontend-redesign U4 (BR4.10): the columns of the dense table of the blocked tokens.
    columns: { token: 'Token', reason: 'Motivo', blockedAt: 'Bloqueado em', actions: 'Ações' },
    // 261213-canvas-fidelity U5 (BR10.5): the names of the list and of its table, and the effect on the screen.
    listLabel: 'Tokens bloqueados',
    tableLabel: 'Tabela de tokens bloqueados',
    effectOnScreen: 'Nenhuma carteira do bot compra um token bloqueado a partir do registro.',
  },
  killSwitch: {
    title: 'Kill switch REAL',
    // 261213-canvas-fidelity U5 (BR10.6; artboard AdminRealKill): the texts of the artboard, with curly quotes.
    separate: 'Este é o kill switch das carteiras do bot (REAL). O do PAPER fica em “Kill switch”.',
    stateLabel: 'Estado do kill switch REAL',
    effectLabel: 'Efeito',
    whatChanges: 'O que muda',
    onLine: 'Ligado: novas ordens REAL bloqueadas para todos; saques liberados.',
    offLine: 'Desligado: as carteiras do bot voltam a poder operar; nenhum bot é religado sozinho.',
    offState: 'As carteiras do bot podem operar.',
    on: 'Ligado',
    off: 'Desligado',
    onEffect: 'Novas ordens REAL bloqueadas para todos; saques liberados',
    offEffect: 'As carteiras do bot voltam a poder operar; nenhum bot é religado sozinho.',
    activate: 'Ligar kill switch REAL',
    deactivate: 'Desligar kill switch REAL',
    activateTitle: 'Ligar o kill switch REAL',
    deactivateTitle: 'Desligar o kill switch REAL',
    since: (time: string) => `Ligado desde ${time}`,
    error: 'Não foi possível carregar o kill switch REAL.',
    cancelled: (count: number) => `${count} ordem(ns) não enviada(s) cancelada(s).`,
  },
  divergences: {
    title: 'REAL · Divergências',
    empty: 'Nenhuma divergência aberta.',
    error: 'Não foi possível carregar as divergências.',
    states: { OPEN: 'Aberta', COMPENSATED: 'Compensada', RESOLVED: 'Resolvida' } as Record<
      string,
      string
    >,
    openedAt: 'Aberta em',
    wallet: 'Carteira do bot',
    measure: 'Medida (rede menos registro)',
    sol: 'SOL',
    compensate: 'Compensar',
    compensateTitle: 'Lançamento compensatório',
    compensateEffect:
      'Os valores vêm da medida da última reconciliação; a próxima reconciliação decide se a divergência se resolve.',
    // 261213-canvas-fidelity U5 (BR10.7): the names of the list and of its table.
    listLabel: 'Divergências',
    tableLabel: 'Tabela de divergências',
    // 261206-frontend-redesign U4 (BR4.10): the columns of the dense table of the divergences.
    // 261213-canvas-fidelity U5 (BR10.7): "Estado" in place of "Situação", as the artboard.
    columns: {
      state: 'Estado',
      wallet: 'Carteira do bot',
      openedAt: 'Aberta em',
      measure: 'Medida (rede menos registro)',
      actions: 'Ações',
    },
  },
  restore: {
    title: 'REAL · Restauração',
    intro:
      'Depois de uma restauração do banco, confirme quando todas as carteiras do bot vierem limpas na conferência.',
    confirm: 'Confirmar restauração',
    confirmTitle: 'Confirmar a restauração',
    effect: 'As pausas da restauração saem e o REAL volta a operar.',
    done: 'Restauração confirmada.',
    none: 'Não há restauração pendente.',
  },
} as const;
