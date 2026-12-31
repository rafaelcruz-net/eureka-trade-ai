/**
 * pt-BR texts of the bot screens (S4 wizard, bot list, S5 bot screen; NFR14.1), part of the single catalog of the
 * guest app ({@code messages.bots}). Market terms stay in English with an explanation shown on hover and focus. No
 * text promises profit (project.md); every state and reason is written, never shown by color alone.
 */
export const botMessages = {
  paperLabel: 'MODO PAPER (simulado)',
  menu: 'Bots PAPER',
  // U9 (BR6.2): the h1 of the list equals the menu item "Bots PAPER".
  listTitle: 'Bots PAPER',
  activeCounter: (active: number, limit: number) => `${active} de ${limit} bots ativos`,
  loading: 'Carregando os bots…',
  error: 'Não foi possível carregar os bots agora.',
  retry: 'Tentar de novo',
  empty: 'Você ainda não tem bots.',
  createFirst: 'Criar o primeiro bot',
  create: 'Criar bot',
  resumeDraft: 'Retomar',
  open: 'Abrir',
  stateFilter: 'Filtrar por estado',
  allStates: 'Todos os estados',
  states: {
    DRAFT: 'Rascunho',
    VALIDATED: 'Pronto para iniciar',
    ACTIVE: 'Ativo',
    PAUSED: 'Pausado',
    CLOSING_PENDING: 'Encerramento pendente',
    STOPPED: 'Encerrado',
  } as Record<string, string>,
  reasons: {
    PERSON: 'pausado por você',
    DAILY_LOSS: 'perda diária atingida',
    DRAWDOWN: 'drawdown atingido',
    SYSTEM: 'pausado pelo sistema',
    ADMIN_RELEASED: 'pausado pela administração; retome quando quiser',
    WAITING_ACTIVE_SLOT:
      'não voltou a operar porque já há 3 bots ativos; retome quando houver vaga',
  } as Record<string, string>,
  resumesAt: (time: string, zone: string) => `volta a operar às ${time}, ${zone}`,
  create_: {
    title: 'Novo bot',
    strategy: 'Estratégia modelo',
    name: 'Nome do bot',
    nameHelp: 'De 1 a 60 caracteres.',
    submit: 'Criar rascunho',
    creating: 'Criando o rascunho…',
    error: 'Não foi possível criar o rascunho. Tente de novo.',
    nameRequired: 'Informe um nome de 1 a 60 caracteres.',
  },
  wizard: {
    title: 'Assistente do bot',
    // 261213-canvas-fidelity U3 (BR2.1, BR2.2, BR3.1; WebBotNovo): the list "Etapas" counts the creation as step 1;
    // the h2 of the progress names the step by its number on the screen.
    stepIndicator: (step: number, name: string) => `Etapa ${step} de 5: ${name}`,
    stepListLabel: 'Etapas',
    paperSteps: ['Estratégia', 'Seleção de tokens', 'Saldo virtual', 'Limites', 'Revisão'],
    realSteps: ['Estratégia', 'Seleção de tokens', 'Limites REAL da conta', 'Revisão', 'Início'],
    back: 'Voltar',
    next: 'Continuar',
    saving: 'Salvando a etapa…',
    saveError: 'Não foi possível salvar a etapa. Tente de novo.',
    loading: 'Carregando o rascunho…',
    loadError: 'Não foi possível abrir o rascunho.',
    parameters: 'Parâmetros da estratégia',
    range: (min: string, max: string, step: string, unit: string) =>
      `De ${min} a ${max} ${unit}, em passos de ${step}`,
    defaultValue: (value: string) => `Padrão: ${value}`,
    selection: 'Seleção de tokens',
    selectionHelp:
      'Informe tokens da rede Solana pelo endereço do mint e, se quiser, regras sobre os dados do scanner. Exemplo: liquidez maior ou igual a 10.000 USDC.',
    tokenMint: 'Endereço do mint',
    addToken: 'Adicionar token',
    removeToken: 'Remover token',
    rule: 'Regra',
    ruleField: 'Campo',
    ruleOperator: 'Condição',
    ruleValue: 'Valor',
    addRule: 'Adicionar regra',
    removeRule: 'Remover regra',
    ruleFields: {
      LIQUIDITY: 'Liquidez (USDC)',
      VOLUME_24H: 'Volume 24 h (USDC)',
      HOLDERS: 'Holders',
      AGE_MINUTES: 'Idade (minutos)',
      RISK_SCORE: 'Indicador de risco (0 a 100)',
    } as Record<string, string>,
    operators: { GTE: 'maior ou igual a', LTE: 'menor ou igual a' } as Record<string, string>,
    nextUnavailable: 'Escolha pelo menos um token ou uma regra para continuar.',
    balance: 'Saldo virtual',
    balanceHelp: (cap: string) => `De 100 a ${cap} USDC; padrão 1.000 USDC. É dinheiro simulado.`,
    limits: 'Limites',
    review: 'Revisão',
    hypotheses:
      'A simulação usa o preço de referência de mercado, o spread, o impacto pela liquidez consumida e as taxas da política vigente. Resultados simulados não garantem resultados reais.',
    start: 'Iniciar bot PAPER',
    starting: 'Iniciando bot PAPER',
    // 261121-paper-real-unico U1 (BR1.6): the start of a REAL bot says so.
    startReal: 'Iniciar bot real',
    startingReal: 'Iniciando bot real',
    startError: 'O bot não foi iniciado e continua salvo. Tente de novo.',
    startLimit: '3 de 3 bots ativos. Pause ou encerre outro bot para iniciar este.',
    startSystem: 'Pausado pelo sistema: o início está indisponível agora.',
    fromScanner: 'Token vindo do scanner adicionado à seleção.',
  },
  /**
   * 261201-bot-delete-discovery U1 (BR1.1, BR1.5, BR2.8, BR4.3, BR5.1 to BR5.3): the automatic discovery. The five
   * fields always in the order Liquidez, Volume 24 h, Holders, Idade, Risco; no sentence promises a result (BR5.2).
   */
  discovery: {
    kindLegend: 'Como o bot escolhe os tokens',
    // 261213-canvas-fidelity U3 (BR2.4, BR2.7, WebBotNovo): the names and the descriptions of the canvas.
    kinds: {
      DISCOVERY: 'Descoberta automática',
      CUSTOM_RULES: 'Meus filtros',
      TOKENS: 'Escolher tokens',
    } as Record<string, string>,
    kindHelp: {
      DISCOVERY: 'O bot procura os tokens sozinho, com o filtro padrão.',
      CUSTOM_RULES: 'O bot procura tokens com as regras que você definir.',
      TOKENS: 'O bot avalia só os tokens que você escolher.',
    } as Record<string, string>,
    fieldOrder: [
      'LIQUIDITY',
      'VOLUME_24H',
      'HOLDERS',
      'AGE_MINUTES',
      'RISK_SCORE',
    ] as readonly string[],
    fields: {
      LIQUIDITY: 'Liquidez',
      VOLUME_24H: 'Volume 24 h',
      HOLDERS: 'Holders',
      AGE_MINUTES: 'Idade',
      RISK_SCORE: 'Risco',
    } as Record<string, string>,
    units: {
      LIQUIDITY: 'US$',
      VOLUME_24H: 'US$',
      HOLDERS: 'holders',
      AGE_MINUTES: 'minutos',
      RISK_SCORE: 'de 0 a 100',
    } as Record<string, string>,
    // 261216-web-canvas-fidelity U3 (BR3.7, BR3.12; Q13, D3-12; WebBot): the columns of "Tokens do último ciclo".
    lastCycleColumns: ['LIQUIDITY', 'HOLDERS'] as readonly string[],
    rule: (field: string, operator: string, value: string, unit: string) =>
      `${field} ${operator === 'LTE' ? 'menor ou igual a' : 'maior ou igual a'} ${value} ${unit}`,
    defaultFilter: (version: number) => `Filtro padrão (versão ${version})`,
    ownFilters: 'Meus filtros',
    chosenTokens: 'Tokens escolhidos',
    filterLoading: 'Carregando o filtro padrão…',
    filterError: 'Não foi possível carregar o filtro padrão.',
    filterBlocks: 'Carregue o filtro padrão para continuar.',
    realUnavailable: 'A descoberta automática ainda não está disponível no modo real.',
    realWarning:
      'Este bot escolhe sozinho os tokens que compra, com o seu SOL, dentro do filtro, dos limites e da lista de bloqueio.',
    realAccept: 'Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL',
    realAcceptNeeded: 'Marque a caixa acima para continuar.',
    realAcceptRefused: 'Confirme que entende que o bot escolhe sozinho os tokens antes de salvar.',
    addRule: 'Adicionar regra',
    rulesHelp: 'De 1 a 5 regras, uma por campo.',
    rulesNeeded: 'Adicione pelo menos uma regra para continuar.',
    tokensNeeded: 'Adicione pelo menos um token para continuar.',
    repeatedField: 'Use no máximo uma regra por campo.',
    lastCycleTitle: 'Tokens do último ciclo',
    lastCycleLoading: 'Carregando os tokens do último ciclo…',
    lastCycleError: 'Não foi possível carregar os tokens do último ciclo.',
    searching: 'Ainda procurando tokens.',
    emptyCycle: 'Nenhum token passou no filtro no último ciclo.',
    // 261213-canvas-fidelity U3 (BR4.6, WebBot): "Ciclo de <data e hora>"; the date stays, so an old cycle is never
    // read as one of today.
    cycleAt: (when: string) => `Ciclo de ${when}`,
    onlyExits: {
      FILTER_UNAVAILABLE: 'O filtro padrão não pôde ser lido neste ciclo; o bot só avaliou saídas.',
      LISTING_UNAVAILABLE:
        'Os dados do scanner não puderam ser lidos neste ciclo; o bot só avaliou saídas.',
      SELECTION_CHANGED: 'A seleção mudou durante o ciclo; o bot só avaliou saídas.',
    } as Record<string, string>,
    token: 'Token',
    source: 'Fonte',
    observedAt: 'Horário do dado',
    // 261213-canvas-fidelity U1 (BR3.1, BR3.2): the screen text of a missing value; the code keeps `unknown`.
    unknown: 'desconhecido',
    tableLabel: 'Tokens escolhidos no último ciclo',
    edit: 'Editar seleção',
    editBlocked: 'Pause o bot para editar a seleção.',
    editTitle: 'Editar a seleção de tokens',
    editIntro: 'A mudança vale a partir do próximo ciclo. O estado e os limites do bot não mudam.',
    editSave: 'Salvar seleção',
    editCancel: 'Cancelar',
    editConflict:
      'O bot mudou enquanto a seleção era gravada. Feche e abra de novo para ver a versão atual.',
    editError: 'Não foi possível salvar a seleção. Tente de novo.',
  },
  limitFields: {
    maxOrderSize: {
      label: 'Tamanho máximo por ordem',
      unit: 'USDC',
      blocks: 'Impede uma compra maior que esse valor.',
    },
    maxTokenExposure: {
      label: 'Exposição máxima por token',
      unit: 'USDC',
      blocks: 'Impede acumular mais que esse valor em um único token.',
    },
    maxTotalExposure: {
      label: 'Exposição total máxima',
      unit: 'USDC',
      blocks: 'Impede ter mais que esse valor em posições abertas.',
    },
    maxDailyLoss: {
      label: 'Perda diária máxima',
      unit: 'USDC',
      blocks: 'Ao atingir essa perda no dia UTC, o bot pausa até a meia-noite UTC.',
    },
    maxDrawdown: {
      label: 'Drawdown máximo',
      unit: '%',
      blocks: 'Ao cair esse percentual a partir do maior patrimônio, o bot pausa.',
    },
    maxSlippage: {
      label: 'Slippage máximo',
      unit: '%',
      blocks: 'Impede uma ordem com custo de execução estimado acima desse percentual.',
    },
    minLiquidity: {
      label: 'Liquidez mínima',
      unit: 'USDC',
      blocks: 'Impede operar tokens com liquidez abaixo desse valor.',
    },
    minIntervalSeconds: {
      label: 'Intervalo mínimo entre operações',
      unit: 's',
      blocks: 'Impede duas operações do bot em menos tempo que esse.',
    },
  } as Record<string, { label: string; unit: string; blocks: string }>,
  glossary: {
    slippage: 'Slippage: diferença entre o preço de referência e o preço simulado da execução.',
    drawdown: 'Drawdown: queda do patrimônio virtual a partir do maior valor já atingido.',
    takeProfit: 'Take profit: alvo de lucro em que a posição é vendida.',
    stopLoss: 'Stop loss: limite de perda em que a posição é vendida.',
  },
  validation: {
    notDecimal: 'Informe um número decimal.',
    range: (min: string, max: string, step: string) =>
      `Use um valor de ${min} a ${max}, em passos de ${step}.`,
    selectionEmpty: 'Escolha pelo menos um token ou uma regra de seleção.',
    tooManyTokens: 'Escolha no máximo 10 tokens.',
    tooManyRules: 'Use no máximo 5 regras.',
    badMint: 'Endereço do token inválido.',
    repeatedToken: 'Token repetido na lista.',
    ruleValue: 'Informe um número decimal não negativo.',
    balanceFormat: 'Informe um valor em USDC com até 6 casas.',
    balanceCap: 'O saldo virtual máximo é 10.000,00 USDC.',
    balanceMin: 'O saldo virtual mínimo é 100,00 USDC.',
    positive: 'Informe um valor maior que zero.',
    percent: 'Informe um percentual maior que 0 e até 100.',
    nonNegative: 'Informe um valor igual ou maior que zero.',
    interval: 'Informe pelo menos 1 segundo.',
    orderAboveToken: 'O tamanho por ordem não pode passar da exposição por token.',
    tokenAboveTotal: 'A exposição por token não pode passar da exposição total.',
  },
  detail: {
    loading: 'Carregando o bot…',
    error: 'Não foi possível carregar o bot agora.',
    notFound: 'Bot não encontrado.',
    state: 'Estado',
    limits: 'Limites em uso',
    limitsVersion: (version: number) => `Versão ${version} dos limites`,
    pause: 'Pausar',
    resume: 'Retomar',
    stop: 'Encerrar',
    editLimits: 'Editar limites',
    working: 'Enviando…',
    commandError: 'Não foi possível concluir agora. O estado mostrado é o último confirmado.',
    resumeLoss: (loss: string) =>
      `A perda do dia já é ${loss} USDC; aumente o limite de perda diária para retomar.`,
    resumeLimit: '3 de 3 bots ativos: pause ou encerre outro bot para retomar este.',
    resumeSystem: 'Pausado pelo sistema: a retomada está indisponível agora.',
    invalidTransition: 'Essa ação não vale no estado atual do bot.',
    dayUsage: 'Uso do dia (UTC)',
    exposure: (current: string, max: string) => `Exposição atual: ${current} de ${max} USDC`,
    dayLoss: (current: string, max: string) => `Perda do dia: ${current} de ${max} USDC`,
    dayUsageUnavailable: 'O uso do dia aparece depois que o bot for iniciado.',
    stale: (time: string) =>
      `Os dados de mercado estão desatualizados (última atualização ${time}). O bot pode ficar sem operar até eles voltarem a ficar frescos.`,
    staleUnknownTime:
      'Os dados de mercado estão desatualizados. O bot pode ficar sem operar até eles voltarem.',
    pausedPositions: 'As posições não serão fechadas enquanto o bot estiver pausado.',
    noTrades: 'Nenhuma operação simulada até agora.',
    rulesInUse: 'Regras em uso',
    rejections: 'Ordens recusadas',
    showRejections: 'ver motivos',
    noRejections: 'Nenhuma recusa.',
    rejectionsError: 'Não foi possível carregar as recusas agora.',
    duplicate: 'decisão já avaliada',
    rejectionReasons: {
      ORDER_SIZE: 'tamanho máximo por ordem',
      TOKEN_EXPOSURE: 'exposição máxima por token',
      TOTAL_EXPOSURE: 'exposição total máxima',
      SLIPPAGE: 'slippage máximo',
      MIN_LIQUIDITY: 'liquidez mínima',
      STALE_DATA: 'dados desatualizados',
      INTERVAL: 'intervalo mínimo',
      DUPLICATE: 'decisão já avaliada',
      INSUFFICIENT_PAPER_BALANCE: 'saldo PAPER insuficiente',
      DAILY_LOSS: 'perda diária máxima',
      DRAWDOWN: 'drawdown máximo',
      ACCOUNT_RESTRICTED: 'conta com restrição',
    } as Record<string, string>,
    decisions: 'Decisões',
    noDecisions: 'Nenhuma decisão registrada ainda.',
    decisionsError: 'Não foi possível carregar as decisões agora.',
    actions: { BUY: 'Comprar', SELL: 'Vender', HOLD: 'Manter', NO_TRADE: 'Não operar' } as Record<
      string,
      string
    >,
    loadMore: 'Carregar mais',
    satisfied: 'atendido',
    notSatisfied: 'não atendido',
  },
  stopDialog: {
    title: 'Encerrar o bot?',
    intro:
      'As posições abertas serão fechadas ao preço de referência. Sem preço confiável, ficam em encerramento pendente até haver preço.',
    noPositions: 'O bot não tem posições abertas.',
    // 261229-cadastro-usuario U5 (F6 item 3): the positions could not be read; never "no positions".
    positionsLoading: 'Lendo as posições…',
    positionsUnread: 'Não foi possível ler as posições agora. Encerrar o bot continua possível.',
    confirm: 'Encerrar bot',
    cancel: 'Cancelar',
  },
  limitsDialog: {
    title: 'Editar limites',
    intro:
      'A nova versão vale só para as próximas decisões; as operações já registradas mantêm a versão delas.',
    confirm: 'Salvar nova versão',
    cancel: 'Cancelar',
  },
  // 261206-frontend-redesign U2 (W4; BR2.1): the headers of the table of the bot list and the name of its region.
  // 261213-canvas-fidelity U3 (BR1.2 to BR1.4, WebBots): the card "Lista de bots", its region "Tabela de bots" and the
  // column "Seleção".
  listTable: {
    card: 'Lista de bots',
    region: 'Tabela de bots',
    name: 'Nome',
    state: 'Estado',
    selection: 'Seleção',
    actions: 'Ações',
  },
  // 261206-frontend-redesign U2 (W7; BR2.3, BR2.4): the parts of the bot screen. 261213-canvas-fidelity U3 (BR4.8):
  // the bar of shortcuts and the parts "Resumo" and "Filtros e último ciclo" are gone.
  detailParts: {
    result: 'Resultado',
    limits: 'Limites e uso',
    activity: 'Atividade',
  },
  // 261213-canvas-fidelity U3 (BR4.2 to BR4.6, WebBot): the section of the state, the line of the selection and of the
  // cycle, the summary cards and the two sections of the canvas.
  detailCanvas: {
    stateSection: 'Estado do bot',
    cycleEvery: 'ciclo a cada 5 min',
    selectionLine: (kind: string, cycle: string) => `${kind} · ${cycle}`,
    filtersInUse: 'Filtros em uso',
    // 261216-web-canvas-fidelity U3 (BR3.12; WebBot): the line of the default filter on the screen of the bot.
    defaultFilterLine: (version: number) => `Filtro padrão, versão ${version}`,
    cyclePromise: 'no máximo 10 por ciclo, nunca com dado desconhecido',
    cycleLine: (at: string, promise: string) => `${at} · ${promise}`,
    // 261216-web-canvas-fidelity U3 (BR3.12; WebBot): "Ciclo das 21:10", the time in the zone of the person.
    cycleOf: (time: string) => `Ciclo das ${time}`,
  },
  summaryCards: {
    region: 'Resumo do bot',
    virtualBalance: 'Saldo virtual',
    pnl: 'P&L',
    positions: 'Posições abertas',
    orders: 'Ordens PAPER',
    noValue: '—',
    loading: 'Carregando…',
    error: 'Indisponível agora.',
    retry: (label: string) => `Tentar de novo: ${label}`,
  },
} as const;
