# Histórias de usuário — Novo visual do frontend

Base: `inception/requirements-analysis/requirements.md` (FR1 a FR5, NFR1 a NFR10), `personas.md`, `user-stories-questions.md` (Q1 a Q3), `ideation/rough-mockups/wireframes.md` e `aidlc/spaces/default/codekb/eureka-trader-ai/component-inventory.md`.

As histórias estão divididas por parte da entrega, B1 a B4 (Q2). A história US5.1 guarda os critérios comuns a todas as telas, e as outras a citam (Q3). Em toda tela, os textos, as rotas, os `data-testid`, os papéis e os rótulos são os de hoje (FR3.1).

## Grupo US5 — Qualidade comum (vale para todas as partes)

### US5.1 — Qualidade comum de toda tela migrada

**Como** convidado do beta (P1), **quero** que as telas novas funcionem tão bem quanto as de hoje, de forma acessível e segura, **para** confiar no produto sem perder nada do que já funcionava.

**Prioridade:** Must. **Requisitos:** NFR1, NFR2, NFR3, NFR5, NFR6, NFR7, NFR8, NFR10.

- **AC5.1.1** Dado o fim de uma parte, quando o `bash scripts/verify.sh` roda, então todos os specs da linha de base da B1 passam sem mudança.
- **AC5.1.2** Dado o Jest de cada app, quando roda com a cobertura, então a cobertura de linhas é de pelo menos 80%, contando `src/components/ui`. Todo teste Jest ajustado confere o mesmo comportamento e está listado no resumo da Unit.
- **AC5.1.3** Dado o `apps/web`, quando uma tela migrada abre, então a CSP continua sem `'unsafe-inline'` e o navegador não registra nenhuma violação. O ESLint dos dois apps recusa a propriedade `style`.
- **AC5.1.4** Dado o arquivo de tema, quando o teste de contraste roda, então todo par de texto e fundo tem pelo menos 4,5:1, e as bordas de campo e o anel de foco têm pelo menos 3:1.
- **AC5.1.5** Dado qualquer elemento interativo, quando recebe o foco pelo teclado, então o anel de foco aparece. Toda ação da tela é alcançável só pelo teclado.
- **AC5.1.6** Dada uma tela migrada em 360 px, quando a página carrega, então ela não rola para o lado. As tabelas rolam dentro do `TableScroll`.
- **AC5.1.7** Dado `prefers-reduced-motion: reduce`, quando um menu, diálogo ou estado muda, então nenhuma animação roda. Sem essa preferência, as transições duram até 200 ms.
- **AC5.1.8** Dado o fim de uma parte, quando as telas migradas são abertas à mão no Firefox e no Safari, então elas funcionam como no Chromium.
- **AC5.1.9** Dados os dois apps, quando lint, formatação e verificação de tipos rodam, então tudo fica verde.

**INVEST:** independente das telas e testável por comandos e specs. Não é pequena, mas é um contrato que se repete por parte, e não trabalho novo.

### US5.2 — Aprovação visual de cada parte

**Como** fundador como administrador (P3), **quero** ver capturas de tela de cada parte antes de aprová-la, **para** decidir com evidência se o visual está bom.

**Prioridade:** Must. **Requisitos:** FR5.2, FR5.3, NFR9.

- **AC5.2.1** Dado o fim de uma parte, quando chega o ponto de controle, então existem capturas de cada tela migrada em 1280 px e em 360 px, feitas com o Playwright.
- **AC5.2.2** Dado o resumo da parte, quando o fundador o lê, então ele traz o tamanho do JavaScript de cada rota antes e depois, medido no `next build`, com a explicação de qualquer aumento acima de 20%.
- **AC5.2.3** Dado o resumo da parte, quando o fundador o lê, então ele traz o resultado da conferência à mão no Firefox e no Safari (AC5.1.8).

## Grupo US1 — Parte B1: base e fatia de ponta a ponta (`apps/web`)

### US1.1 — Tema e marca

**Como** convidado do beta (P1), **quero** um visual escuro, legível e consistente, com marca própria, **para** sentir que uso um produto pronto.

**Prioridade:** Must. **Requisitos:** FR1.1, FR1.4, FR1.5.

