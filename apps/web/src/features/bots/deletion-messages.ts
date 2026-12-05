/**
 * 261201-bot-delete-discovery U2 (M5, M7, M8, M11; interaction-spec.md C5, C7, C8): the texts of the deletion of a bot,
 * in Portuguese (Brazil). Never a promise of result; the history and the P&L stay in the report of the mode.
 */
export const deletionMessages = {
  action: 'Excluir',
  actionLabel: (name: string) => `Excluir o bot ${name}`,
  cancel: 'Cancelar',
  close: 'Fechar',
  deleting: 'Excluindo…',
  retry: 'Tentar de novo',
  mark: {
    title: 'Excluir o bot',
    body: (name: string, mode: string) =>
      `“${name}” (${mode}) sai da sua lista de bots e para de operar. O histórico e o resultado continuam no relatório do modo.`,
    undoHint: 'Você poderá desfazer por alguns segundos.',
    confirm: 'Excluir',
  },
  hardDelete: {
    title: 'Apagar o rascunho',
    body: (name: string) =>
      `O rascunho “${name}” nunca operou e será apagado. Isso não pode ser desfeito.`,
    confirm: 'Apagar rascunho',
  },
  refused: {
    title: 'Ainda não dá para excluir',
    active: (state: string) => `O bot está ${state}. Pare o bot para poder excluí-lo.`,
    stop: 'Parar o bot',
    closing: (count: number) =>
      count === 1
        ? 'As posições do bot estão sendo encerradas automaticamente. Falta 1 posição.'
        : `As posições do bot estão sendo encerradas automaticamente. Faltam ${count} posições.`,
    openPositions: (count: number) =>
      count === 1
        ? 'O bot tem 1 posição aberta que não pode ser encerrada por esta tela.'
        : `O bot tem ${count} posições abertas que não podem ser encerradas por esta tela.`,
    real: 'A exclusão de bot real ainda não está disponível.',
    // 261201-bot-delete-discovery U4 (F5, BR5.1): the refusals of a REAL bot and their way out.
    realOpenPosition: 'Este bot ainda tem tokens. Encerre as posições antes de excluir.',
    realClosePending: 'As posições deste bot estão sendo vendidas.',
    realOrderInProgress: 'O bot ainda tem uma ordem em andamento. Tente em alguns minutos.',
    closePositions: 'Encerrar posições',
    viewClosing: 'Ver encerramento',
  },
  positionsUnavailable: 'Não foi possível ler as posições do bot agora. Tente de novo.',
  conflict: 'Este bot mudou enquanto você confirmava. Atualize e tente de novo.',
  failed: 'Não foi possível excluir agora. Tente de novo.',
  alreadyDeleted: 'Este bot já foi excluído.',
  notFound: 'Este bot não foi encontrado. Ele pode já ter sido excluído.',
  modes: { PAPER: 'Simulado', REAL: 'Real' } as Record<string, string>,
  states: {
    ACTIVE: 'ativo',
    PAUSED: 'pausado',
    CLOSING_PENDING: 'encerrando posições',
    STOPPED: 'parado',
    DRAFT: 'em rascunho',
    VALIDATED: 'validado',
  } as Record<string, string>,
  undo: {
    deleted: (name: string) => `“${name}” foi excluído.`,
    action: 'Desfazer',
    undoing: 'Desfazendo…',
    restored: (name: string) => `“${name}” voltou para a sua lista.`,
    expired: 'Não foi possível desfazer: o tempo acabou.',
    failed: 'Não foi possível desfazer agora. Tente de novo.',
    close: 'Fechar aviso',
  },
  pnl: {
    deleted: (date: string) => `Excluído ${date}`,
    accessibleName: (name: string) => `${name}, excluído`,
  },
  notFoundScreen: {
    title: 'Bot não encontrado.',
    body: 'Ele pode ter sido excluído.',
    back: 'Ver meus bots',
  },
} as const;
