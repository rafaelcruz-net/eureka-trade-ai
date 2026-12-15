# Desenho funcional — U5 `u5-admin` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U5) e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US5.1 a US5.4 e a US1.6, compartilhada), `inception/requirements-analysis/requirements.md` (FR1, FR2, FR20 a FR23; NFR1, NFR2, NFR9 a NFR15), `inception/domain-design/components.md` (`AdminShell`, `AdminScreens`), `inception/contract-design/contract-summary.md` (C4 e C5: "U5: catálogo do admin"), `inception/delivery-planning/bolt-plan.md` (B5), `ideation/rough-mockups/wireframes.md` (telas do `apps/admin`, nota fixa e páginas legais públicas), a lista fechada de desvios (nº 1 a nº 21 da viabilidade, nº 22 e nº 23 da U2, nº 24 a nº 33 da U3, nº 34 a nº 40 da U4), as 20 pranchetas `Admin*` (`AdminNav`, `AdminTop`, `AdminRealTabs`, `AdminEntrar`, `AdminEstado`, `AdminConvites`, `AdminFeedback`, `AdminFiltro`, `AdminMetas`, `AdminKillSwitch`, `AdminPedidos`, `AdminPedidoNovo`, `AdminPedido`, `AdminRealUsuarios`, `AdminRealUsuario`, `AdminRealDivergencias`, `AdminRealKillSwitch`, `AdminRealRestauracao`, `AdminRealTokens`, `AdminTermos`) e o código do `apps/admin` no commit `c5ec61a` (a moldura da U1 — `AdminShell`, `AdminSessionGate`, `AdminLayout`, `AdminNav`, `AdminEntryHeader` —, `AdminSignIn`, `RestrictedAccess`, `SiteFooter`, `KillSwitchBanner`, as telas de `features/*`, os catálogos `lib/i18n/messages.ts`, `features/real/messages.ts` e `features/legal/messages.ts`), os specs `u8-admin-feedback`, `u4-admin-width`, `real-ui` (caso 5), `data-requests`, `anonymization` e `zz-admin-default-filter` (fora do `verify.sh`), os testes Jest do `apps/admin` e a suíte `e2e-captures` (álbum `u4-admin`, A00 a A17) [desc] [scope].

A comparação de 2026-12-13 não cobre o `apps/admin` ("O `apps/admin` ainda não foi comparado"); as diferenças abaixo saem da leitura de cada prancheta contra o código de hoje.

As respostas seguem a opção recomendada, por pedido do fundador ("Faça sempre todas as recomendadas") [desc]. As perguntas que tocam dinheiro, segurança, texto legal, o comportamento da liberação do REAL, do kill switch ou do saque, ou a auditoria, ou que pedem um desvio novo da lista fechada (AC1.6.2, FR1.5), foram ao fundador: as Q3 e Q8 a Q12, respondidas por ele em 2026-12-15 (Q3 B, Q8 C, Q9 B, Q10 A, Q11 A, Q12 A). Os desvios aceitos levam os números nº 41 (Q9: os controles de LGPD que a prancheta não desenha) e nº 42 (Q12: a data de efeito da liberação); o próximo livre é o nº 43. As Q3, Q8, Q10 e Q11 seguem a prancheta ou o FR22 e não abrem desvio. A confirmação do resumo está desligada neste intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn dos esboços", "Qn da viabilidade", "Qn da U3" e "Qn da U4", todas respondidas.

## Assumptions & Open Questions

None.

## Já decidido