- **AC1.1.1** Dado o `apps/web`, quando qualquer tela abre, então as cores vêm de um único arquivo de variáveis CSS com os papéis da direção visual. O `tokens.ts` não existe mais.
- **AC1.1.2** Dada uma tela com valores, quando ela abre, então o texto está em Inter, os números em `tabular-nums` e os endereços de carteira e token em JetBrains Mono, encurtados no meio. As fontes vêm do próprio app.
- **AC1.1.3** Dada qualquer tela logada, quando ela abre, então o logotipo de texto "MemeTrade Analytics" aparece no topo da barra lateral, e a aba do navegador mostra o ícone "M".

### US1.2 — Componentes base e controles que os testes dirigem

**Como** convidado do beta (P1), **quero** botões, campos, tabelas e menus consistentes em todas as telas, **para** aprender o app uma vez só.

**Prioridade:** Must. **Requisitos:** FR1.2, FR1.3, FR1.6, FR1.7, NFR4.

- **AC1.2.1** Dado o `apps/web`, quando o build roda, então o Tailwind v4 é processado por `@tailwindcss/postcss`, com versões exatas em `devDependencies`.
- **AC1.2.2** Dado `src/components/ui`, quando é inspecionado, então existem só os componentes do shadcn/ui que o app usa, com o helper `cn()`.
- **AC1.2.3** Dado um `<select>`, rádio ou caixa de seleção que um spec ou teste dirige, quando a tela abre, então o controle continua nativo, com o visual do Tailwind. O Radix só aparece onde nenhum teste dirige o campo.
- **AC1.2.4** Dada a célula de valor do scanner, quando a pessoa passa o mouse ou foca nela, então a dica com `role="tooltip"` abre dentro da célula, com o visual novo.
- **AC1.2.5** Dado o `real-lint.test.ts`, quando ele roda, então a lista fechada de `dependencies` aceita exatamente os pacotes de interface usados e continua recusando o SDK Solana e qualquer biblioteca de transação.

### US1.3 — Navegação e layout

**Como** convidado do beta (P1), **quero** uma navegação lateral clara, que mostre onde estou e se estou no simulado, **para** me orientar sem esforço.

**Prioridade:** Must. **Requisitos:** FR2.1, FR2.2, FR2.3, FR2.4.

- **AC1.3.1** Dada uma tela logada a partir de 1280 px, quando ela abre, então a barra lateral mostra os itens e a ordem de hoje, e o item atual tem `aria-current="page"`. "Carteira do bot" só aparece com o REAL ligado.
- **AC1.3.2** Dado o PAPER, quando qualquer tela logada abre, então o topo mostra o selo "Simulado" e o menu da carteira.
- **AC1.3.3** Dada uma tela abaixo de 1280 px, quando a pessoa aperta o botão de menu, então a navegação abre num painel com o foco preso. Ao fechar, o foco volta ao botão.
- **AC1.3.4** Dada uma tela abaixo de 1280 px, quando ela abre, então o aviso de computador aparece como hoje, exceto em termos e privacidade. O link "Pular para o conteúdo" continua o primeiro foco.

### US1.4 — Entrar, painel e scanner

**Como** convidado do beta (P1), **quero** entrar, ver meu resumo e explorar o scanner com o visual novo, **para** confiar no produto desde o primeiro contato.

**Prioridade:** Must. **Requisitos:** FR3.1, FR3.2, FR3.4, FR3.6.

- **AC1.4.1** Dada a tela de entrar, quando ela abre, então aparece um cartão centralizado com as carteiras e o aviso de que a assinatura só serve para entrar, com o texto de hoje.
- **AC1.4.2** Dado o painel, quando ele abre, então os cartões Simulado (US$) e Real (SOL) ficam separados e nunca somados. O Simulado traz o aviso fixo, e o Real só aparece com o REAL ligado.
- **AC1.4.3** Dado o scanner, quando ele abre, então a fonte, o horário e a cobertura ficam visíveis, e todo valor ausente aparece como selo `unknown` com ícone e texto, nunca como zero.
- **AC1.4.4** Dadas essas três telas, quando uma está carregando, com erro ou vazia, então mostra o esqueleto, o Alert com o `correlationId` ou o estado vazio com a ação principal.

### US1.5 — Prova da CSP com componentes do Radix

