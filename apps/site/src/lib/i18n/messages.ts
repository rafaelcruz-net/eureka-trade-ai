/**
 * 261221-site-comercial U1 (BR4.12): every text of the site, accessible names included, in Portuguese (Brazil). The
 * texts are those of the canvas, word for word, and those of functional-spec.md for the states of the form. No text of
 * the interface is written anywhere else; prohibited-terms.test.ts scans this catalog.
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
    darkTheme: 'Tema escuro',
    signIn: 'Entrar',
    askInvite: 'Pedir convite',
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
} as const;
