/**
 * pt-BR texts of the registration (261229-cadastro-usuario U1; interaction-spec.md; boards CadastroConvite to
 * CadastroAvisos). An error never repeats what the person typed (SD-8).
 */
export const registrationMessages = {
  dataTitle: 'Seu cadastro',
  dataIntro: 'Precisamos de alguns dados para criar a sua conta.',
  stepOne: (validUntil: string) => `Passo 1 de 2 · Convite válido até ${validUntil}`,
  stepTwo: 'Passo 2 de 2',
  consentTitle: 'Aceites e carteira',
  consentIntro: 'Leia os documentos e conecte a carteira para criar a conta.',
  before: {
    title: 'Antes de começar:',
    wallet: 'você vai precisar da carteira Phantom ou Solflare instalada neste navegador.',
    reload:
      'Se você recarregar ou fechar a página, o que digitou se perde. Nada é guardado antes de você assinar.',
  },
  fields: {
    fullName: {
      label: 'Nome completo',
      help: 'Para saber quem usa a conta.',
      error: 'Escreva o seu nome completo.',
    },
    email: {
      label: 'E-mail',
      help: 'Use o mesmo e-mail que recebeu o convite.',
      placeholder: 'voce@exemplo.com',
      error: 'E-mail inválido. Confira o endereço.',
      mismatch: 'Use o e-mail que recebeu o convite.',
    },
    country: {
      label: 'País onde mora',
      help: 'Define se o CPF é necessário.',
      error: 'Escolha o país.',
    },
    birthDate: {
      label: 'Data de nascimento',
      help: 'O MemeTrade é só para maiores de 18 anos.',
      placeholder: 'DD/MM/AAAA',
      error: 'Esta data não existe. Confira o dia e o mês.',
    },
    cpf: {
      label: 'CPF',
      help: 'Para cada pessoa ter uma conta só. Fica cifrado.',
      placeholder: '000.000.000-00',
      error: 'CPF inválido. Confira os números.',
    },
  },
  summary: (count: number) => (count === 1 ? 'Confira 1 campo.' : `Confira ${count} campos.`),
  privacyLink: 'Política de privacidade',
  newTab: '(abre em outra aba)',
  submit: 'Continuar',
  checking: 'Conferindo os seus dados…',
  kept: 'O que você digitou continua aqui.',
  limited: (seconds: number) => `Muitas tentativas. Tente de novo em ${seconds} s.`,
  limitedNoWait: 'Muitas tentativas. Aguarde um pouco e tente de novo.',
  checkFailedTitle: 'Não foi possível conferir os seus dados.',
  checkFailedBody: 'Verifique a conexão e tente de novo.',
  underage: {
    title: 'Você ainda não pode entrar',
    body: 'O MemeTrade é só para maiores de 18 anos. Não guardamos nada do que você digitou, e o convite continua aberto.',
    fix: 'Corrigir a data',
  },
  invalid: {
    title: 'Este convite não vale mais',
    used: 'Este convite já foi usado. Se foi você, a sua conta pode já ter sido criada.',
    goToEntry: 'Ir para a entrada',
  },
  retry: 'Tentar de novo',
  back: 'Voltar ao cadastro',
  acceptancesKept:
    'Suas marcações ficam guardadas nesta aba até a conta ser criada. O cadastro não: se você recarregar a página, preencha de novo.',
  installHelp:
    'Depois de instalar, recarregue a página. Seus aceites continuam marcados, e você vai precisar preencher o cadastro de novo.',
  signingHelp: 'A conta só é criada depois da assinatura.',
  termsChanged:
    'Os termos mudaram enquanto você lia. Leia a versão nova e marque os aceites de novo. O seu cadastro continua preenchido.',
  walletRefused: 'Você recusou a assinatura na carteira.',
  walletRefusedHelp: 'Nada foi guardado. Você pode tentar de novo sem preencher outra vez.',
  walletLinked:
    'Esta carteira já tem conta. Entre pela entrada normal. Se você acabou de tentar criar a conta, ela pode já ter sido criada.',
  creationFailed:
    'Não foi possível confirmar a criação da conta. Tente de novo ou entre pela entrada normal.',
  notConcluded: {
    body: 'Não foi possível concluir o cadastro com estes dados. Fale com o suporte.',
    contact: 'Contato do suporte',
    policy: 'Ver o contato na política de privacidade',
  },
  /** 261229-cadastro-usuario U5: who already has an account (boards 8 CadastroPendente and 9 CadastroRecusado). */
  existing: {
    loading: 'Carregando…',
    title: 'Complete o seu cadastro',
    intro:
      'Agora cada conta precisa de um cadastro. Preencha para continuar usando os seus bots e o seu histórico.',
    emailHelp: 'Para falarmos com você sobre a conta.',
    reload: 'Se você recarregar ou fechar a página, o que digitou se perde.',
    submit: 'Salvar e continuar',
    refusedTitle: 'Não foi possível concluir o cadastro',
    refused: 'Não foi possível concluir o cadastro com estes dados. Fale com o suporte.',
    underage: 'O MemeTrade é só para maiores de 18 anos.',
    noPurchases: 'Seus bots não compram mais.',
    exitsGoOn: 'As saídas automáticas continuam, e você pode vender e sacar.',
    support: 'Suporte',
    refill: 'Preencher de novo',
    cancelRefill: 'Voltar',
    /** A standing without a screen of its own yet (R6): only what the person can still do. */
    onlyExitsTitle: 'Só saídas disponíveis',
  },
  /** 261229-cadastro-usuario U6: "Seu cadastro" in the account (boards 12 ContaCadastro and 13 ContaCadastroEditar). */
  section: {
    title: 'Seu cadastro',
    loading: 'Carregando o seu cadastro…',
    errorTitle: 'Não foi possível carregar o seu cadastro',
    errorBody: 'O servidor não respondeu. Tente de novo em instantes.',
    noCpf: 'sem CPF (mora fora)',
    edit: 'Editar',
    editLabel: 'Editar o seu cadastro',
    correctionBefore: 'Para corrigir o CPF ou a data de nascimento, ',
    correctionLink: 'faça um pedido de correção',
    correctionAfter: '.',
    editTitle: 'Editar cadastro',
    countryAsksCpf: 'Você mora no Brasil e ainda não tem CPF aqui. Informe abaixo.',
    cpfHelp: 'Obrigatório para quem mora no Brasil. Depois de salvo, só muda por pedido.',
    save: 'Salvar',
    saving: 'Salvando…',
    cancel: 'Cancelar',
    savedTitle: 'Cadastro atualizado.',
    savedBody: 'Os dados novos já aparecem na tela.',
    changedTitle: 'O cadastro mudou depois que você abriu esta tela.',
    changedBody: 'Estes são os dados atuais. Confira e salve de novo.',
    failedTitle: 'Não foi possível salvar.',
    failedBody: 'Nada mudou. Tente de novo.',
    limited: (wait: string) => `Você tentou muitas vezes. Tente de novo em ${wait}.`,
    limitedNoWait: 'Você tentou muitas vezes. Aguarde um pouco e tente de novo.',
    seconds: (count: number) => `${count} s`,
    minutes: (count: number) => `${count} min`,
  },
} as const;
