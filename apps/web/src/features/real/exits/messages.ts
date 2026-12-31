/**
 * 261229-cadastro-usuario U5: the texts of the exits of money of an account that can only leave (boards 8, 9, 20 and
 * 21): the list of what the person can still do, and the screens "Saque" and "Ordens" of this mode.
 */
export const exitMessages = {
  list: {
    pendingTitle: 'Sem completar agora, você ainda pode',
    title: 'O que você pode fazer',
    noWallet: {
      title: 'Você não tem saldo no REAL',
      body: 'A sua conta só usou o modo simulado. Não há nada para sacar.',
    },
    withdraw: {
      title: 'Sacar para a carteira principal',
      body: 'Sempre disponível.',
      action: 'Sacar',
    },
    liquidate: {
      title: 'Vender tudo e sacar',
      body: 'Vende as posições REAL e envia o SOL.',
      action: 'Vender tudo',
    },
    sale: {
      title: 'Assinar uma venda',
      body: '1 venda espera a sua assinatura.',
      action: 'Ver a venda',
    },
    cancel: {
      title: 'Cancelar uma saída automática',
      body: 'Stop ou alvo que você já definiu.',
      action: 'Ver saídas',
    },
    orders: {
      title: 'Ver ordens e saídas automáticas',
      body: 'Não foi possível conferir se há uma venda ou uma saída esperando você.',
      action: 'Abrir ordens',
    },
    bots: {
      title: 'Ver os seus bots',
      body: 'Encerrar um bot.',
      bodyWithWallet: 'Encerrar um bot e as posições dele.',
      action: 'Abrir bots',
    },
    requests: {
      title: 'Pedidos sobre os seus dados',
      body: 'Acesso, correção ou exclusão.',
      action: 'Fazer um pedido',
    },
    walletFailed: 'Não foi possível ler a carteira do bot agora. O saque continua disponível.',
    retry: 'Tentar de novo',
  },
  withdraw: {
    title: 'Saque',
    sentence: 'O saque está sempre disponível.',
  },
  orders: {
    title: 'Ordens',
    sentence: 'Você pode assinar vendas e cancelar saídas automáticas.',
    cancelling: 'A saída ainda está sendo cancelada.',
    refresh: 'Atualizar',
  },
} as const;