**Como** fundador como usuário (P2), **quero** a prova automática de que os componentes novos funcionam com a CSP estrita, **para** não afrouxar a segurança do app.

**Prioridade:** Must. **Requisitos:** FR5.1, NFR3.

- **AC1.5.1** Dado o spec novo, que só lê, quando ele abre um Select do Radix, uma dica do Radix e um diálogo, então todos funcionam, e o spec falha em qualquer violação da CSP registrada pelo navegador.
- **AC1.5.2** Dado um componente com trava de rolagem, quando ele abre, então o `<style>` que ele coloca na página tem o nonce do pedido.
- **AC1.5.3** Dado o fim da B1, quando o resumo da Unit é lido, então ele pede ao responsável que acrescente o spec novo ao `verify.sh` e registra a contagem real de specs e de casos como linha de base.

## Grupo US2 — Parte B2: telas do PAPER (`apps/web`)

### US2.1 — Bots: lista, criação e detalhe

**Como** convidado do beta (P1), **quero** criar e acompanhar meus bots PAPER em telas claras, **para** entender o que cada bot faz e como vai.

**Prioridade:** Must. **Requisitos:** FR3.1, FR3.2, FR3.3, FR3.4.

- **AC2.1.1** Dada a lista de bots, quando ela abre, então aparece uma tabela com nome, selo de modo, selo de estado com texto, seleção de tokens, P&L e as ações de hoje.
- **AC2.1.2** Dada a criação do bot, quando a pessoa avança, então cada passo fica num cartão, com o progresso em texto ("Passo N de M"), e o foco vai para o título do passo.
- **AC2.1.3** Dado o detalhe do bot, quando ele abre, então Resumo, Ordens, Posições e Filtros em uso ficam em abas que funcionam pelas setas do teclado.
- **AC2.1.4** Dado um diálogo que já existe hoje (exclusão, confirmação do REAL, edição da seleção, pausa), quando ele abre, então tem o visual novo, prende o foco e o devolve ao botão que o abriu. Texto, comportamento e `data-testid` continuam os de hoje, e nenhum passo de confirmação novo é criado.

### US2.2 — P&L

**Como** convidado do beta (P1), **quero** ver o resultado do simulado separado do real, **para** nunca confundir dinheiro fictício com real.

**Prioridade:** Must. **Requisitos:** FR3.2, FR3.6.

- **AC2.2.1** Dado o P&L, quando ele abre, então os blocos Simulado (US$) e Real (SOL) ficam separados, sem total geral, e o aviso fixo fica no simulado.
- **AC2.2.2** Dado um valor de ganho ou perda, quando ele aparece, então traz o sinal (+ ou −) e o texto, além da cor.

### US2.3 — Conta, convite, novo aceite, termos e privacidade

**Como** convidado do beta (P1), **quero** que convite, termos, privacidade e conta tenham o mesmo visual cuidadoso, **para** confiar no produto desde o convite.

**Prioridade:** Must. **Requisitos:** FR3.1, FR3.2.

- **AC2.3.1** Dados conta, convite e novo aceite, quando abrem, então os formulários e textos ficam em cartões, com o conteúdo de hoje e os rótulos visíveis.
- **AC2.3.2** Dados termos e privacidade, quando abrem, então ficam em formato de leitura, com linha de cerca de 70 caracteres e índice lateral a partir de 1280 px. A partir de 320 px eles se adaptam, sem o aviso de computador.

## Grupo US3 — Parte B3: telas do REAL e fim do estilo antigo (`apps/web`)

### US3.1 — Telas do REAL

**Como** fundador como usuário (P2), **quero** que as telas do REAL deixem claro o que é dinheiro real e o que cada ação faz, **para** operar e sacar com segurança.

**Prioridade:** Must. **Requisitos:** FR3.3, FR3.5.

- **AC3.1.1** Dadas visão geral, ativação, carteira, depósito e saque, modo e ordens, quando abrem, então o título leva o selo âmbar REAL com texto e ícone, e os valores em SOL vêm de `features/real/money.ts`.
- **AC3.1.2** Dados os diálogos de dinheiro que já existem (confirmação de valor e diálogos condicionais), quando abrem, então mostram valor, destino e efeito com o visual novo, mantendo texto, comportamento e `data-testid`.
- **AC3.1.3** Dado o REAL desligado, o kill switch acionado, um saque pendente ou uma ordem ambígua, quando a tela abre, então o estado aparece com a mensagem de hoje e o visual novo.
- **AC3.1.4** Dada a carteira com o kill switch acionado, quando ela abre, então o saque continua visível e disponível.

