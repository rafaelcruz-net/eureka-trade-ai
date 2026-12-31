/**
 * 261229-cadastro-usuario U5: the texts of the frame of an account that can only leave, and of the notice of today's
 * frame when the standing could not be read (boards 11 and 19 to 22; "Textos novos" of frontend-components.md).
 */
export const standingMessages = {
  nav: {
    start: 'Início',
    bots: 'Bots',
    withdraw: 'Saque',
    orders: 'Ordens',
    account: 'Conta',
  },
  band: {
    pending: 'Cadastro pendente: só saídas',
    refused: 'Cadastro recusado: só saídas',
    /** A standing without a text of its own yet (R6). */
    other: 'Só saídas disponíveis',
    link: 'Ver o que está disponível',
  },
  unread: {
    body: 'Não foi possível conferir a situação da sua conta. O saque continua disponível.',
    withdraw: 'Sacar',
    retry: 'Tentar de novo',
    retrying: 'Conferindo…',
  },
} as const;
