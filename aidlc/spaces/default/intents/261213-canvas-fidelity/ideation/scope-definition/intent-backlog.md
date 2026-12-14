# Backlog do objetivo — Fidelidade ao canvas

Base: `scope-document.md`, `scope-definition-questions.md` (Q1 a Q5 desta pasta, todas com A, e o resumo confirmado em 2026-12-13), `ideation/intent-capture/intent-statement.md`, `ideation/feasibility/feasibility-assessment.md`, `constraint-register.md`, `raid-log.md` e `investigation-notes.md`, e a comparação `docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md`, no commit de partida `0367a99` [desc] [Q1].

A prioridade usa MoSCoW, e as cinco partes são Must. A ordem segue a dependência decidida na Q6 da viabilidade, não um WSJF: o valor de negócio só aparece quando o intent inteiro termina, porque a publicação e os convites esperam todas as partes (Q1 da captura) [Q1] [desc].

## Backlog (proto-Units)

| # | Item | MoSCoW | Depende de | Pranchetas | Por que nesta posição |
|---|---|---|---|---|---|
| B1 | Base comum (o esqueleto) | Must | canvas e comparação prontos (D-05); limite de 180 min do `captures` para fechar (D-02) | `Estilo`, `WebNav`, `WebTop`, `Entrar` (4) | todas as partes usam a moldura, as fontes e o login dela (Q6 da viabilidade) [Q1] [Q5] |
| B2 | Scanner e painel, com a busca e o botão | Must | B1 | `Scanner`, `ScannerEscuro`, `Main`, `PainelEscuro` (4) | são as telas que o convidado vê primeiro e a única parte com mudança no servidor (R-01) [Q1] [Q2] |
| B3 | O resto do PAPER | Must | B1; o botão da B2 leva ao assistente da B3 | `WebBots`, `WebBotNovo`, `WebBot`, `WebPnl`, `WebConta`, `WebConvite`, `WebNovoAceite`, `WebTermos` (8) | completa o caminho do convidado na primeira leva, só PAPER [Q1] |
| B4 | As 5 telas do REAL do web | Must | B1 | `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo`, `WebRealOrdens` (5) | o REAL chega aos convidados só depois do rollout do REAL; os textos já estão no catálogo (A-03) [Q1] |
| B5 | O `apps/admin` | Must | B1 (tipografia comum) | as 20 pranchetas `Admin*`, inclusive `AdminNav`, `AdminTop` e `AdminRealTabs` (20) | só o fundador usa o admin (Q6 da viabilidade) [Q1] |

São 41 pranchetas no total: 21 do `apps/web` e 20 do `apps/admin` [Q1].

