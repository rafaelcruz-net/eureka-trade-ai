/**
 * pt-BR texts of the dashboard S2 and of the shell of the logged screens (NFR14.1), part of the single catalog of the
 * guest app ({@code messages.dashboard} and {@code messages.nav}). Every state, reason, sign and order status is
 * written, never shown by color alone (BR2.4); values are always called simulated and nothing promises profit
 * (BR8.2, project.md).
 *
 * 261216-web-canvas-fidelity U2 (BR2.6 to BR2.9, BR2.12 to BR2.14; board Main): the texts of the board - the two
 * balance cards, the chart, "Do scanner" and the table "Seus bots". "Pausar", the counts "Ativos: N de 3", the line
 * "Última operação", the drafts and stopped bots and the reconciliation left the dashboard (Q2, decision of the
 * founder).
 */
export const dashboardMessages = {
  title: 'Painel',
  paperLabel: 'MODO PAPER (simulado)',
  updatedAt: (time: string) => `Atualizado às ${time}`,
  notYetUpdated: 'Aguardando a primeira atualização',
  loading: 'Carregando…',
  retry: 'Tentar de novo',
  unknown: 'desconhecido',
  // 261216-web-canvas-fidelity U2 (BR2.5 to BR2.7, BR2.14): the two balance cards, never added.
  balances: {
    paperTitle: 'Simulado · PAPER',
    realTitle: 'Real · carteira do bot',
    usd: 'US$',
    sol: 'SOL',
    loading: 'Carregando o saldo…',
    paperError: 'Não foi possível carregar o patrimônio simulado agora.',
    realError: 'Não foi possível carregar o saldo da carteira do bot agora.',
    periodPnl: 'P&L do período',
    activeBots: (count: number) => (count === 1 ? '1 bot ativo' : `${count} bots ativos`),
    paperFooter: 'Simulado: não é dinheiro real.',
    neverAdded: 'Os dois modos nunca são somados.',
    paperUnknown: {
      NOT_MARKED: 'Ainda sem a primeira marcação de preço.',
      PRICE_UNKNOWN: 'Sem preço confiável para alguma posição agora.',
      STALE: 'A última marcação tem mais de 5 minutos.',
      READ_FAILED: 'Não foi possível ler o patrimônio agora.',
    } as Record<string, string>,
    realNoWallet: 'A carteira do bot ainda não foi ativada.',
    realUnknown: 'Não foi possível saber agora se o modo real está disponível.',
  },
  bots: {
    title: 'Seus bots',
    newBot: 'Novo bot',
    region: 'Tabela de bots',
    loading: 'Carregando os bots…',
    error: 'Não foi possível carregar os bots agora. Os outros quadros continuam funcionando.',
    empty: 'Nenhum bot em uso',
    openScanner: 'Abrir scanner',
    createBot: 'Criar bot PAPER',
    columns: {
      name: 'Nome',
      mode: 'Modo',
      state: 'Estado',
      pnl: 'P&L',
      lastOrder: 'Última ordem',
    },
    pnlLoading: 'Carregando…',
    noOrder: 'Nenhuma ordem',
    lastOrderLabel: (relative: string, full: string) => `${relative}, em ${full}`,
    stateChanged: (name: string, state: string, reasons: string) =>
      reasons ? `Bot ${name}: ${state} (${reasons})` : `Bot ${name}: ${state}`,
  },
  // The announcement of a new simulated order of the live channel (BR7.1 of U9); nothing is shown in a card.
  trades: {
    unknownBot: 'bot',
    sides: { BUY: 'Compra', SELL: 'Venda' } as Record<string, string>,
    announced: (bot: string, side: string) => `Nova operação simulada do bot ${bot}: ${side}`,
  },
  // 261213-canvas-fidelity U2 (BR5.3, BR5.8): the card "Do scanner", the first 4 tokens of the list.
  scanner: {
    title: 'Do scanner',
    loading: 'Carregando os tokens…',
    empty: 'Nenhum token na lista ainda.',
    error: 'Não foi possível carregar os tokens agora. Os outros quadros continuam funcionando.',
    unknown: 'desconhecido',
    // 261216-web-canvas-fidelity U2 (BR2.12; board Main): the change without a value is "sem dado".
    noData: 'sem dado',
  },
  // 261211-canvas-charts U1 (BR5.1 to BR5.9; NFR9.1, NFR9.4, NFR11.3): the card of the chart of the P&L PAPER.
  chart: {
    title: 'P&L PAPER',
    period: 'Período',
    loading: 'Carregando o gráfico…',
    emptyWithBot: 'Ainda não há histórico. O primeiro ponto aparece em até 1 hora.',
    emptyNoBot: 'Crie um bot PAPER para ver a evolução do seu resultado.',
    error: 'Não foi possível carregar o gráfico agora. Os outros quadros continuam funcionando.',
    // 261213-canvas-fidelity U1 (BR3.1, BR3.2): the screen text of a missing value; the code keeps `unknown`.
    unknown: 'desconhecido',
    gapLegend: 'horas sem dado no período',
    historySince: (when: string) => `histórico desde ${when}`,
    periods: { '1D': '1 dia', '7D': '7 dias', '30D': '30 dias' },
    directions: {
      UP: 'em alta',
      DOWN: 'em baixa',
      FLAT: 'estável',
      INSUFFICIENT: 'sem dados suficientes',
    },
    label: (period: string, direction: string, withGap: boolean) =>
      `Gráfico do P&L PAPER simulado, ${period}, ${direction}${withGap ? ', com horas sem dado' : ''}`,
  },
  notices: {
    region: 'Avisos de dados',
    // 261216-web-canvas-fidelity U2 (BR2.12; board Main): the notice of the board, its first sentence in bold.
    simulatedSourceLead: 'Fonte simulada ativa.',
    simulatedSourceRest: 'Os dados de mercado não são reais.',
    sourcesOk: (time: string) => `Dados: OK ${time}`,
    sourcesLoading: 'Verificando as fontes de dados…',
    sourcesError: 'Não foi possível verificar as fontes de dados agora.',
    sourceStale: (name: string, time: string) => `Fonte ${name} sem atualização desde ${time}`,
    sourceFailed: (name: string, time: string) =>
      `Fonte ${name} com falha; última atualização às ${time}`,
    sourceNever: (name: string) => `Fonte ${name} ainda não coletou`,
    sourceBack: (name: string) => `Fonte ${name} voltou a atualizar`,
    outdated: (time: string) =>
      `Os valores podem estar desatualizados; última atualização às ${time}`,
    outdatedNoTime: 'Os valores podem estar desatualizados.',
    lost: 'Atualização automática interrompida; tentando de novo',
    resumed: 'Atualização automática retomada',
  },
} as const;

/** The shell of the logged screens S2 to S8 (BR6.1 to BR6.4): main navigation in the order of the mockup. */
export const navMessages = {
  label: 'Navegação principal',
  appName: 'MemeTrade Analytics',
  // 261213-canvas-fidelity U1 (BR2.4; artboards WebNav and Entrar): the brand of the menu and of the entry.
  brand: 'MemeTrade',
  paperMode: 'MODO PAPER (simulado)',
  items: {
    dashboard: 'Painel',
    scanner: 'Scanner',
    bots: 'Bots PAPER',
    pnl: 'P&L PAPER',
    account: 'Conta',
  },
  wallet: 'Carteira',
  walletLabel: (masked: string) => `Carteira ${masked}`,
  notices: 'Avisos',
  // 261206-frontend-redesign U1 (BR1.13, interaction-spec "menu em painel lateral"): the button that opens the main
  // navigation in a side panel below 1280 px.
  menu: 'Menu',
} as const;
