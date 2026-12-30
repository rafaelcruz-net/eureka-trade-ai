/**
 * 261221-site-comercial U1 and U4 (BR4.12; T3, T4): every text of the site, accessible names included, in Portuguese
 * (Brazil). The texts are those of the canvas, word for word, and those of functional-spec.md for the states of the
 * form; the only text of the canvas that changed is the one of the card "P&L por bot e por modo". The numbers of the
 * preview and of "Resultado por modo" are made up. No text of the interface is written anywhere else;
 * messages.test.ts scans this catalog.
 */
export const messages = {
  app: {
    name: 'MemeTrade',
    title: 'MemeTrade · Memecoins da Solana, com dados que você pode conferir',
    description:
      'Descubra tokens com fonte, horário e cobertura e teste estratégias com bots no modo simulado. Peça o seu convite.',
    skipToContent: 'Pular para o conteúdo',
    initial: 'M',
  },
  header: {
    sections: 'Seções do site',
    darkTheme: 'Tema escuro',
    signIn: 'Entrar',
    askInvite: 'Pedir convite',
  },
  /** The links to the sections, in the header and in the footer. */
  links: {
    features: 'Funcionalidades',
    how: 'Como funciona',
    security: 'Segurança',
    questions: 'Perguntas',
  },
  hero: {
    title: 'Memecoins da Solana, com dados que você pode conferir.',
    text: 'Descubra tokens com fonte, horário e cobertura. Teste estratégias com bots no modo simulado. E, quando quiser, opere com SOL numa carteira de bot que só devolve o dinheiro para você.',
    policyBefore: 'Usamos o seu e-mail só para mandar o convite. Veja a ',
    policyLink: 'Política de privacidade',
    policyAfter: '.',
    risk: 'Para maiores de 18 anos. Criptoativos têm alto risco: não há promessa de lucro.',
  },
  invite: {
    formName: 'Pedir convite',
    label: 'Seu e-mail',
    placeholder: 'voce@exemplo.com',
    submit: 'Pedir convite',
    sending: 'Enviando…',
    received: 'Pedido recebido. Os convites saem aos poucos, sem data marcada.',
    invalidEmail: 'Digite um e-mail válido, como voce@exemplo.com.',
    failed: 'Não foi possível enviar agora. Tente de novo mais tarde.',
    notLoaded: 'Não foi possível carregar o formulário. Recarregue a página.',
    noScript: 'Para pedir o convite, ative o JavaScript no navegador.',
  },
  preview: {
    region: 'Tabela da prévia do app',
    image: 'Prévia do app, exemplo ilustrativo',
    balances: 'Saldos de exemplo, PAPER e REAL, valores ilustrativos',
    title: 'Scanner',
    // Real prices of 2026-12-29 16:33 UTC (13:33 in Brasília), frozen in the page: change the four rows and this date together.
    source: 'Fonte: CoinGecko · 29/12/2026 às 13:33 (Brasília)',
    columns: { token: 'Token', price: 'Preço', change: '24h', coverage: 'Cobertura' },
    tokens: {
      wif: { symbol: 'WIF', price: 'US$ 0,110107', change: '▲ +2,1%', coverage: 'Completa' },
      bonk: { symbol: 'BONK', price: 'US$ 0,00000187', change: '▲ +2,3%', coverage: 'Completa' },
      useless: {
        symbol: 'USELESS',
        price: 'US$ 0,110368',
        change: '▼ −1,4%',
        coverage: 'Completa',
      },
      pengu: { symbol: 'PENGU', price: 'US$ 0,00338845', change: '▲ +8,6%', coverage: 'Completa' },
    },
    paper: { mode: 'PAPER', label: 'Simulado', value: 'US$ 10.482,16' },
    real: { mode: 'REAL', label: 'Carteira do bot', value: '2,450000 SOL' },
  },
  summary: {
    name: 'Em resumo',
    signIn: { title: 'Entrada com a carteira', text: 'Sem senha e sem frase secreta.' },
    paper: { title: 'Simulado em US$', text: 'Teste sem arriscar dinheiro.' },
    real: { title: 'Real em SOL, separado', text: 'Os dois modos nunca são somados.' },
    withdrawal: { title: 'Saque a qualquer hora', text: 'Sempre para a sua carteira.' },
  },
  features: {
    label: 'Funcionalidades',
    title: 'Tudo o que você precisa para analisar, testar e operar.',
    text: 'Do primeiro olhar num token até o resultado de cada bot, num só lugar e com a origem de cada número à vista.',
    scanner: {
      title: 'Scanner com cobertura',
      text: 'Lista de tokens com preço, variação de 24 h e tendência, mostrando a fonte, o horário e a cobertura de cada dado. Busque pelo símbolo ou pelo endereço do token.',
    },
    discovery: {
      title: 'Descoberta automática',
      text: 'O bot escolhe sozinho os tokens que passam no filtro, com no máximo 10 por ciclo. Token com algum dado desconhecido fica de fora.',
    },
    paperBots: {
      title: 'Bots no modo simulado',
      text: 'Crie bots PAPER com saldo virtual em US$, com regra própria ou descoberta automática, e veja como a estratégia se sairia antes de usar dinheiro.',
    },
    realBots: {
      title: 'Bots REAL em SOL',
      text: 'Depois de liberado, o bot opera com o SOL que você deposita na carteira dele, dentro do teto que você autoriza. As ordens são enviadas pelo servidor, não pelo navegador.',
    },
    pnl: {
      title: 'P&L por bot e por modo',
      text: 'Resultado de cada bot em números e um gráfico do total do simulado em 1 dia, 7 dias e 30 dias. Simulado e real aparecem em blocos separados, cada um na própria moeda.',
    },
    risk: {
      title: 'Controles de risco',
      text: 'Limites checados antes de cada ordem, inclusive no simulado. Pause um bot quando quiser: pausado, ele não abre nenhuma operação nova.',
    },
  },
  how: {
    label: 'Como funciona',
    title: 'Do convite ao primeiro bot em quatro passos.',
    signIn: {
      title: 'Entre com a sua carteira',
      text: 'Conecte a Phantom e assine uma mensagem. A assinatura só serve para entrar e não autoriza nenhuma operação.',
    },
    explore: {
      title: 'Explore o scanner',
      text: 'Veja os tokens com fonte, horário e cobertura. Quando falta um dado, a tela mostra “desconhecido”, nunca zero.',
    },
    paper: {
      title: 'Crie um bot PAPER',
      text: 'Escolha uma regra ou a descoberta automática e acompanhe as operações simuladas, com saldo virtual.',
    },
    real: {
      title: 'Passe ao REAL, se quiser',
      text: 'Com a liberação aprovada, deposite SOL na carteira do bot, defina o teto e ligue o bot. Saque quando quiser.',
    },
  },
  modes: {
    label: 'Simulado e real',
    title: 'Lado a lado, nunca misturados.',
    text: 'Saldo, ordens, posições e resultado de cada modo ficam separados. O simulado aparece em US$ e o real em SOL, e nenhuma tela soma os dois num total.',
    notice: 'Aviso fixo no simulado: não é dinheiro real.',
    badge: 'Selo de modo em cada bot, ordem e saldo.',
    history: 'Histórico registrado sem edição: correções viram lançamentos novos.',
    results: {
      image: 'Resultado por modo, valores ilustrativos',
      paper: {
        label: 'Simulado · PAPER',
        unit: 'US$',
        value: 'US$ 10.482,16',
        note: 'Simulado: não é dinheiro real.',
      },
      real: {
        label: 'Real · carteira do bot',
        unit: 'SOL',
        value: '2,450000 SOL',
        note: 'Valores ilustrativos.',
      },
    },
  },
  security: {
    label: 'Segurança',
    title: 'O seu dinheiro só tem um caminho de volta: a sua carteira.',
    text: 'O MemeTrade foi desenhado para que nem nós, nem um invasor, consigamos mandar o seu SOL para outro lugar.',
    noKey: {
      title: 'Nunca pedimos a sua chave',
      text: 'Nem frase secreta, nem chave privada. Desconfie de qualquer tela que peça.',
    },
    vault: {
      title: 'Chave do bot num cofre',
      text: 'A chave da carteira do bot nasce e fica num cofre de chaves da AWS, sem poder ser exportada.',
    },
    signing: {
      title: 'Assinatura com regras',
      text: 'Um serviço isolado só assina operações dentro das regras: programas permitidos, saída mínima e o teto que você autorizou.',
    },
    withdrawal: {
      title: 'Saque sempre disponível',
      text: 'Só para a sua carteira principal registrada, a qualquer momento, até com o REAL pausado ou o kill switch acionado.',
    },
  },
  ease: {
    label: 'Facilidades',
    title: 'Simples de usar, no computador ou no celular.',
    install: {
      title: 'Sem instalar nada',
      text: 'Funciona no navegador, com a carteira que você já usa.',
    },
    portuguese: {
      title: 'Em português',
      text: 'Telas, avisos e termos escritos em português do Brasil.',
    },
    themes: {
      title: 'Tema claro e escuro',
      text: 'Troque no topo; a escolha fica guardada no seu aparelho.',
    },
    honest: {
      title: 'Dados honestos',
      text: 'Dado ausente aparece como “desconhecido” e nunca é tratado como seguro.',
    },
  },
  faq: {
    title: 'Perguntas frequentes',
    openSign: '−',
    closedSign: '+',
    items: [
      {
        question: 'O MemeTrade garante lucro?',
        answer:
          'Não. O MemeTrade é uma ferramenta: as decisões de depositar, de ligar um bot e de escolher o teto e o modo são suas. Criptoativos têm alto risco e você pode perder o valor depositado.',
      },
      {
        question: 'Preciso informar a minha frase secreta ou chave privada?',
        answer:
          'Nunca. Você entra assinando uma mensagem com a sua carteira, e essa assinatura não autoriza operações. Nenhuma tela do MemeTrade pede frase secreta ou chave privada.',
      },
      {
        question: 'Qual é a diferença entre PAPER e REAL?',
        answer:
          'No PAPER as operações são simuladas, com saldo virtual em US$. No REAL o bot opera com o SOL que você deposita na carteira dele. Os dois modos ficam separados e nunca são somados.',
      },
      {
        question: 'Posso sacar o meu SOL a qualquer momento?',
        answer:
          'Sim. O saque vai sempre para a carteira principal que você registrou e continua disponível mesmo com o REAL pausado ou o kill switch acionado.',
      },
      {
        question: 'Quem pode participar do beta?',
        answer:
          'Maiores de 18 anos, por convite. A primeira turma começa no modo simulado; o REAL é liberado depois, pessoa a pessoa.',
      },
      {
        question: 'Quanto custa?',
        answer: 'Na versão beta, o MemeTrade não tem custos adicionais.',
      },
    ],
  },
  finalCall: {
    title: 'Comece no simulado. Decida depois.',
    text: 'As vagas do beta são limitadas. Peça o seu convite e receba o acesso por e-mail.',
    askInvite: 'Pedir convite',
  },
  footer: {
    description: 'Análise de memecoins da Solana e bots no modo simulado e real.',
    product: 'Produto',
    legal: 'Legal',
    terms: 'Termos de uso',
    privacy: 'Política de privacidade',
    riskNotice: 'Aviso de risco',
    contact: 'Contato',
    email: 'administrativo@cubotecnologia.com.br',
    risk: 'Criptoativos têm alto risco e você pode perder todo o valor depositado. Os indicadores do MemeTrade são estimativas a partir de dados públicos, não são recomendação de investimento e não identificam todas as fraudes. Não há promessa de lucro.',
    company: 'Cubo Tecnologia',
  },
} as const;
