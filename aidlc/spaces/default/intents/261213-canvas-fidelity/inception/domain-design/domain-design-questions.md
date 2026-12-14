# Desenho do domínio — Perguntas

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15), `inception/user-stories/stories.md` (US1 a US5), `inception/refined-mockups/` (`mockups.md`, `interaction-spec.md`, `design-system-mapping.md`, `accessibility-checklist.md` e a revisão `reviews/review-01.md`), `inception/practices-discovery/team-practices.md`, `inception/reverse-engineering/developer-scan.md` e a base de conhecimento do código (`aidlc/spaces/default/codekb/eureka-trader-ai/`), conferidos no código de hoje (`AppShell.tsx`, `TopBar.tsx`, `BotsShell.tsx`, `RealArea.tsx`, `AdminLayout.tsx`, `AdminShell.tsx`, `MarketListingQuery.java`, `ScannerQuery.java`, `ScannerController.java`, `JdbcMarketListingQuery.java` e `content/prohibited-terms.test.ts`). O modelo de formato é a etapa de desenho do domínio do intent `261210-restyle-v2`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn da captura", "Qn da viabilidade", "Qn do escopo", "Qn dos esboços", "Qn das práticas", "Qn dos requisitos" e "Qn dos esboços refinados", todas respondidas e com o resumo confirmado. Restrições e riscos (C-xx, R-xx): `ideation/feasibility/constraint-register.md` e `raid-log.md`; desvios nº 1 a nº 21: `ideation/feasibility/feasibility-assessment.md` e `inception/refined-mockups/mockups.md`. Os achados R-01 e R-02 citados abaixo são os da revisão dos esboços refinados (`inception/refined-mockups/reviews/review-01.md`).

## Assumptions & Open Questions

None.

## Já decidido

A mudança fica quase toda nos dois apps Next.js. No servidor, só entra a busca de token na rota que já existe, `GET /api/v1/scanner/tokens`, com o parâmetro `search` (FR7). Não entram tabela, migração nem índice (NFR5.2), e o worker, o TxSigner e o banco não mudam. Estas decisões vêm das etapas anteriores e não voltam a ser perguntadas:

- **Busca:** o formato do termo, o começo do símbolo sem diferenciar caixa, o mint exato só para 32 a 44 caracteres Base58, os sinais como literais, o termo no cursor, o 400 no `ProblemDetail` e o símbolo `unknown` que nunca casa (FR7.2 a FR7.9; Q2 dos requisitos).
- **Moldura:** h1 da tela no topo com o selo do modo e um único h1 por tela (FR4.1, FR20.1), ícones do `lucide-react` em `size-5` e `strokeWidth={1.8}` (Q1 dos esboços refinados), menu em `Sheet` abaixo de 1280 px e página sem rolagem lateral em 360 px (NFR11).
- **Textos:** todo texto de interface fica no catálogo do app, inclusive `aria-label`. A varredura de termos proibidos lê todos os catálogos do web, e o admin ganha o mesmo teste com a mesma lista (NFR14; Q4 das práticas).
- **Kit e tema:** código copiado igual nos dois apps, sem pacote compartilhado nem workspace pnpm, com testes de paridade (`theme.test.ts`, `lib/theme/parity.test.ts`, `font-guard.test.ts`). A tipografia nova entra no `@theme` do `theme.css` (Q2 dos esboços refinados).

Estas perguntas tratam só do que o catálogo de componentes e os ADRs precisam e ainda tem mais de uma opção.

## Q1. [Fronteira] Onde o termo da busca entra no servidor?

Hoje o `ScannerQueryParser` (módulo `scanner`) monta um `ScannerQuery(filters, sort, order, cursor, limit)`. O `ScannerService` passa um `MarketListingQuery.ListingRequest` ao módulo `marketdata`, que é o dono da consulta. O `Filters` tem seis campos. O `anyActive()` dele decide se o `ScannerController` registra a métrica dos tokens excluídos por `unknown`. O mesmo registro é construído também pelo `ledger/loadtest/LoadtestTokens` e por cinco testes. O `ScannerQuery.filtersDigest()` resume só os filtros.

