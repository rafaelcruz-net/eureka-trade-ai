/**
 * 261229-cadastro-usuario U5: the texts of the bots of who can only leave (boards 11 BotsSoSaidas and 19 BotSoSaidas).
 */
export const botExitMessages = {
  list: {
    title: 'Bots',
    sentence: 'Abra um bot para encerrá-lo ou encerrar as posições.',
    region: 'Seus bots',
    columns: { bot: 'Bot', mode: 'Modo', state: 'Estado' },
    loading: 'Carregando os seus bots…',
    error: 'Não foi possível carregar os seus bots agora.',
    empty: 'Você não tem bots.',
    retry: 'Tentar de novo',
  },
  detail: {
    title: 'Bot',
    sentence: 'Você pode encerrar o bot e as posições.',
    loading: 'Carregando o bot…',
    error: 'Não foi possível carregar o bot agora.',
    retry: 'Tentar de novo',
    stop: 'Encerrar',
    stopping: 'Encerrando…',
    closePositions: 'Encerrar posições',
    stopFirst: 'Para vender as posições, encerre o bot primeiro.',
    closeNow: 'O bot está encerrado. Agora você pode vender as posições.',
    stopped: 'O bot está encerrado.',
    following: 'Encerrando o bot. Esta tela se atualiza sozinha.',
    stillStopping: 'O bot ainda está encerrando.',
    refresh: 'Atualizar',
    orders: (count: number) => `Ordens: ${count}.`,
    ordersUnread: 'Não foi possível contar as ordens agora.',
    paperSale: 'No simulado não há venda manual de uma posição.',
    positions: (name: string) => `Posições de ${name}`,
    columns: { token: 'Token', quantity: 'Quantidade' },
    positionsLoading: 'Lendo as posições…',
    positionsError: 'Não foi possível ler as posições agora.',
    noPositions: 'O bot não tem posições abertas.',
  },
} as const;