**Fora (Won't):** o intervalo de 5 min, "Variação 24h" no "Ordenar por", "Conta criada em", a coluna "Decisão", qualquer outra mudança no servidor, pacote novo, CSP afrouxada, `style`, soma de PAPER e REAL, dados de exemplo do canvas como texto real, mudança nas caixas de aceite e implantação (`scope-document.md`, "Fora do escopo") [Q1].

### B1 — Base comum (o esqueleto)

**Itens** [Q1] [desc]:

- tipografia do canvas nos dois apps: h1 com peso 700 e espaçamento −0,02em, texto-base de 15 px, e o arquivo da JetBrains Mono 500 servido pelo `apps/web` e pelo `apps/admin`, com a lista fechada do `font-guard.test.ts` mudando junto (C-05);
- moldura do web: h1 da tela no topo, com o selo do modo ao lado; ícone antes de cada item do menu; selo "REAL" alinhado à direita do item; marca "MemeTrade";
- "desconhecido" no texto da tela, nos dois apps, no mesmo selo neutro, com o código mantendo o tipo `unknown` explícito (C-04);
- login com o painel de apresentação do canvas ("Sobre o MemeTrade", as frases e as pílulas) e os links de Termos de uso e de Política de privacidade, sem a frase "Ao entrar, você aceita…" (C-23); "Conectar Phantom" sempre visível, como na prancheta;
- a explicação da diferença entre os 125 casos e os 110 (abaixo).

**Diferença de 125 para 110 casos (I-04)** [Q5]: o `team.md` registra 125 casos em 29 arquivos no commit `6dab7e7` (`261210-restyle-v2`), e a medida da viabilidade dá 110 casos em 31 arquivos (29 pastas) no `0367a99`, com `npx --no-install playwright test --list` sobre as pastas do `verify.sh`. Entre os dois commits, `apps/web/e2e` e `scripts/verify.sh` só ganharam conteúdo: entraram as pastas `theme-first-paint` e `zz-pnl-chart` na linha do `verify.sh`, e os specs `u1-walking-skeleton/smoke` e `u4-discovery/smoke` ganharam linhas; nenhum spec nem caso saiu (`git diff --stat 6dab7e7 0367a99`). Logo, a diferença não vem de caso apagado nesse intervalo. A B1 roda a mesma contagem nos dois commits, registra a causa no resumo da Unit e a leva ao fundador, antes de a prática do `team.md` ganhar a referência nova. Até lá vale a medida de 110 [Q5] [Q2].

**Pré-requisito do fim da parte** [Q5]: o fundador sobe o `timeout-minutes` do job do `captures.yml` de 90 para 180 (I-03, D-02, C-18), porque o primeiro run do `captures` nos dois temas, estimado entre 1,5 e 2 h, vem desta parte. Sem isso a B1 não fecha; o código da parte pode avançar antes.

**Testes que mudam junto** [Q2]: os testes Jest que leem "MemeTrade Analytics" (`TopBar.test.tsx` e afins), "◆" e "unknown" fora do scanner, o `LoginScreen.test.tsx` (ordem do Tab a partir do h1) e o `font-guard.test.ts`. Os specs `u9-dashboard` e `u7-ledger-pnl` continuam lendo o h1 "Painel", agora no topo, e o `legal-documents` continua lendo o rodapé legal.

**Desvios conferidos na comparação** [Q3]: nº 1, nº 2, nº 7 e nº 8.

**Prova** [Q2]: o critério de pronto comum, abaixo, com a comparação lado a lado de `Estilo`, `WebNav`, `WebTop` e `Entrar` e o run do `captures` nos dois temas aprovado pelo fundador. Como esqueleto, a prova do ponto de controle é o run verde do `ci` do commit (C-21) [Q2] [desc].

**Dependências** [Q5]: o canvas e a comparação de 2026-12-13 (D-05); o limite de 180 minutos do `captures` (D-02) para fechar.

### B2 — Scanner e painel, com a busca e o botão

**Itens** [Q1] [desc]:

- **busca de token no servidor:** parâmetro novo na lista do scanner, que aceita o começo do símbolo ou o mint exato; entrada no `openapi-guest.yaml`, tipos do web gerados de novo e os testes de contrato, de lista fechada, de isolamento e de `unknown`; a rota não é nova e o tenant continua vindo do contexto de autenticação (C-08, R-06);
- **botão "Criar bot PAPER com este token"** no detalhe do token: um link para o assistente com `?chain=&mint=`, que já começa em "Escolher tokens" com o token; só app (C-09, A-01);
- scanner com as 7 colunas do canvas (Token, Preço, 24h, Tendência, Volume 24h, Liquidez, Cobertura), 3 filtros à vista (busca, liquidez mínima, ordenar) e os outros 6 em "Mais filtros" (Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem; Q2 dos esboços), o h2 "Tokens", a região "Tabela de tokens", a nota sobre "desconhecido" e o detalhe fixo com Holders, Idade e Risco e o seletor 1h, 4h e 1D;
- "Ordenar por" só com as ordens que a API já tem (desvio nº 10);
- painel com o aviso "Fonte simulada ativa. Os dados de mercado não são reais.", os cartões "Simulado · PAPER" e "Real · carteira do bot" com o resultado "desde o início", o cartão "Do scanner", "Seus bots" com o link "Novo bot" e o gráfico do P&L PAPER abrindo em 7D;
- **captura nova do detalhe do token** na suíte `apps/web/e2e-captures/` (por exemplo, `W03-scanner-detalhe`), que espera o detalhe pronto pelo `data-testid` dele antes da foto (R-08);
- **cenário de carga do scanner ampliado com a busca:** o código em `scripts/load/`, ao lado do cenário `charts` de hoje, com o seu teste `node:test`, como os cenários atuais (R-01);
- **texto pronto do `load-test.yml`:** o trecho que o fundador acrescenta às opções do workflow para rodar o cenário do scanner, entregue junto com a parte; só o fundador altera `.github/workflows/` (C-19, D-01).

**Testes que mudam junto** [Q2]: os specs `u1-walking-skeleton/smoke` e `keyboard` (Holders sai da tabela, "Preço", "desconhecido", ordem do Tab), `u4-discovery/smoke` (o filtro de holders vai para "Mais filtros", o detalhe fica fixo), `zz-pnl-chart` (abre em 7D), `u9-dashboard` e `u7-ledger-pnl` (o cartão vira "Seus bots") e o trecho do painel em `zz-paper-real-unico` ("Resultados por modo · desde o início"); os testes Jest do scanner e do painel que leem "unknown", "Price", "Holders", "Risco", "'1D'" e "Lista de tokens". Antes do push, rodam os testes antigos com lista fechada que o parâmetro novo alcança, como `U7ContractsTest` e `RouteRegistryTest` (regra de `project.md` de 2026-12-13; R-04) [Q2].

**Desvios conferidos na comparação** [Q3]: nº 3, nº 6, nº 9 e nº 10.

**Prova** [Q2]: o critério de pronto comum, com a comparação lado a lado de `Scanner`, `ScannerEscuro`, `Main` e `PainelEscuro` e o run do `captures` com a captura nova do detalhe; mais o código do cenário de carga com o seu `node:test` verde na CI e o texto pronto do `load-test.yml` entregue ao fundador. O run verde do cenário no SHA final fica para a publicação e não trava as partes seguintes (I-01) [Q2] [Q5].

**Dependências** [Q5]: B1. Para a publicação, e não para o fim da parte, o fundador põe o cenário no `load-test.yml` e o roda no SHA final (D-01, C-20).

### B3 — O resto do PAPER

**Itens** [Q1]:

- lista com o título "Bots PAPER", "Filtrar por estado", "Criar bot" e as colunas do canvas, mantendo PAPER e REAL, o filtro e a coluna Modo, e com a coluna nova "Seleção" (desvio nº 4);
- assistente de bot com as etapas 1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites e 5 Revisão e os textos do canvas ("Meus filtros", "Criar rascunho"); "Como o bot escolhe os tokens" na etapa 1, guardado no app até o rascunho existir, sem mudar o servidor; a escolha entre Simulado e Real e a estratégia modelo continuam na etapa 1, com o visual do canvas (desvios nº 19 e nº 20; C-09);
- detalhe do bot no layout do canvas, com "Tokens do último ciclo" sem a coluna "Decisão" (desvio nº 12);
- P&L no layout do canvas, com os dois blocos PAPER e REAL, sem soma (desvio nº 5; C-11);
- Conta com "Seus dados" e "Pedidos sobre os seus dados (LGPD)", sem "Conta criada em" (desvio nº 11) e sem "Modo REAL: indisponível no beta";
- convite e novo aceite no layout do canvas, com as caixas de aceite de hoje (desvios nº 13 e nº 14; C-16) e a marca "MemeTrade" no convite (desvio nº 7);
- termos e privacidade do web no layout do canvas, com o índice "Nesta página" e a linha de versão.

**Testes que mudam junto** [Q2]: os specs `u5-bots-decision` ("Bots PAPER" e as etapas novas), `zz-discovery-paper` (etapas e "desconhecido"), `zz-paper-real-unico` ("Meus bots", etapas e o botão do rascunho) e `u3-identity-access` ("Modo REAL: indisponível no beta" sai; "Marque os dois aceites" continua). O `zz-u2-screen-width` não muda, porque as caixas do novo aceite ficam. Os testes Jest que leem "Meus bots", "Modo e nome" e "Estratégia e tokens".

**Desvios conferidos na comparação** [Q3]: nº 4, nº 5, nº 7, nº 11, nº 12, nº 13, nº 14, nº 19 e nº 20.

**Prova** [Q2]: o critério de pronto comum, com a comparação lado a lado das 8 pranchetas da parte e o run do `captures` aprovado pelo fundador.

**Dependências** [Q1]: B1; o botão da B2 leva ao assistente desta parte, que já aceita o token pelo endereço, então a B3 não depende do fim da B2 para o código.

### B4 — As 5 telas do REAL do web

**Itens** [Q1]: o layout do canvas na visão geral do REAL, na ativação, em depósito e saque, em modo e em ordens. As 24 frases conferidas das 5 telas já estão no catálogo (A-03); muda o layout, não o texto. O REAL continua desligado por padrão e formatado só por `features/real/money.ts` [Q1] [desc].

**Testes que mudam junto** [Q2]: os testes Jest das telas do REAL que leem a estrutura nova; os specs do REAL (`real-ui`, `u3-real-csp` e afins) continuam lendo os mesmos textos.

**Desvios conferidos na comparação** [Q3]: nenhum desvio próprio.

**Prova** [Q2]: o critério de pronto comum, com a comparação lado a lado das 5 pranchetas e o run do `captures` aprovado pelo fundador. Uma mudança só de visual nas telas do REAL não aciona o portão do `load-test` [Q2] [desc].

**Dependências** [Q1]: B1.

### B5 — O `apps/admin`

**Itens** [Q1]:

- moldura com o h1 da tela no topo e o selo "REAL" sem símbolo nas telas do REAL; a nota fixa "Sem acesso a ledger, operações ou carteira completa dos convidados…" junto do h1 (desvio nº 17); o rodapé legal (desvio nº 18);
- entrada com os textos do canvas e os botões "Conectar Phantom" e "Conectar Solflare" sempre à vista;
- layouts do canvas em Estado (4 cartões e depois os grupos), Feedback (cartões), Pedidos (cabeçalho "Ações" visível), Pedido, Tokens bloqueados (a frase do efeito na tela), Kill switch REAL (linha de estado, "O que muda" e o motivo na tela) e Divergências (ordem das colunas, botão "Compensar", desvio nº 16);
- "Vigente" no lugar de "Ativa" na liberação do REAL;
- termos e privacidade do admin como páginas públicas, fora da moldura, com as abas "Termos de uso" e "Política de privacidade" (desvio nº 15; C-24).

**Testes que mudam junto** [Q2]: os testes Jest do admin que leem "◆ REAL" (`real-admin.test.tsx`), "unknown" (`SystemStatusPage`, `screen-classes`), "Ativa" e a estrutura de Estado e Feedback. Os specs do admin (`u4-admin-width`, `u8-admin-feedback`) leem textos que não mudam. O elemento com `data-state="known|unknown"` do `SystemStatusPage` continua fora de componente do Radix.

**Desvios conferidos na comparação** [Q3]: nº 15, nº 16, nº 17 e nº 18.

**Prova** [Q2]: o critério de pronto comum, com a comparação lado a lado das 20 pranchetas `Admin*` e o run do `captures` aprovado pelo fundador. Depois da B5 há mais um run do `captures`, antes da publicação (Q8 da captura) [Q2] [desc].

**Dependências** [Q1]: B1 (a tipografia comum dos dois apps).

## Dependências

```mermaid
flowchart LR
  C[Canvas e comparacao prontos] --> B1[B1 Base comum - esqueleto]
  T[Limite de 180 min no captures] --> B1F[Fim da B1]
  B1 --> B1F
  B1F --> B2[B2 Scanner e painel]
  B2 --> B3[B3 Resto do PAPER]
  B3 --> B4[B4 Telas do REAL do web]
  B4 --> B5[B5 apps/admin]
  B5 --> P[Publicacao]
  L[Cenario do scanner no load-test.yml e run verde no SHA final] --> P
```

Em texto [Q1] [Q4] [Q5]: o canvas e a comparação liberam a B1. A B1 só fecha com o limite de 180 minutos no `captures`. As partes seguem a ordem B2, B3, B4 e B5, e uma parte só começa quando a anterior fecha com a revisão visual aprovada (Q4 desta pasta). A publicação, fora deste intent, espera a B5 e o cenário do scanner no `load-test.yml` com um run verde no SHA final. Pelas dependências técnicas, B3, B4 e B5 dependem só da B1; a sequência entre elas vem da regra de revisão da Q4.

## Fluxo de valor

O valor chega ao convidado quando ele entra pelo login com o painel de apresentação (B1), vê o painel e o scanner como no canvas, procura um token pelo nome ou pelo mint e cria um bot PAPER com ele (B2), passa pelo assistente nas etapas do canvas e acompanha o bot e o P&L (B3) [Q1] [desc]. Esse caminho fica pronto no fim da B3. A B4 completa as telas que o convidado vê depois do rollout do REAL, e a B5 completa a ferramenta do fundador; as duas vêm antes da publicação, que espera o intent inteiro [Q1].

## Critério de pronto de cada item

O mesmo para as cinco partes (`scope-document.md`, "Critério de pronto de cada parte") [Q2]:

- o run do `ci` do commit verde (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto;
- pelo menos 110 casos no `verify.sh`, sem caso apagado;
- cobertura de pelo menos 80% em cada app web e no backend;
- cada teste ajustado listado no resumo da Unit;
- a comparação lado a lado das pranchetas da parte vazia ou só com desvios da lista do fundador;
- o run do `captures` da parte, nos dois temas, aprovado pelo fundador.

Na B2, também o código do cenário de carga com o seu `node:test` e o texto pronto do `load-test.yml` [Q2]. Se a revisão visual reprovar, a parte não fecha e a seguinte não começa; as correções entram em commits da mesma parte, com um novo `captures` [Q4].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: `scope-definition-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct"). As perguntas da captura são citadas como "Qn da captura" (`ideation/intent-capture/intent-capture-questions.md`, todas com A), e as da viabilidade como "Qn da viabilidade" (`ideation/feasibility/feasibility-questions.md`, todas com A) [Q1] [Q5].
- Evidência do código, do canvas e dos testes: `ideation/feasibility/investigation-notes.md` (§2 a §6) e a comparação de 2026-12-13; contagem dos commits: `git diff --stat 6dab7e7 0367a99 -- scripts/verify.sh apps/web/e2e` [Q5].
- Restrições, riscos, problemas e dependências (C-xx, R-xx, I-xx, D-xx, A-xx): `ideation/feasibility/constraint-register.md` e `raid-log.md`; lista de desvios: `ideation/feasibility/feasibility-assessment.md` [Q3].

## Assumptions & Open Questions

None.