- Moldura (FR20): menu de `AdminNav` (marca "MemeTrade Admin", "Administração" e os oito itens na ordem de hoje), topo de `AdminTop` (h1 da tela, selo "REAL" sem símbolo nas telas do REAL, "Tema escuro", "Administrador <carteira>" e "Sair") e as abas de `AdminRealTabs` (Usuários, Tokens bloqueados, Kill switch REAL, Divergências, Restauração). A U1 já pôs o h1 no topo por `title`, o `NavItem`, o `PageHeading`, a paridade do tema e a varredura de termos proibidos no admin.
- Desvios da parte B5 na lista fechada (FR1.6): nº 15 (termos e privacidade públicos, fora da moldura, com as abas), nº 16 ("Compensar" no lugar de "Resolver"), nº 17 (a nota fixa junto do h1, ligada por `aria-describedby`) e nº 18 (o rodapé legal).
- "Vigente" no lugar de "Ativa" na liberação do REAL (FR22.1); o `real-ui` (caso 5) lê "Ativa" na linha da pessoa e muda junto (NFR1).
- O elemento com `data-state="known|unknown"` do Estado do sistema nunca vira componente do Radix (FR22.2); os controles que os testes dirigem continuam nativos (`team.md`, "Controles que os testes dirigem").
- A mudança do filtro padrão continua auditada e só do papel ADMIN (FR22.3); a Unit não muda rota, contrato nem servidor.
- Os textos legais vêm da API e não mudam (FR23); o conteúdo entre colchetes das pranchetas (`[Comentário do convidado]`, `[motivo registrado]`, `[MÍNIMO]`, `[TETO]`, `[META]`, `[Texto do pedido]`, `[O resumo publicado…]`, `[Texto do documento…]`) é marcador e nunca entra como texto (FR1.2).
- Os diálogos que as pranchetas desenham ao lado da tela, com a anotação "Diálogo" (`AdminConvites`, `AdminKillSwitch`, `AdminPedido`), são anotação da prancheta: o diálogo continua modal, aberto pela ação, como na U4.
- O aviso de exemplo da restauração (`AdminRealRestauracao`, "Ainda há carteiras sem conferência limpa…", com o botão desabilitado) é dado de exemplo (viabilidade, "Lista de desvios do fundador"); a tela mostra esse texto só quando a confirmação é recusada, como hoje.
- Os valores do REAL do admin continuam formatados só por `features/real/money.ts` do admin; as 6 casas das pranchetas ("2,450000 SOL") são dado de exemplo (FR1.2).
- As capturas nos dois temas e a comparação lado a lado acontecem uma vez só, no fim do intent, depois desta Unit (`project.md`, 2026-12-14); o álbum `u4-admin` da suíte já fotografa A00 a A17 nos dois temas desde a U1.

## Q1. [Moldura] O "Administração" abaixo do h1, no topo, continua?

A U1 pôs, no topo, "Administração" (`admin-area`) logo abaixo do h1. A prancheta `AdminTop` não tem esse texto: o topo tem o h1, o selo nas telas do REAL e, à direita, "Tema escuro", "Administrador <carteira>" e "Sair". "Administração" aparece só no menu, abaixo de "MemeTrade Admin" (`AdminNav`), onde o app também já o mostra. O `AdminFrame.test.tsx` lê "Administração" no topo em dois casos; nenhum spec lê.

A. Tirar o "Administração" do topo, como na prancheta; ele continua no menu, abaixo da marca, e no painel lateral abaixo de 1280 px; os dois casos do `AdminFrame.test.tsx` passam a conferir que o topo não tem esse texto e que o menu tem (Recomendada: segue `AdminTop` e não perde informação)
B. Manter o "Administração" abaixo do h1, como desvio novo
X. Other (please specify)

[Answer]: A

## Q2. [Entrada] Como "Conectar Phantom" e "Conectar Solflare" ficam sempre à vista?

O FR21 pede os dois botões sempre à vista. Hoje a entrada do admin mostra só as carteiras que o navegador encontrou e, sem nenhuma, só "Nenhuma carteira Phantom ou Solflare foi encontrada neste navegador." (`admin-sign-in-no-wallet`). Na entrada do web, a U1 deixou "Conectar Phantom" sempre na lista: sem a carteira, o botão explica que ela não foi encontrada em vez de conectar. Os specs entram por `admin-sign-in-connect-phantom` com a carteira de teste instalada; o `auth.test.tsx` e o `AdminEntryHeader.test.tsx` esperam o aviso sem carteira.

A. Os dois botões ficam sempre na lista, nesta ordem, com os `data-testid` de hoje (`admin-sign-in-connect-phantom`, `admin-sign-in-connect-solflare`); um botão de carteira encontrada conecta como hoje; um botão de carteira não encontrada não chama o servidor e mostra o aviso de hoje (`admin-sign-in-no-wallet`, `role="status"`, ligado ao botão por `aria-describedby`); sem nenhuma carteira, o aviso aparece abaixo dos botões, como hoje (Recomendada: segue a prancheta e o padrão da entrada do web, sem mudar o login)
B. Mostrar só as carteiras encontradas, como hoje, como desvio novo
X. Other (please specify)

[Answer]: A

## Q3. [Entrada] Quais textos de segurança a entrada do admin mostra? (para o fundador: segurança)