A. Um valor próprio, `TokenSearch` (o prefixo do símbolo já aparado e, quando o termo tem de 32 a 44 caracteres Base58, também o mint), na interface pública `MarketListingQuery`. Ele entra como `Optional<TokenSearch> search` no `ListingRequest` e no `ScannerQuery`, à parte do `Filters`. O `ScannerQueryParser` valida o termo e monta o valor, e o `JdbcMarketListingQuery` aplica a busca. O `filtersDigest()` acrescenta `|search=<termo>` só quando a busca existe, então o resumo de um pedido sem busca continua igual ao de hoje. O `Filters`, o `anyActive()`, a métrica e o `LoadtestTokens` não mudam (Recomendada: a busca não é um filtro que exclui por `unknown`, então a métrica continua medindo só os filtros; o cursor de quem já está paginando continua valendo depois da implantação; nenhum código fora do `scanner` e do `marketdata` muda)
B. Um sétimo campo `Optional<String> search` no `MarketListingQuery.Filters`, que entra no `filtersDigest()` e no `anyActive()`. Muda o construtor no `ScannerQueryParser`, no `LoadtestTokens` e nos testes, e uma busca sozinha passa a contar como filtro ativo na métrica
X. Other (please specify)

[Answer]: A

## Q2. [Consulta] Que forma tem a condição da busca na consulta da lista?

A busca é aplicada na CTE de candidatos (`cand`), antes da ordem, do cursor e do limite, sobre a tabela `token` (`symbol varchar(32)`, `mint varchar(44)`, sem índice em `symbol`). O banco é o PostgreSQL 17. O termo só tem letras e dígitos ASCII e os sinais `$`, `.`, `_` e `-`, e o FR7.9 exige que `_` e os outros sinais casem só como eles mesmos.

A. `starts_with(lower(t.symbol), lower(:prefix))`, com `or t.mint = :mint` só quando o `TokenSearch` traz o mint e com a exclusão explícita do símbolo `unknown`. Sem `LIKE`, nenhum caractere do termo vira curinga, e não há escape a manter. O termo vai sempre como parâmetro ligado do `JdbcClient` (Recomendada: o FR7.9 fica garantido pela própria função, sem regra de escape para testar e esquecer; `lower` é exato para um termo só ASCII; com cerca de 400 tokens no beta, a meta do NFR5 cabe sem índice, e se não couber o NFR5.2 devolve a decisão ao fundador)
B. `t.symbol ilike :prefix || '%' escape '\'`, com o Java escapando `\`, `%` e `_` antes de ligar o parâmetro, mais o `or t.mint = :mint`
C. `lower(t.symbol) like lower(:prefix) || '%' escape '\'`, com o mesmo escape da opção B
X. Other (please specify)

[Answer]: A

## Q3. [Fronteira] Como cada tela entrega o seu h1 ao topo da moldura, sem quebrar "um h1 por tela"?

Hoje cada tela escreve o próprio h1 dentro do `main`. No web, a tela passa o `titleId` ao `AppShell` e escreve o h1 com `id`: `BotsShell` com foco no h1 ao abrir, `RealArea` e `ActivationScreen` com o selo REAL, e scanner, painel, conta e P&L. O detalhe do bot tem h1 dinâmico: "Bots PAPER" enquanto carrega e quando não encontra o bot (o `BotNotFound` é um h2), e o nome do bot depois. No admin, a rota monta o `AdminShell`, e o h1 fica dentro do componente da tela, inclusive os dinâmicos (detalhe do pedido e as telas do REAL). A entrada e "Acesso restrito" ficam fora da moldura. O achado R-02 pede essa regra escrita.

