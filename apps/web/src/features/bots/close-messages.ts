/**
 * 261201-bot-delete-discovery U4 (M6 REAL; functional-spec.md F6; BR5.2): the texts of the closing of the REAL positions
 * of a stopped bot, in Portuguese (Brazil). Every situation has its text besides any color; never a promise of result.
 */
export const closeMessages = {
  title: 'Encerrar posições',
  intro: 'Cada token do bot é vendido, um de cada vez, só na quantidade que é do próprio bot.',
  warning:
    'As vendas saem da carteira do bot e o SOL fica nela. Cada venda tem saída mínima pela cotação.',
  request: 'Encerrar posições',
  requesting: 'Pedindo…',
  close: 'Fechar',
  retry: 'Tentar de novo',
  deleteBot: 'Excluir bot',
  tableLabel: 'Posições do encerramento',
  columns: { token: 'Token', quantity: 'Quantidade', situation: 'Situação', reason: 'Motivo' },
  previewLabel: 'Posições que serão vendidas',
  previewIntro:
    'Estas posições são do próprio bot e serão vendidas, cada uma na quantidade mostrada agora:',
  previewLoading: 'Lendo as posições do bot…',
  previewInSale: 'em venda',
  statuses: {
    CLOSING: 'Vendendo',
    CLOSED: 'Vendida',
    NO_ROUTE: 'Sem rota de venda',
    FAILED: 'Falhou',
  } as Record<string, string>,
  requestStatuses: {
    OPEN: 'As vendas estão em andamento. Esta tela se atualiza sozinha.',
    COMPLETED: 'Todas as posições foram vendidas. Agora você pode excluir o bot.',
    PARTIALLY_FAILED: 'Algumas posições não foram vendidas. Você pode tentar de novo.',
  } as Record<string, string>,
  /** 261229-cadastro-usuario U5 (F6 item 5): the end where deleting the bot is not possible. */
  completedKeepingBot: 'Todas as posições foram vendidas. O SOL está na carteira do bot.',
  /** The reasons the server sends untranslated (the code of the sale or the reason of the item). */
  reasons: {
    OTHER_SALE_IN_PROGRESS: 'Outra venda deste token está em andamento.',
    BOT_ORDER_IN_PROGRESS: 'O bot tem outra ordem em andamento.',
    REAL_DISABLED: 'O modo real está desligado.',
    EXIT_GUARD_WAIT: 'Uma saída automática deste token está sendo cancelada.',
    POSITIONS_UNAVAILABLE: 'Não foi possível ler as posições do bot.',
    NO_ROUTE: 'Não há rota de venda para este token agora.',
    SIGNING_REFUSED: 'A assinatura foi recusada pela política de segurança.',
    SIGNING_DEADLINE_EXPIRED: 'O prazo para assinar a venda terminou.',
    USER_REJECTED: 'A venda foi recusada na sua carteira.',
    SLIPPAGE_EXCEEDED: 'O preço mudou além da derrapagem permitida.',
    LIQUIDATION: 'A venda foi cancelada por "Vender tudo e sacar".',
    MODE_LOWERED: 'A venda foi cancelada porque o modo da carteira mudou.',
    PAUSED: 'A carteira do bot está pausada.',
    RISK_REJECTED: 'A venda foi recusada pelos controles de risco.',
  } as Record<string, string>,
  otherReason: 'A venda não foi concluída.',
  realDisabled: 'O modo real está desligado. Use o saque para retirar o SOL.',
  alreadyOpen: 'As posições deste bot já estão sendo vendidas. Volte em alguns minutos.',
  orderInProgress: 'O bot ainda tem uma ordem em andamento. Tente em alguns minutos.',
  noOpenPositions: 'Este bot não tem posições abertas.',
  notStopped: 'Pare o bot antes de encerrar as posições.',
  positionsUnavailable: 'Não foi possível ler as posições do bot agora. Tente de novo.',
  failed: 'Não foi possível pedir o encerramento agora. Tente de novo.',
  readFailed: 'Não foi possível atualizar a situação agora. A tela tenta de novo.',
} as const;