A prancheta `AdminEntrar` tem "Conecte a carteira de administrador e assine uma mensagem para entrar." e, no aviso com o escudo, "Nunca pedimos frase secreta nem chave privada.". O app tem "Conecte a carteira de administrador e assine a mensagem de entrada. A assinatura serve só para entrar e não autoriza operações." e "Nunca pedimos sua frase secreta nem sua chave privada. Desconfie de qualquer tela que peça.". A prancheta `Entrar` do web (U1) mantém as duas advertências: "A assinatura só serve para entrar e não autoriza operações." e "Desconfie de qualquer tela que peça.". Nenhum spec lê esses textos; o `auth.test.tsx` lê pelo catálogo.

A. A frase da prancheta mais as duas advertências, com as palavras da prancheta `Entrar` do web: "Conecte a carteira de administrador e assine uma mensagem para entrar. A assinatura só serve para entrar e não autoriza operações." e "Nunca pedimos sua frase secreta nem sua chave privada. Desconfie de qualquer tela que peça."; desvio novo (Recomendada: a entrada do admin mantém as mesmas advertências da entrada do produto, e só o começo da frase segue a prancheta)
B. Seguir a prancheta letra por letra: as duas advertências saem
C. Manter os dois textos de hoje; desvio novo
X. Other (please specify)

[Answer]: B (decisão do fundador em 2026-12-15). Segue a prancheta; sem desvio.

## Q4. [Datas] As datas das tabelas seguem o formato das pranchetas?

As pranchetas mostram datas sem hora em algumas colunas ("até 16/12/2026" na validade e "09/12/2026" na emissão dos convites; "20/11/2026" em Recebido em e Prazo dos pedidos; "Janela: de 02/12/2026 a 01/01/2027" nas metas) e data com hora em outras ("09/12/2026 19:40" nas divergências, "07/12/2026 16:20" nos tokens). O app mostra data e hora no fuso do navegador em todas, pela mesma função de formatação, e os testes Jest leem esse formato.

A. Manter data e hora no fuso do navegador em todas as colunas, como hoje; o formato das datas e o "até" da validade são dado de exemplo da prancheta (FR1.2), não texto do catálogo (Recomendada: nenhuma informação some e nenhum teste muda por isso)
B. Seguir o formato de cada prancheta, com "até" na validade dos convites
X. Other (please specify)

[Answer]: A

## Q5. [Pedidos] O cabeçalho da coluna das ações da lista de pedidos fica visível?

O FR22 e o `wireframes.md` pedem a tabela "com o cabeçalho 'Ações' visível". A prancheta `AdminPedidos` escreve "Ações" no cabeçalho, mas escondido da tela (só para leitores de tela). Hoje o cabeçalho é "Abrir", também só para leitores de tela.

A. O cabeçalho passa a "Ações" e fica visível, como o FR22 aprovado pelo fundador pede, no mesmo estilo dos outros cabeçalhos; o link de cada linha continua "Abrir" (Recomendada: o requisito aprovado vale sobre o detalhe da prancheta, e a coluna fica com nome visível como as outras)
B. "Ações" só para leitores de tela, como a prancheta
X. Other (please specify)

[Answer]: A

## Q6. [Termos públicos] As abas "Termos de uso" e "Política de privacidade" são abas ARIA ou links?

A prancheta `AdminTermos` marca as duas abas como `role="tablist"` com dois links `role="tab"` e `aria-selected`. Cada aba abre outra página (`/termos` e `/privacidade`), sem painel na mesma página. As abas do REAL (`AdminRealTabs`) são uma navegação com `aria-current="page"`.

A. Uma navegação "Documentos" com os dois links, o da página atual com `aria-current="page"`, no visual de abas da prancheta, como as abas do REAL (Recomendada: cada aba é uma página; uma `tablist` pediria troca pelas setas e um painel que a página não tem)
B. `tablist` com `tab` e `aria-selected`, como a prancheta
X. Other (please specify)

[Answer]: A

## Q7. [REAL · Detalhe do usuário] O lado e o estado das ordens recentes ficam em português?

A prancheta `AdminRealUsuario` mostra "Compra", "Venda" e "Confirmada" na tabela "Ordens recentes". O app mostra o código que a API manda ("BUY", "SELL", "CONFIRMED"); o caso "the recent REAL orders of the detail stay text, never a badge" do `real-admin.test.tsx` lê "CONFIRMED". O catálogo do REAL do web já tem os nomes dos lados e dos estados das ordens.

