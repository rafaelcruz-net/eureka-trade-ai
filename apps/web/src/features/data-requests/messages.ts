/**
 * u4-data-requests (T5): pt-BR texts of the section "Meus dados (LGPD)" of the Account. Part of the single catalog of
 * the guest app (imported by `@/lib/i18n/messages`).
 */
export const dataRequestMessages = {
  // 261213-canvas-fidelity U3 (BR6.1, BR6.5; deviation 28; WebConta): the title, the types, the field and the button of
  // the canvas; the values sent, the deadline of 15 days and the warning about secrets stay.
  title: 'Pedidos sobre os seus dados (LGPD)',
  intro:
    'Você pode pedir acesso, correção ou exclusão dos seus dados, ou fazer outro pedido sobre eles. Respondemos em até 15 dias corridos.',
  formTitle: 'Novo pedido',
  typeLabel: 'Tipo de pedido',
  types: {
    ACCESS: 'Acesso',
    CORRECTION: 'Correção',
    DELETION: 'Exclusão',
    OTHER: 'Outro',
  } as Record<string, string>,
  detailsLabel: 'Texto do pedido',
  detailsHelp: 'Escreva com suas palavras. Não inclua frase secreta, chave privada nem senha.',
  counter: (used: string) => `${used} de 1.000 caracteres`,
  submit: 'Fazer um pedido',
  submitting: 'Enviando…',
  empty: 'Escreva o pedido antes de enviar.',
  tooLong: 'O pedido tem no máximo 1.000 caracteres.',
  created: (due: string) => `Pedido registrado. O prazo de resposta é ${due}.`,
  alreadyOpen: 'Você já tem um pedido aberto deste tipo. Acompanhe-o na lista abaixo.',
  rateLimited: (minutes: number) =>
    `Você fez muitos pedidos na última hora. Tente de novo em ${minutes} min.`,
  rateLimitedNoWait: 'Você fez muitos pedidos na última hora. Tente de novo mais tarde.',
  invalid: 'Confira os campos marcados e tente de novo.',
  failed: 'Não foi possível enviar o pedido. Seu texto continua no campo; tente de novo.',
  listTitle: 'Meus pedidos',
  loading: 'Carregando pedidos',
  errorTitle: 'Não foi possível carregar seus pedidos',
  errorBody: 'O servidor não respondeu. Tente de novo em instantes.',
  retry: 'Tentar de novo',
  none: 'Nenhum pedido ainda',
  columns: { type: 'Tipo', receivedAt: 'Recebido em', status: 'Situação', dueAt: 'Prazo' },
  // 261216-web-canvas-fidelity U3 (BR3.16; WebConta): the line of a request, "Recebido em 03/12/2026".
  receivedOn: (date: string) => `Recebido em ${date}`,
  status: {
    RECEIVED: 'Recebido',
    AWAITING_VERIFICATION: 'Aguardando verificação',
    IN_PROGRESS: 'Em andamento',
    DONE: 'Concluído',
    REFUSED: 'Recusado',
  } as Record<string, string>,
  open: 'Ver detalhes',
  close: 'Fechar detalhes',
  detailTitle: (type: string) => `Pedido: ${type}`,
  response: 'Resposta',
  refusalReason: 'Motivo da recusa',
  noResponse: 'Sem resposta escrita.',
  pending: 'A resposta aparece aqui quando o pedido for concluído ou recusado.',
  summary: {
    title: 'Resumo dos seus dados',
    wallet: 'Carteira',
    provider: 'Provedor',
    accountCreatedAt: 'Conta criada em',
    lastLoginAt: 'Último acesso',
    neverLoggedIn: 'Ainda não registrado',
    acceptedVersions: 'Versões dos termos aceitas',
    acceptedVersion: (version: string, at: string) => `Versão ${version}, aceita em ${at}`,
    noVersions: 'Nenhum aceite registrado.',
    // 261229-cadastro-usuario U6 (BR5.1; US7.2): the registration inside the copy.
    registration: 'Cadastro',
    noRegistration: 'Não há cadastro.',
    bots: 'Bots',
    paperOrders: 'Ordens PAPER',
    feedback: 'Comentários enviados',
    requests: 'Pedidos de titular',
    request: (type: string, status: string, at: string) => `${type}: ${status} (recebido em ${at})`,
  },
};
