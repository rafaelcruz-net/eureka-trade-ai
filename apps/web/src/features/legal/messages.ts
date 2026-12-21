/**
 * pt-BR texts of the public legal pages and of the footer (u1-legal-documents, frontend-components.md). No legal
 * text lives here: the documents come from the API; these are only the labels around them.
 */
export const legalMessages = {
  brand: 'MemeTrade Analytics',
  signIn: 'Entrar',
  title: {
    terms: 'Termos de uso',
    privacy: 'Política de privacidade',
  },
  notPublishable: 'Esta versão ainda não foi publicada para convidados.',
  summaryHeading: 'Resumo',
  tocLabel: 'Nesta página',
  tocToggleOpen: 'Mostrar o índice',
  tocToggleClose: 'Esconder o índice',
  riskNoticeHeading: 'Aviso de risco',
  privacyMissing: 'A política de privacidade desta versão ainda não foi publicada.',
  retentionHeading: 'Retenção dos dados',
  retentionCaption:
    'Tabela de retenção: cada dado, para que serve, por quanto tempo fica guardado e o que acontece no fim',
  retentionColumns: {
    dataItem: 'Dado',
    purpose: 'Finalidade',
    period: 'Prazo',
    endAction: 'No fim do prazo',
  },
  retentionEmpty: 'A tabela de retenção desta versão ainda não foi publicada.',
  deploymentHeading: 'Local, transferência e encarregado',
  deployment: {
    storageLocation: 'Local de armazenamento',
    internationalTransfer: 'Transferência internacional',
    dpoEmail: 'E-mail do encarregado de dados',
  },
  toBeDefined: 'a definir',
  requestHeading: 'Seus pedidos',
  requestButton: 'Fazer um pedido',
  requestWithSession: 'Você faz o pedido na sua Conta.',
  requestWithoutSession: 'Entre com sua carteira para fazer o pedido na sua Conta.',
  requestByEmail:
    'Se você não consegue entrar (conta anonimizada ou carteira perdida), faça o pedido pelo e-mail do encarregado de dados:',
  errorTitle: 'Não foi possível carregar o documento',
  errorBody: 'O servidor não respondeu. Verifique a conexão e tente de novo.',
  retry: 'Tentar de novo',
  footer: {
    label: 'Documentos legais',
    terms: 'Termos de uso',
    privacy: 'Política de privacidade',
  },
} as const;

export type LegalKind = 'terms' | 'privacy';

export const LEGAL_PATH: Record<LegalKind, string> = {
  terms: '/termos',
  privacy: '/privacidade',
};