### US3.2 — Fim do estilo antigo no `apps/web`

**Como** fundador como usuário (P2), **quero** que o `apps/web` termine sem o CSS antigo, **para** não manter dois estilos.

**Prioridade:** Must. **Requisitos:** FR4.1.

- **AC3.2.1** Dado o fim da B3, quando o código do `apps/web` é inspecionado, então não há CSS escrito à mão além da base do Tailwind e do arquivo de tema.

## Grupo US4 — Parte B4: `apps/admin`

### US4.1 — Layout, tema e componentes do admin

**Como** fundador como administrador (P3), **quero** o mesmo visual e a mesma navegação no admin, **para** usar os dois apps sem estranhar.

**Prioridade:** Must. **Requisitos:** FR1.1, FR1.3, FR2.1, FR2.2, FR2.3, FR2.5.

- **AC4.1.1** Dado o `apps/admin`, quando qualquer tela abre, então o tema vem do mesmo arquivo de variáveis CSS do `apps/web`, e os componentes vêm de `src/components/ui` do admin.
- **AC4.1.2** Dada uma tela a partir de 1280 px, quando ela abre, então a barra lateral traz os itens do admin e o topo mostra "Administração" e a carteira de administrador.
- **AC4.1.3** Dada uma tela do admin em 360 px, quando ela abre, então fica usável e sem rolagem lateral, com a navegação em painel e sem o aviso de computador, que hoje o admin não tem.

### US4.2 — Listas e formulários do admin

**Como** fundador como administrador (P3), **quero** convites, feedback, pedidos de dados, filtro padrão e metas em telas claras, **para** administrar o beta com rapidez.

**Prioridade:** Must. **Requisitos:** FR3.1, FR3.2, FR3.4.

- **AC4.2.1** Dadas as listas (convites, feedback, pedidos, divergências, tokens, usuários), quando abrem, então são tabelas densas com cabeçalho fixo e os estados de carregando, erro e vazio.
- **AC4.2.2** Dado o filtro padrão, quando a tela abre, então o formulário da nova versão mostra os pisos como texto de ajuda ligado ao campo (`aria-describedby`), e o histórico das versões fica ao lado.

### US4.3 — Kill switch, estado do sistema e REAL no admin

**Como** fundador como administrador (P3), **quero** que o kill switch e o estado do sistema fiquem inequívocos, **para** agir rápido num incidente.

**Prioridade:** Must. **Requisitos:** FR1.8, FR3.3, FR3.5.

- **AC4.3.1** Dado o kill switch (geral e do REAL), quando a tela abre, então o estado atual aparece em texto, e a confirmação de hoje ganha o visual novo, sem passo novo.
- **AC4.3.2** Dada a tela de estado do sistema, quando ela abre, então o elemento com `data-state` não é componente do Radix, e um teste Jest confere o atributo.

### US4.4 — Fim do estilo antigo no `apps/admin`

**Como** fundador como administrador (P3), **quero** que o admin termine sem o CSS antigo, **para** não manter dois estilos.

**Prioridade:** Must. **Requisitos:** FR4.2.

- **AC4.4.1** Dado o fim da B4, quando o código do `apps/admin` é inspecionado, então não há CSS escrito à mão além da base do Tailwind e do arquivo de tema.

## Dependências entre histórias

- **US1.1, US1.2 e US1.3** são a base. US1.4 e US1.5 dependem delas.
- **US2.x** depende do grupo US1.
- **US3.1** depende do grupo US2, e **US3.2** depende do US3.1.
- **US4.1** depende de US1.1 e US1.2, porque copia o tema e os componentes. US4.2, US4.3 e US4.4 dependem do US4.1.
- **US5.1 e US5.2** valem no fim de cada parte.

## Fora destas histórias (Won't neste trabalho)

- Telas novas, tema claro e página de apresentação (`requirements.md`, "Fora do escopo").
- Passos de confirmação novos: a FR3.3 vale só para os diálogos que já existem (AC2.1.4, AC3.1.2, AC4.3.1).