A. Por propriedade da moldura. No web, o `AppShell` ganha `title` e `titleTag` (o selo) e mantém o `titleId`. O `TopBar` desenha o único h1, com o `id` e o `data-testid` de hoje, e o `main` continua `aria-labelledby` nele. O foco no h1 ao abrir passa a ser uma opção da moldura, usada pelo `BotsShell`. No admin, cada tela passa a montar a própria moldura (`AdminShell title=…`), como o web já faz, e a rota só entrega a tela. Um título dinâmico é só um valor novo da propriedade: "Bots PAPER" enquanto carrega e no "não encontrado", e o nome do bot depois. A entrada, os termos, a privacidade e "Acesso restrito" não têm moldura com sessão e mantêm o h1 no conteúdo, abaixo do cabeçalho de marca. Um teste Jest por moldura confere um único h1 em cada estado (Recomendada: o h1 já sai na primeira renderização, inclusive no HTML do servidor, então os testes que buscam o h1 de cara e o foco ao abrir continuam funcionando; nenhuma tela consegue ficar sem h1 ou com dois, porque só a moldura desenha o h1)
B. Por contexto. A moldura tem um `PageTitleProvider`, a tela chama `usePageTitle(title, tag)` num efeito, e o topo desenha o h1 quando recebe o valor. A primeira renderização sai sem h1, e o foco ao abrir e o `aria-labelledby` dependem da ordem dos efeitos
C. Por portal. A tela continua escrevendo o h1 e o move com `createPortal` para um lugar no `header`. Só funciona depois de montar no navegador, então o HTML do servidor sai sem h1 no topo e a ordem no DOM muda
X. Other (please specify)

[Answer]: A

## Q4. [Responsivo] Abaixo de 1280 px, onde ficam "Enviar feedback", a carteira e "Sair" no topo?

O achado R-01: abaixo de 1280 px, o esboço do topo mostra só o botão de menu, o h1 com o selo e "Tema escuro". Já a ordem do Tab da `interaction-spec.md` cita os outros três controles no topo. Hoje o `header` do web é `sticky` e quebra em linhas (`flex-wrap`). O do admin quebra em linhas e só fica `sticky` a partir de 1280 px. Os specs clicam em `app-feedback-button` e `app-sign-out-button` e conferem o foco de volta no botão de feedback depois de fechar o diálogo.

A. Uma segunda linha no topo, nos dois apps. Na linha 1 ficam o botão de menu, o h1 e o selo, que passa para baixo do h1 quando não cabe. Na linha 2 ficam "Tema escuro", "Enviar feedback", a carteira abreviada e "Sair", que quebram de novo se for preciso. Cada controle continua existindo uma única vez no DOM, na mesma ordem do Tab da `interaction-spec.md`. O topo do web deixa de ser `sticky` abaixo de 1280 px, como o do admin. O spec de 360 px confere que a página não rola para o lado (Recomendada: nenhum controle duplicado nem `data-testid` repetido; o foco volta ao botão de feedback como hoje; os specs não mudam; sem `sticky`, o topo mais alto não ocupa a tela enquanto a pessoa rola)
B. Dentro do `Sheet` do menu, abaixo da navegação. O topo fica só com o botão de menu, o h1, o selo e "Tema escuro", e cada controle aparece em dois lugares (o topo a partir de 1280 px e o painel abaixo disso). O foco volta ao botão de feedback com o painel fechado
C. Num menu suspenso novo ("Conta", `DropdownMenu`) no topo, que o canvas não desenha
X. Other (please specify)

[Answer]: A

## Q5. [Dono] Onde ficam os textos novos, e como a varredura de termos proibidos garante que leu todos os catálogos?

Hoje o web tem o catálogo principal (`lib/i18n/messages.ts`, com as seções `login`, `scanner`, `pnl` e outras) e dez catálogos de feature (`features/*/messages.ts`, `*-messages.ts`). O admin tem três (`lib/i18n/messages.ts`, `features/real/messages.ts` e `features/legal/messages.ts`). O `prohibited-terms.test.ts` do web só lê o `messages` e os catálogos que importa, e já lê por caminho, com `fs`, os textos versionados de `apps/api/src/main/resources/terms`.

A. Os textos novos entram nos catálogos que já existem, na seção do dono: a busca, "Mais filtros", os estados da busca e "Criar bot PAPER com este token" em `messages.scanner`; o painel "Sobre o MemeTrade" em `messages.login`; os rótulos `aria-label="Paginação"` e `aria-label="Carteiras disponíveis"` nas seções `scanner` e `login`; os textos do admin no catálogo do admin. Nenhum catálogo novo é criado. Em cada app, a varredura lê uma lista fechada de catálogos. Um teste de guarda procura todo arquivo `*messages.ts` em `src/` e falha se algum estiver fora da lista. O teste do admin lê a mesma lista de termos do web por caminho (`apps/web/src/content/prohibited-terms.json`), como o teste do web já lê os termos da API. As funções de varredura (`prohibited-terms.ts`) são copiadas iguais no admin, com teste de paridade (Recomendada: uma lista de termos só, sem cópia para divergir; um catálogo novo no futuro não escapa da varredura sem ninguém notar; o padrão de cópia com paridade do kit continua o mesmo)
B. Um catálogo novo por feature para os textos novos (por exemplo, `features/scanner/messages.ts` e `features/auth/messages.ts`). A varredura descobre os catálogos sozinha por padrão de nome, sem lista fechada, e o admin guarda uma cópia do `prohibited-terms.json` com teste de paridade
X. Other (please specify)

