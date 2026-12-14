# Geração de Units — Fidelidade ao canvas — Perguntas

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `inception/domain-design/components.md` (17 componentes) e `decisions.md` (ADR-001 a ADR-007), `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15), `inception/user-stories/stories.md` (19 histórias em 5 grupos, US1 a US5), `ideation/scope-definition/intent-backlog.md` (partes B1 a B5) e `inception/practices-discovery/team-practices.md`. O modelo de formato é a etapa de geração de Units do intent `261211-canvas-charts`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn do escopo", "Qn das práticas" e "Qn do desenho do domínio", todas respondidas e com o resumo confirmado.

## Assumptions & Open Questions

None.

## Já decidido

Estas decisões vêm das etapas anteriores e não voltam a ser perguntadas:

- **Primeira Unit:** a fatia fina da B1 (base comum nos dois apps, entrada com o painel "Sobre o MemeTrade", moldura do web com o h1 no topo e o selo do modo, "desconhecido" no scanner), provada por um spec novo só de leitura que o responsável acrescenta ao `verify.sh`, mais o run do `captures` nos dois temas (Q2 das práticas; `team.md`, Walking Skeleton).
- **Implantação:** nada é implantado neste intent; o produto continua um monólito por módulos mais os dois apps web, e a publicação espera o fim do intent (`team.md`, Deployment).
- **Componentes e fronteiras:** os 17 componentes e o ADR-007, que agrupa as telas pelas partes e divide a busca entre `scanner` e `marketdata` (desenho do domínio).
- **Ordem de entrega:** qual Unit vem depois da primeira é decisão do planejamento de entrega, não desta etapa. A regra de revisão visual da Q4 do escopo (uma parte só começa quando a anterior fecha com a revisão aprovada) é aplicada lá.

## Q1. [Fronteira] Como dividir o trabalho em Units?

A. Uma Unit por parte do backlog, cada uma de ponta a ponta (código, textos, testes que mudam junto, captura e comparação lado a lado):
   - **U1 `u1-base-comum`:** `ThemeTokens`, `UiKit` (com `PageHeading` e `NavItem`), `TextCatalog`, `ProhibitedTermsScan`, `WebShell`, `AdminShell` (só a moldura, com o h1 por propriedade), `WebEntryScreen`, "desconhecido" no scanner, `SliceSpec` e `CapturesSuite` com o admin nos dois temas;
   - **U2 `u2-scanner-painel`:** `ScannerListing` e `MarketListing` (a busca no servidor, o contrato e os tipos gerados), `WebScannerScreen`, `WebDashboardScreen`, a captura do detalhe do token e `ScannerLoadScenario` com o texto pronto do `load-test.yml`;
   - **U3 `u3-resto-paper`:** `WebPaperScreens` (assistente, bots, P&L, conta, convite, novo aceite e textos legais);
   - **U4 `u4-real-web`:** `WebRealScreens` (as 5 telas do REAL);
   - **U5 `u5-admin`:** `AdminScreens` e a entrada do admin.

   (Recomendada: cada Unit fecha uma parte que o fundador revisa nas capturas; a U1 é a fatia; o desenho do domínio já agrupou os componentes assim no ADR-007)
B. Três Units maiores: a base comum, o `apps/web` inteiro (B2 a B4) e o `apps/admin`
C. Uma Unit para o servidor (a busca) e uma por app web
X. Other (please specify)

[Answer]: A

## Q2. [Dependências] Que arestas o grafo de dependências leva?

Pelo código, U2, U3, U4 e U5 precisam só da U1 (tema, kit, catálogos, varredura e moldura). O link "Criar bot PAPER com este token" da U2 abre o assistente que já existe com `?chain=&mint=`, então a U2 não precisa da U3. A sequência B2 → B3 → B4 → B5 do backlog vem da regra de revisão visual, não de uma dependência técnica.

A. Só as dependências técnicas: U2, U3, U4 e U5 dependem só da U1. A sequência da revisão visual fica para o planejamento de entrega, que escolhe a ordem (Recomendada: o grafo descreve o que o código precisa, e a ordem é decisão econômica do planejamento)
B. A corrente do backlog no grafo: U2 depende da U1, U3 da U2, U4 da U3 e U5 da U4
X. Other (please specify)

[Answer]: A

## Q3. [Tipo] Que tipo cada Unit recebe, para decidir os artefatos de desenho da construção?

A. A U2 é `service`, porque muda a rota da lista do scanner, o contrato e a consulta, e leva o cenário de carga. A U1, a U3, a U4 e a U5 são `ui`, porque só mudam os apps web, os testes e as capturas (Recomendada: a U2 recebe os artefatos de servidor que a busca precisa; as outras não carregam documento de escala nem de modelo de negócio que não têm)
B. Todas sem tipo, com a matriz completa de artefatos de desenho em cada Unit
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Units:** uma por parte do backlog, cada uma de ponta a ponta:
  - U1 `u1-base-comum` (a fatia): tema, kit com `PageHeading` e `NavItem`, catálogos, varredura de termos proibidos, as duas molduras, a entrada, "desconhecido" no scanner, o spec da fatia e as capturas com o admin nos dois temas;
  - U2 `u2-scanner-painel`: a busca no servidor com o contrato, o scanner, o painel, a captura do detalhe e o cenário de carga com o texto pronto do `load-test.yml`;
  - U3 `u3-resto-paper`: as outras telas do PAPER;
  - U4 `u4-real-web`: as 5 telas do REAL do web;
  - U5 `u5-admin`: as telas e a entrada do admin.
- **Grafo:** só as dependências técnicas; U2, U3, U4 e U5 dependem só da U1. A ordem da revisão visual fica para o planejamento de entrega.
- **Tipos:** U2 é `service`; U1, U3, U4 e U5 são `ui`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