A. O lado e o estado vêm do catálogo do REAL do admin (`features/real/messages.ts`), com os mesmos textos do catálogo do REAL do web (Compra, Venda e os oito estados), em texto, nunca em selo; um código desconhecido aparece como vem da API; o caso Jest passa a ler "Confirmada" (Recomendada: segue a prancheta, sem regra nova e sem mudar valor)
B. Manter o código da API, como desvio novo
X. Other (please specify)

[Answer]: A

## Q8. [Filtro padrão] O cartão da versão vigente e o aviso do próximo ciclo ficam? (para o fundador: REAL e auditoria)

Hoje a tela mostra, acima do formulário, o cartão "Versão vigente: N" com as regras em vigor (`default-filter-current`, `default-filter-current-<campo>`) e o aviso "A mudança vale a partir do próximo ciclo para todos os bots que usam o filtro padrão, inclusive os que operam com SOL. O aceite da descoberta no modo real não é refeito." (`default-filter-next-cycle`). A prancheta `AdminFiltro` não tem o cartão nem o aviso: o cabeçalho do formulário tem "Nova versão" e, à direita, "Versão vigente: 3", e os campos vêm preenchidos. O `zz-admin-default-filter` (fora do `verify.sh`) confere o cartão, o aviso e `default-filter-current-LIQUIDITY` com "50000" depois de salvar; o `DefaultFilterPage.test.tsx` lê o aviso e as regras do cartão.

A. Manter o cartão da versão vigente com as regras e o aviso do próximo ciclo acima do formulário, no visual de `Estilo`; o formulário segue a prancheta (cabeçalho com "Nova versão" e "Versão vigente: N", operador entre parênteses no rótulo); desvio novo; specs e Jest sem mudança (Recomendada: o aviso diz que a mudança alcança os bots que operam com SOL, e o cartão é a prova do spec de que a versão salva entrou em vigor)
B. Manter só o aviso do próximo ciclo, no cabeçalho do formulário; o cartão sai e o `default-filter-current` passa ao "Versão vigente: N"; desvio novo; o `zz-admin-default-filter` passa a conferir o valor salvo na linha vigente do histórico
C. Seguir a prancheta: saem o cartão e o aviso; o `zz-admin-default-filter` e o `DefaultFilterPage.test.tsx` mudam
X. Other (please specify)

[Answer]: C (decisão do fundador em 2026-12-15). Segue a prancheta; sem desvio. O `zz-admin-default-filter` e o `DefaultFilterPage.test.tsx` mudam, conferindo o comportamento equivalente sem apagar caso.

## Q9. [Pedidos LGPD] O que fica no detalhe do pedido e no registro por e-mail que a prancheta não desenha? (para o fundador: LGPD e texto legal)

A prancheta `AdminPedido` desenha um pedido de Exclusão "Em andamento" ligado a uma conta: os selos (situação, "Vencido", "✓ Identidade confirmada por assinatura"), Conta ligada, Recebido em, Prazo, "Texto do pedido", "Resposta" e os botões "Concluir" e "Recusar"; o diálogo "Anonimizar a conta deste pedido" tem só "O que fica, sem ligação com a carteira", a confirmação "Digite ANONIMIZAR para confirmar", "Cancelar" e "Anonimizar". No mesmo estado o app mostra também: Origem e Contato; "Respostas modelo" com três botões; "Motivo da recusa" (obrigatório para recusar); o botão "Anonimizar conta" que abre o diálogo; e, em outros estados, "Iniciar atendimento", "Liberar o resumo de Acesso na conclusão" com a prévia, a "Verificação de identidade" e a "Resposta ao contato". O diálogo do app tem a abertura "A anonimização atende o pedido de Exclusão e não pode ser desfeita…" e "O que sai". Em `AdminPedidoNovo`, falta a ajuda "Preencha só quando a pessoa disser qual é a conta. Sem conta, o pedido fica sem tenant." do identificador da conta. Os specs `data-requests` e `anonymization` usam `data-request-start`, `anonymize-open` e o diálogo.

A. Manter todos esses elementos e textos, com os `data-testid` e o comportamento de hoje, no visual da prancheta (selos no alto, lista de dados, cartões de `Estilo`), na ordem da prancheta e depois dela; o diálogo mantém a abertura e "O que sai" antes de "O que fica"; desvio novo; specs sem mudança (Recomendada: sem eles não se recusa, não se anonimiza, não se verifica a identidade de um pedido por e-mail nem se responde ao contato, e o texto do diálogo é o aviso legal de que a anonimização não volta)
B. Manter os controles e tirar só os textos que a prancheta não tem (a abertura e "O que sai" do diálogo e a ajuda do identificador); desvio novo menor
C. Seguir a prancheta: os elementos saem; os specs `data-requests` e `anonymization` mudam
X. Other (please specify)

