# Requisitos — Reestilização v2

Base:
- a descrição inicial do intent: "Reestilização v2 dos apps web e admin conforme o canvas: tema claro padrão com tema escuro opcional, Plus Jakarta Sans e nova paleta de selos";
- as etapas anteriores deste intent: `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/constraint-register.md` (C-01 a C-20) e `raid-log.md` (R-01 a R-06), `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (B1 a B5), `ideation/rough-mockups/wireframes.md` e `user-flow.md`, `inception/practices-discovery/team-practices.md` e as respostas Q1 a Q3 de `requirements-analysis-questions.md`;
- a base de conhecimento do código: `business-overview.md`, `architecture.md` e `code-structure.md` em `aidlc/spaces/default/codekb/eureka-trader-ai/`;
- o canvas em `docs/design/reestilizacao-v2/`.

## Análise do objetivo

O fundador quer que os dois apps passem confiança aos convidados do beta antes da publicação na AWS. Hoje o tema escuro parece pesado e técnico (`intent-statement.md`, Q1). O resultado esperado é o visual do canvas, com tema claro e suave por padrão, um tema escuro opcional, a fonte Plus Jakarta Sans e uma paleta de selos em que cada cor tem um só sentido.

| Aspecto | Avaliação |
|---|---|
| Tipo | melhoria de interface em código existente (brownfield) |
| Alcance | os dois apps Next.js (`apps/web` com 20 telas e `apps/admin` com 17); não mexe na API, no worker, no TxSigner, no banco nem na AWS (`business-overview.md`, `architecture.md`) |
| Clareza | alta: o canvas tem 41 pranchetas e o guia de estilo, e as decisões em aberto foram resolvidas no escopo e nas práticas |
| Complexidade | padrão: muitas telas de baixo risco cada, com dois riscos técnicos concentrados na base (contraste e script do tema sob a CSP) |
| Profundidade | Standard |

Quem usa: os convidados do beta, no `apps/web`, e o fundador, no `apps/admin` (`intent-statement.md`, Q2).

## Requisitos funcionais

### Tema claro e escuro (`apps/web` e `apps/admin`)

- **FR1** — Os dois apps oferecem duas paletas com os mesmos papéis de cor: a clara, que vale por padrão, e a escura (`scope-document.md`; C-02, C-11).
  - **FR1.1** — Na primeira visita, e sempre que não houver escolha guardada válida, o app mostra o tema claro. Ele não segue a preferência de cor do sistema (C-11).
  - **FR1.2** — As duas paletas ficam no mesmo arquivo de tema de cada app (`src/app/theme.css`), declaram o mesmo conjunto de variáveis e cada uma declara o próprio `color-scheme` (C-02; `team-practices.md`, "Duas paletas no mesmo arquivo de tema").
  - **FR1.3** — Nenhuma cor da tela fica fora do tema: a sobreposição dos diálogos e as cores do ícone do app passam a vir das variáveis do tema, ou ficam neutras nos dois temas (`team-practices.md`; achado do levantamento do código).
  - **FR1.4** — No `apps/admin`, as paletas são as mesmas, com a cor de marca grafite do canvas. Essa é a única diferença entre os arquivos de tema dos dois apps (C-12).

- **FR2** — Um botão "Tema escuro" troca o tema na hora (`scope-document.md`; `user-flow.md`).
  - **FR2.1** — O botão fica no topo das telas com sessão e no cabeçalho das telas sem sessão, nos dois apps (`wireframes.md`).
  - **FR2.2** — O botão tem nome acessível e informa por `aria-pressed` se o tema escuro está ligado (`wireframes.md`; C-16).
  - **FR2.3** — Ao trocar, o app guarda a escolha no armazenamento local do navegador (`localStorage`), por aparelho. Nada vai para a API, o servidor ou o banco (C-10).
  - **FR2.4** — Clicar de novo volta ao tema claro e guarda essa escolha (`user-flow.md`).
  - **FR2.5** — Outra aba aberta do mesmo app segue a escolha na próxima vez que carregar a página. Ela não troca de tema na hora (Q2).

- **FR3** — O tema guardado já aparece na primeira pintura da página, sem piscar o claro (`scope-document.md`; R-02).
  - **FR3.1** — Um script próprio do app, de conteúdo fixo, roda no `<head>` antes da primeira pintura, com o nonce da requisição. Ele lê a escolha guardada e põe o seletor do tema no `<html>` (C-03; `team-practices.md`).
  - **FR3.2** — Se a leitura falhar (armazenamento bloqueado, valor ausente, inválido ou ilegível), o tema claro vale e nenhum erro aparece na tela (`team-practices.md`, "Script do tema").
  - **FR3.3** — O script fica num único arquivo por app. A regra `react/no-danger` continua valendo no resto do código, com a exceção aberta só para esse arquivo (`team-practices.md`, Q2 das práticas).
  - **FR3.4** — O layout dos dois apps lê o nonce que o middleware repassa em `x-nonce`; hoje só o web lê (`code-structure.md`; levantamento do código).

### Tipografia, selos e componentes

- **FR4** — Os textos usam a Plus Jakarta Sans e os números a JetBrains Mono, servidas pelo próprio app por `next/font`. A Inter sai dos dois apps (C-06).

- **FR5** — O componente de selo tem as seis variantes do canvas: modo PAPER, modo REAL, sucesso, atenção, erro e neutro. A variante neutro cobre também o dado `unknown` (C-13; canvas, `Estilo.dc.html`).
  - **FR5.1** — O selo não leva ícone: o texto diz o estado, e a cor nunca é o único sinal (C-13, C-16).
  - **FR5.2** — O símbolo de hoje sai de um selo só quando nenhum spec de ponta a ponta nem teste Jest lê aquele texto. Onde algum lê, o selo ganha o visual novo, o texto fica e o caso entra na lista do fundador (C-13; R-03).
  - **FR5.3** — Os glifos "◆" e "◇" que ficam dentro de um h1 continuam `aria-hidden` (`wireframes.md`, "Decisões do canvas já resolvidas").

- **FR6** — Botões, campos, cartões, menu lateral, topo, abas e diálogos seguem o estilo do canvas, nos dois temas e nos dois apps (`scope-document.md`; `wireframes.md`; canvas `WebNav.dc.html`, `WebTop.dc.html`, `AdminTop.dc.html`, `AdminRealTabs.dc.html`).

### Telas

- **FR7** — As telas do `apps/web` passam ao visual novo nos dois temas, na ordem do backlog (`intent-backlog.md`):
  - **FR7.1** — B1: entrar, painel e scanner (W1 a W3), junto com a base do tema (FR1 a FR6).
  - **FR7.2** — B2: as telas do PAPER: bots (lista, criação, assistente e detalhe), P&L, conta, convite (duas rotas), novo aceite, termos e privacidade (W4 a W14).
  - **FR7.3** — B3: as telas do REAL: visão geral, ativação, depósito e saque, modo e ordens (W15, W16, W18 a W20). A rota `/real/carteira` (W17) só redireciona e não tem tela própria (`wireframes.md`).
- **FR8** — B4: o `apps/admin` passa ao visual novo nos dois temas, com o mesmo comportamento de tema do web: a entrada, o acesso restrito e as telas A1 a A17 (`intent-backlog.md`; `wireframes.md`; C-12).
- **FR9** — Cada tela mantém a hierarquia de hoje: o mesmo título h1, as mesmas seções, na mesma ordem que os specs leem. A coluna h1 de `wireframes.md`, conferida no código, é a referência (`wireframes.md`; C-07).
- **FR10** — As telas e os estados sem prancheta própria recebem o guia de estilo (`Estilo.dc.html`) nos dois temas, sem layout novo (C-14; `wireframes.md`, coluna "Cobertura" e seção "Estados sem esboço"). Isso cobre:
  - as telas parciais ou sem prancheta: W6, W11, W14, A17 e o acesso restrito do admin;
  - os estados carregando, vazio, erro, não encontrado, `unknown` e acesso restrito;
  - em 360 px, o menu em painel e o aviso "feita para computador".
- **FR11** — Os gráficos do canvas (o P&L no painel e a tendência no scanner) entram só onde a API de hoje já entrega a série de dados que o gráfico precisa, sem rota nem contrato novo. Onde não entrega, o gráfico fica fora e entra numa lista para um intent futuro (`intent-backlog.md`, B5, Should; Q1).

## Requisitos não funcionais

- **NFR1 — Contraste.** O teste de contraste de cada app confere as duas paletas com os limites de hoje: texto 4,5:1, borda de campo e anel de foco 3:1. Ele confere também os pares de texto e fundo das seis variantes do selo e a cor grafite do admin, nas duas paletas. Uma cor reprovada é ajustada no arquivo de tema, e o ajuste vai ao fundador (C-08, C-16; R-01; `team-practices.md`, "Contraste nos dois temas").
- **NFR2 — Mesmas variáveis nas duas paletas.** Um teste confere que a paleta clara e a escura declaram as mesmas variáveis, e que os arquivos de tema dos dois apps só diferem na cor grafite do admin (`team-practices.md`, "Paridade do tema e do kit entre os apps").
- **NFR3 — CSP estrita.** A CSP do `apps/web` continua sem `'unsafe-inline'`, e nenhuma página dos dois apps viola a CSP no navegador. A CSP do `apps/admin` não é afrouxada além do que já tem hoje. O `'unsafe-inline'` que ela já tem em `style-src` entra na lista de pendências do fundador (C-03, C-04; Q3).
- **NFR4 — Sem piscar.** Depois de escolher o tema escuro e recarregar, a primeira pintura já mostra o escuro. Um spec de ponta a ponta novo, só de leitura, confere isso e falha em qualquer violação de CSP. O fundador o acrescenta ao `verify.sh` (R-02; `team-practices.md`, fatia do esqueleto).
- **NFR5 — Os specs não mudam.** Todos os specs que o `verify.sh` roda continuam verdes, sem mudança. A referência deste intent é de 125 casos em 29 arquivos no commit `6dab7e7`, e substitui os "105 casos" da declaração do intent. Os textos, `data-testid`, `id`, papéis, rótulos e a estrutura que os specs leem não mudam (C-07; `team-practices.md`, Q4 das práticas).
- **NFR6 — Cobertura.** O Jest de cada app fica com pelo menos 80% de cobertura de linhas. Os componentes de `src/components/ui` contam na cobertura, e cada componente que uma tela usa tem testes (C-08; `team-practices.md`).
- **NFR7 — 360 px.** Nenhuma tela rola para o lado em 360 px, em nenhum dos dois temas; tabelas largas rolam dentro da própria região (C-09).
- **NFR8 — Acessibilidade básica nos dois temas.** Toda ação funciona pelo teclado, o foco fica visível, os rótulos ficam visíveis e a cor sempre vem com texto (C-16).
- **NFR9 — Sem pacote novo.** Nenhum pacote novo de produção entra sem decisão registrada do fundador. O tema é feito sem `next-themes`, e a lista fechada de dependências (`real-lint.test.ts`) continua valendo (C-05).
- **NFR10 — Sem estilo inline nem CSS à mão.** Nenhum componente usa `style=` nem gera `<style>` sem nonce. Fora o arquivo de tema e a entrada do Tailwind, nenhuma folha de estilo é escrita à mão, e o CSS antigo sai no fim da migração de cada app (C-04; `team-practices.md`, Code Style).
- **NFR11 — Testes de segurança que leem o código.** `real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts` e `guest-bundle-test.mjs` continuam verdes. Qualquer mudança neles exige decisão registrada do fundador; a única prevista é a exceção da `react/no-danger` para o arquivo do script do tema, com o teste de guarda do FR3.3 (`team-practices.md`).
- **NFR12 — Prova visual.** No fim de cada parte (B1 a B4), e uma vez antes da publicação na AWS, o workflow `captures` fotografa todas as telas dos dois apps nos dois temas, em 1280 e 360 px, no Chromium, no Firefox e no WebKit, num só run. O fundador revisa essas capturas (C-18, C-20; `team-practices.md`, Q5 das práticas).
- **NFR13 — Paridade do kit.** O script do tema, a lógica do botão e o arquivo de tema são iguais nos dois apps, e um teste compara cada um entre os apps (`team-practices.md`).

## Cantos conferidos (lista de cantos)

Os componentes deste intent são o tema (as paletas, o script e o botão), o selo, os componentes do kit e as telas. Cada condição que se aplica virou requisito ou premissa:

| Condição | Onde ficou |
|---|---|
| Armazenamento bloqueado, valor ausente, inválido ou ilegível | FR3.2 |
| Mesmo usuário em várias abas | FR2.5 |
| Primeira execução, sem dado guardado | FR1.1 |
| Carregando, vazio e erro como estados distintos; `unknown` diferente de zero | FR10 e FR5 (variante neutro); C-15 |
| Status nunca só por cor; teclado, contraste | FR5.1, NFR1, NFR8 |
| Texto muito longo ou tabela larga em 360 px | NFR7 |
| A mesma informação em dois lugares (selo do modo no menu e no h1) | FR5 e FR9: mesmo texto, mesmo visual |
| Navegadores suportados | NFR12: Chromium, Firefox e WebKit |
| Funciona local e falha na CI | `verify.sh` e CI verdes no mesmo commit (`team-practices.md`) |

## Restrições

- A troca é só de visual. As regras de negócio, as rotas, o contrato da API, o banco e a AWS não mudam; PAPER e REAL nunca são somados; o dado de mercado ausente continua `unknown`, nunca zero (C-15).
- Continuam o Tailwind CSS v4 e os componentes shadcn/ui copiados em `src/components/ui` (C-01).
- Só o fundador altera `.github/workflows/` e as linhas de spec do `scripts/verify.sh` (C-19). Duas mudanças dependem dele: o spec novo da fatia no `verify.sh` (NFR4) e o `timeout-minutes` do `captures.yml` de 90 para 180 (NFR12).
- O intent não implanta nada. A publicação na AWS e os convites esperam o fim da reestilização (C-17).
- A ordem de entrega segue a dependência e o risco: B1, B2, B3, B4, com o B5 condicionado ao FR11 (`intent-backlog.md`).

## Premissas

- **A escolha do tema fica no navegador de cada app.** O `apps/web` e o `apps/admin` têm origens diferentes, então cada um guarda a própria escolha. Basta: o fundador escolhe o tema em cada app.
- **Telas fora do canvas.** O guia de estilo basta para as telas e os estados sem prancheta (FR10). A revisão do fundador sobre as capturas é a rede de segurança (R-06).
- **Componentes do Radix.** O Select, o Dialog e o Sheet do Radix já leem as variáveis do tema, então acompanham o escuro sem estilo próprio (R-04). As capturas nos três navegadores conferem isso.
- **Tempo das capturas.** Com os dois temas, o run cabe em 180 minutos; a estimativa da viabilidade é de 1,5 a 2 h e ainda não foi medida (R-05).

## Fora do escopo

- Mudança de regra de negócio, rota, contrato da API, banco ou AWS (`scope-document.md`).
- Mudança nos specs de ponta a ponta e nos textos e `data-testid` que eles leem (C-07).
- Pacote novo de produção, inclusive `next-themes`, sem decisão do fundador (C-05).
- Afrouxar a CSP de qualquer app. Endurecer a CSP do `apps/admin` também fica fora e vai para as pendências do fundador (Q3).
- Layout novo para telas que o canvas não desenhou (C-14).
- Guardar a escolha do tema na conta, no servidor (C-10).
- Seguir a preferência de cor do sistema (C-11).
- Trocar o tema na hora em outra aba aberta (Q2).
- Gráficos que precisem de dado ou rota nova na API (Q1).

## Perguntas em aberto

- Quais gráficos do canvas a API de hoje já alimenta: fica para o desenho funcional da parte B5 (FR11).
- Quais selos com símbolo são lidos por algum spec ou teste Jest: a lista sai na conferência de cada selo (FR5.2).
- O tempo real do `captures` nos dois temas: medido no primeiro run (NFR12).

## Assumptions & Open Questions

As premissas e as perguntas em aberto estão nas seções "Premissas" e "Perguntas em aberto" acima. Cada pergunta em aberto tem a etapa que a resolve, e nenhuma bloqueia as histórias de usuário.
