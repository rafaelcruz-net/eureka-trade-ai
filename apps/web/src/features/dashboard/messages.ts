/**
 * pt-BR texts of the dashboard S2 and of the shell of the logged screens (NFR14.1), part of the single catalog of the
 * guest app ({@code messages.dashboard} and {@code messages.nav}). Every state, reason, sign and order status is
 * written, never shown by color alone (BR2.4); values are always called simulated and nothing promises profit
 * (BR8.2, project.md).
 */
export const dashboardMessages = {
  title: 'Painel',
  paperLabel: 'MODO PAPER (simulado)',
  updatedAt: (time: string) => `Atualizado às ${time}`,
  notYetUpdated: 'Aguardando a primeira atualização',
  loading: 'Carregando…',
  retry: 'Tentar de novo',
  bots: {
    title: 'Bots PAPER',
    loading: 'Carregando os bots…',
    error: 'Não foi possível carregar os bots agora. Os outros quadros continuam funcionando.',
    counts: (active: number, limit: number) => `Ativos: ${active} de ${limit}`,
    paused: (count: number) => `Pausados: ${count}`,
    empty: 'Nenhum bot PAPER em uso',
    openScanner: 'Abrir scanner',
    createBot: 'Criar bot PAPER',
    drafts: (count: number) =>
      count === 1 ? 'Você tem 1 rascunho' : `Você tem ${count} rascunhos`,
    continueDraft: 'Continuar rascunho',
    stopped: (count: number) => (count === 1 ? '1 encerrado' : `${count} encerrados`),
    draftsCount: (count: number) => (count === 1 ? '1 rascunho' : `${count} rascunhos`),
    allBots: 'Ver todos os bots',
    state: 'Estado',
    pause: 'Pausar',
    pausing: 'Pausando…',
    pauseLabel: (name: string) => `Pausar o bot ${name}`,
    pauseFailed: 'Não foi possível pausar agora.',
    pauseConflict: 'O bot já não estava ativo.',
    paused_: (name: string) => `Bot ${name} pausado por você`,
    stateChanged: (name: string, state: string, reasons: string) =>
      reasons ? `Bot ${name}: ${state} (${reasons})` : `Bot ${name}: ${state}`,
  },
  lastTrade: {
    label: 'Última operação',
    loading: 'Carregando a última operação…',
    error: 'Não foi possível carregar a última operação agora.',
    none: 'Nenhuma operação ainda',
    line: (time: string, bot: string, side: string, token: string, status: string) =>
      `${time} — ${bot} — ${side} ${token} — ${status}`,
    unknownBot: 'bot',
    sides: { BUY: 'Compra', SELL: 'Venda' } as Record<string, string>,
    statuses: {
      FILLED: 'preenchida',
      PARTIALLY_FILLED: 'parcial',
      NOT_FILLED: 'não preenchida',
      CLOSE_PENDING: 'fechamento pendente',
    } as Record<string, string>,
    notFilledWithReason: (reason: string) => `não preenchida: ${reason}`,
    announced: (bot: string, side: string) => `Nova operação simulada do bot ${bot}: ${side}`,
  },
  // 261121-paper-real-unico U3 (BR7.1): the cards by mode replace the card "P&L PAPER (simulado)" of the UTC day.
  modes: {
    title: 'Resultados por modo · desde o início',
    intro:
      'O resultado simulado e o resultado real ficam em cartões separados e nunca são somados.',
    // 261213-canvas-fidelity U2 (BR5.2): the footer lines of the board "Main".
    paperFooter: 'Simulado: não é dinheiro real.',
    neverAdded: 'Os dois modos nunca são somados.',
  },
  // 261213-canvas-fidelity U2 (BR5.3, BR5.8): the card "Do scanner", the first 4 tokens of the list.
  scanner: {
    title: 'Do scanner',
    loading: 'Carregando os tokens…',
    empty: 'Nenhum token na lista ainda.',
    error: 'Não foi possível carregar os tokens agora. Os outros quadros continuam funcionando.',
    unknown: 'desconhecido',
    columns: { token: 'Token', source: 'Fonte', price: 'Preço', change: 'Variação 24h' },
  },
  // 261211-canvas-charts U1 (BR5.1 to BR5.9; NFR9.1, NFR9.4, NFR11.3): the card of the chart of the P&L PAPER.
  chart: {
    title: 'P&L PAPER',
    description: 'Evolução do resultado simulado. Só PAPER, nunca somado ao modo real.',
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
  reconciliation: {
    loading: 'Carregando a reconciliação…',
    reconciled: (time: string) => `Reconciliado às ${time}`,
    reconciledNoTime: 'Reconciliado',
    divergent: (count: number) => (count === 1 ? '1 divergência' : `${count} divergências`),
    pending: 'Ainda não conferido',
    error: 'Reconciliação indisponível agora',
  },
  notices: {
    region: 'Avisos de dados',
    // 261213-canvas-fidelity U2 (BR5.1): the notice of the board "Main".
    simulatedSource: 'Fonte simulada ativa. Os dados de mercado não são reais.',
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