[Answer]: B (decisão do fundador em 2026-12-15). Desvio nº 41. Os specs `data-requests` e `anonymization` não perdem caso. Complemento do fundador em 2026-12-15, depois da revisão dos requisitos não funcionais: no diálogo da anonimização, a frase de irreversibilidade fica, como texto curto, "A anonimização não pode ser desfeita." (`anonymize-dialog-irreversible`), antes de "O que fica"; o resto da abertura e "O que sai" continuam saindo. O complemento amplia o desvio nº 41.

## Q10. [Kill switch REAL] Onde fica o motivo e o que diz a linha de estado? (para o fundador: kill switch e auditoria)

O FR22 pede "Kill switch REAL (linha de estado, 'O que muda' e o motivo na tela)". A prancheta `AdminRealKillSwitch` tem, num cartão, o selo "Desligado", a frase "As carteiras do bot podem operar." e "Ligar kill switch REAL"; ao lado, o cartão "O que muda" (h2) com "Ligado: novas ordens REAL bloqueadas para todos; saques liberados." e "Desligado: as carteiras do bot voltam a poder operar; nenhum bot é religado sozinho." e o campo "Motivo (obrigatório, de 1 a 500 caracteres)". Hoje o motivo é digitado no diálogo de confirmação (`admin-real-kill-switch-dialog-reason`), e a linha de estado é "Desligado · As carteiras do bot voltam a poder operar; nenhum bot é religado sozinho." ou "Ligado · Novas ordens REAL bloqueadas para todos; saques liberados". O `real-ui` (caso 5, no `verify.sh`) preenche o motivo no diálogo e lê "Novas ordens REAL bloqueadas para todos; saques liberados" e "Desligado" na linha de estado; o `real-admin.test.tsx` faz o mesmo.

A. O campo do motivo fica na tela, no cartão "O que muda", abaixo dos dois efeitos, com o contador e as recusas de hoje (vazio e acima de 500), e `data-testid` novo `admin-real-kill-switch-reason`; "Ligar…" ou "Desligar kill switch REAL" confere o motivo e abre a confirmação de hoje com o efeito e o motivo como texto, sem campo; "Confirmar" envia como hoje (mesma rota, mesma `Idempotency-Key`, mesma auditoria). A linha de estado é o selo e a frase: desligado "As carteiras do bot podem operar." (texto novo da prancheta); ligado "Novas ordens REAL bloqueadas para todos; saques liberados" (texto de hoje). O `real-ui` (caso 5) e o `real-admin.test.tsx` passam a preencher o motivo na tela, sem apagar caso (Recomendada: segue o FR22 e a prancheta e mantém o passo de confirmação de hoje)
B. Manter o motivo no diálogo, como hoje; a tela ganha a linha de estado e o cartão "O que muda" sem o campo; desvio novo; o `real-ui` não muda
C. Seguir a prancheta ao pé da letra: o motivo na tela e o botão age direto, sem confirmação
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Sem desvio.

## Q11. [REAL · Usuários] O que a coluna "Divergência" mostra? (para o fundador: dinheiro)

A prancheta `AdminRealUsuarios` mostra "Aberta" (na cor de erro) ou "—". O app mostra "N aberta(s)" com o número de divergências abertas da pessoa, ou "—". Nenhum spec lê essa coluna; o `real-admin.test.tsx` não lê o número.

A. "Aberta" quando a pessoa tem pelo menos uma divergência aberta, em texto na cor de erro, e "—" sem nenhuma, como a prancheta; o número de cada uma fica na aba "Divergências" (Recomendada: segue a prancheta sem desvio, e o texto continua dizendo o estado)
B. Manter "N aberta(s)", como desvio novo
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Sem desvio.

## Q12. [REAL · Detalhe do usuário] A data da liberação continua ao lado do estado? (para o fundador: liberação do REAL)

A prancheta `AdminRealUsuario` mostra só "Liberação: Vigente". O app mostra o selo do estado e, quando a liberação tem data de efeito, " · <data e hora>" (o fim da quarentena de 24 horas). Nenhum spec lê essa data.

A. Manter a data de efeito depois do selo, como hoje, com o selo "Vigente" (FR22.1); desvio novo (Recomendada: é a única tela que mostra quando a quarentena de 24 horas termina)
B. Seguir a prancheta: só o selo
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15). Desvio nº 42.