[Answer]: A

## Q6. [Fronteira] Quais peças novas da moldura são copiadas iguais nos dois apps, com teste de paridade?

As molduras dos dois apps são diferentes por natureza. O web tem o selo do modo, o aviso de assinatura do REAL, o canal ao vivo e o menu com o REAL condicional. O admin tem a nota sem acesso a dado dos convidados, o aviso do kill switch e as abas do REAL. Mesmo assim, as pranchetas `WebTop`/`AdminTop` e `WebNav`/`AdminNav` desenham o mesmo título do topo e o mesmo item de menu com ícone. Hoje o `SiteFooter` existe nos dois apps com código diferente.

A. Só as peças de apresentação, sem dado nem regra de app, vão para `src/components/ui` dos dois apps, iguais e com paridade no `lib/theme/parity.test.ts`: o título do topo (`PageHeading`, que é o h1 com o espaço do selo) e o item de menu com ícone (`NavItem`, com ícone, texto, `aria-current` e um espaço opcional para o selo). A moldura (`AppShell`/`TopBar` e `AdminLayout`/`AdminShell`), os menus com os seus itens e o rodapé legal continuam um por app, cada um montando essas peças (Recomendada: o que a prancheta desenha igual fica igual por construção; o que cada app tem de próprio, como o REAL condicional no web e a nota e o kill switch no admin, não vaza para o outro; segue a prática de cópia com paridade)
B. Nenhuma peça nova compartilhada. Cada app escreve o próprio título do topo e o próprio item de menu, e a igualdade com a prancheta é conferida só na comparação lado a lado
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- **Busca no servidor:** o valor `TokenSearch` (prefixo do símbolo e, quando o termo for Base58 de 32 a 44 caracteres, o mint) fica na interface `MarketListingQuery`.
  - Entra como `Optional<TokenSearch>` no `ListingRequest` e no `ScannerQuery`, à parte do `Filters`.
  - O `filtersDigest()` só ganha `|search=` quando há busca.
  - O `Filters`, o `anyActive()`, a métrica e o `LoadtestTokens` não mudam.
- **Consulta:** `starts_with(lower(symbol), lower(:prefix))` com `or mint = :mint` só quando há mint, e a exclusão explícita do símbolo `unknown`. O termo é sempre parâmetro ligado, sem `LIKE` e sem índice.
- **h1 no topo:** vai por propriedade da moldura (`title`, `titleTag`).
  - Só a moldura desenha o único h1, com o `id` e o `data-testid` de hoje, e o `main` fica com `aria-labelledby`.
  - O foco ao abrir vira uma opção da moldura.
  - No admin, cada tela monta a própria moldura.
  - Os títulos dinâmicos são valores da propriedade.
  - As páginas sem moldura com sessão mantêm o h1 no conteúdo.
  - Um teste Jest confere um único h1 em cada estado.
- **Topo abaixo de 1280 px:** ganha uma segunda linha com "Tema escuro", "Enviar feedback", a carteira abreviada e "Sair".
  - Cada controle aparece uma vez só no DOM, na ordem do Tab.
  - O topo do web deixa de ser `sticky` abaixo de 1280 px.
  - O spec de 360 px confere que não há rolagem lateral.
- **Textos:**
  - os textos novos entram nos catálogos que já existem, na seção do dono, inclusive os dois `aria-label` soltos;
  - a varredura de cada app lê uma lista fechada de catálogos, e um teste de guarda falha se algum `*messages.ts` ficar de fora;
  - o admin lê o `prohibited-terms.json` do web pelo caminho, e as funções de varredura são copiadas iguais, com paridade.
- **Peças compartilhadas:** só `PageHeading` e `NavItem` vão para `src/components/ui` dos dois apps, iguais e com paridade. A moldura, os menus e o rodapé continuam um por app.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
