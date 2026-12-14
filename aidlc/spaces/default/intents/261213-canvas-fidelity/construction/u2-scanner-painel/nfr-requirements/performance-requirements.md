# Requisitos de desempenho e qualidade — U2 `u2-scanner-painel`

Base: `nfr-requirements-questions.md` desta pasta (Q1, Q2 e Q4 com A; Q3 com B, decisão do fundador) [Q1] [Q2] [Q4], `inception/requirements-analysis/requirements.md` (NFR1 a NFR5, NFR7, NFR9 a NFR11 e NFR13), `construction/u2-scanner-painel/functional-design/rules.md` (BR1.3 a BR1.6, BR1.10, BR5.8, BR6.1 a BR6.7, BR7.1 a BR7.3), `functional-spec.md` (F1, F4, F5), `inception/contract-design/contract-summary.md` (C1, C2), `team.md` (Testing Posture: "Portão de carga da busca de token", "Troca de visual que segue um canvas aprovado") e `project.md` (GC e heap nos relatórios de carga; testes de lista fechada antes do push) [desc] [scope].

A U2 é a única Unit do intent que muda o servidor: a busca entra na rota da lista do scanner, uma leitura pesada, e por isso aciona o portão de carga da publicação (`team.md`, "Desempenho"). As metas abaixo são de servidor (medidas no cenário `charts`), de leitura do painel, de carga da página e da suíte de provas. Cada requisito herda o ID do NFR da concepção; os IDs que `requirements.md` já define (NFR1.1, NFR1.3, NFR5.1, NFR5.2) são reaproveitados.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1], [Q2] e [Q4]: as perguntas de `nfr-requirements-questions.md`, nesta pasta.

## Lista com busca e leitura do painel no servidor (NFR5)

As metas valem para o cenário `charts` de `scripts/load/` com 20 pessoas ao mesmo tempo, no perfil `loadtest` (limite do grupo `scanner` alto, para nenhum 429 vir do limitador), sobre as sementes que o cenário roda antes da medida: os 100 tokens sintéticos `CHRT` (`chartsSamplesSql`, que entram na lista pela semente da busca do NFR5.6), os 5 000 tokens `PRCE` (`chartsPriceSeedSql`) e os tokens das fontes simuladas, ou seja, mais de 5 100 tokens na lista, bem acima dos cerca de 400 esperados no beta. Correção da revisão 1 do desenho NFR (R-01): o texto anterior citava só os 100 `CHRT`, mas os dois seeds rodam antes da medida (`load-test.mjs`), e os `CHRT` nem estavam na lista, porque não tinham linha em `market_observation`. O p95 é medido pelo cliente, por posto mais próximo, como nas rotas de hoje do cenário.

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR5.3 | O p95 da lista com busca, o p95 da lista sem busca e o p95 da leitura do painel (`GET /api/v1/scanner/tokens?limit=4`, sem filtro nem busca) ficam, cada um, em até 1 s, só com respostas 200; qualquer um acima de 1 s deixa o run vermelho e o relatório diz qual (BR7.2). | portões novos em `scripts/load/charts.mjs` e casos no `load-test-charts.test.mjs` (os três p95 separados) |
| NFR5.4 | O pico de memória de cada contêiner (`api` e `worker`) fica abaixo de 900 MB durante o run (BR7.2). | portão de memória de hoje do `charts.mjs` |
| NFR5.5 | A mistura da lista é, pelo contador `n` de leituras da lista de cada pessoa (começando em 0, uma a cada 15 s): `n mod 4` igual a 0 ou 2 sem busca (a leitura de hoje, sem mudança), 1 com prefixo e 3 com mint. Nas leituras com busca, `minLiquidity` alterna dentro de cada tipo pela paridade de `floor(n / 4)`: par sem `minLiquidity`, ímpar com. Assim o prefixo sai sem o filtro em `n` = 1, 9, … e com ele em `n` = 5, 13, …, e o mint sai sem o filtro em `n` = 3, 11, … e com ele em `n` = 7, 15, … (tabela abaixo). O relatório traz quantas leituras medidas (depois do aquecimento) caíram em cada um dos quatro cruzamentos (prefixo sem e com `minLiquidity`, mint sem e com), e um cruzamento sem nenhuma leitura medida deixa o run vermelho. Cada pessoa lê também a lista do painel a cada 60 s. No grupo `scanner`, cada pessoa passa de 11 para 12 leituras por minuto (BR7.1). Correção da revisão 1 (R-01): a regra anterior, pela paridade de `floor(n / 2)`, dava prefixo sempre sem e mint sempre com `minLiquidity`. | casos do `load-test-charts.test.mjs`: a mistura por `n` (a tabela de 0 a 15), um caso que confere os quatro cruzamentos (`n` = 1, 5, 3 e 7 dão, nessa ordem, prefixo sem, prefixo com, mint sem e mint com `minLiquidity`), a leitura do painel a cada 60 s e o run vermelho com um cruzamento sem leitura medida |
| NFR5.6 | Os termos são tirados da primeira página lida antes da medida: o prefixo são os 2 primeiros caracteres do primeiro símbolo conhecido, com 2 caracteres ou mais e no formato; o mint é o da primeira linha com mint Base58 de 32 a 44 caracteres; sem linha que sirva, `CH` e `chartsMint(0)`. Além disso, cada pessoa lê dois prefixos fixos antes do termo tirado: a 1ª e a 2ª leituras com prefixo medidas (depois do aquecimento) usam `CH`, a 3ª e a 4ª usam `PR`, e as seguintes o termo tirado; cada prefixo fixo sai uma vez sem e uma vez com `minLiquidity`. `CH` é o prefixo de controle: casa os 100 `CHRT`, que o cenário põe na lista com uma semente de `market_observation` só de preço (sem liquidez, para exercitar o caminho `unknowns`). `PR` é o pior caso da busca: casa os 5 000 `PRCE`, quase todo o universo. O pior caso de custo da rota continua sendo a lista sem busca sobre todo o universo (NFR5.3). Antes da medida, uma sonda lê o total casado (`total + excludedByUnknown + pendingNewTokens`) da lista sem busca, de `CH` e de `PR`; universo abaixo de 5 100, `CH` abaixo de 100 (inclusive 0) ou `PR` abaixo de 5 000 é **medida inválida** e deixa o run vermelho, sem tráfego, assim como o menor total casado de `CH` ou de `PR` abaixo desses pisos numa leitura medida. O relatório registra o universo do run, os termos tirados com o total que casaram, e dá o p95 das leituras com `CH` e o das com `PR` à parte; cada um também fica em até 1 s, e passar disso, ou nenhuma leitura medida de um deles, deixa o run vermelho. As leituras com `CH` e `PR` entram também no p95 da lista com busca do NFR5.3 (BR7.1). Correção da revisão 1 (R-04) e da revisão 1 do desenho NFR (R-01): a versão anterior chamava `CH` de pior caso e não conferia que ele casasse alguma linha. | casos do `load-test-charts.test.mjs` (símbolo válido, `unknown`, com 1 caractere e sem linha que sirva; a semente dos `CHRT` em `market_observation` só com `PRICE`; a ordem `CH`, `CH`, `PR`, `PR` e depois o termo tirado; os p95 de `CH` e de `PR` à parte; a medida inválida com universo, `CH` ou `PR` abaixo do piso, inclusive `CH` com 0; o run vermelho sem leitura de `CH` ou de `PR` ou com p95 acima de 1 s) e o relatório do run |
| NFR5.7 | A busca não acrescenta consulta ao banco por pedido: o filtro entra na CTE de candidatos do `JdbcMarketListingQuery`, antes da ordem, do cursor e do limite, com `starts_with` e parâmetros ligados do `JdbcClient`; os contadores e a página saem das mesmas consultas de hoje (BR1.3 a BR1.6; C2). | revisão do código do `JdbcMarketListingQuery` e testes de integração com resultado conhecido |
| NFR5.1 | O código do cenário fica em `scripts/load/`, no `charts.mjs`, com o `load-test-charts.test.mjs` (`node:test`). Nenhum job do `ci.yml` roda hoje os testes de `scripts/load/`; por isso o teste roda com `node --test scripts/load/load-test-charts.test.mjs` antes do push, e o resultado entra no resumo da Unit. O texto pronto da U2 acrescenta `charts` às opções do `load-test.yml` e traz também, como proposta, um passo do `ci.yml` que rode `node --test scripts/load/`; os dois são aplicados pelo fundador [Q4] (BR7.3). **Desvio registrado (revisão 1, R-03):** este requisito relaxa o NFR5.1 de `requirements.md` e a BR7.3 do desenho funcional, que pedem o teste "verde na CI", por decisão da Q4 (A). Até o fundador aplicar o passo proposto no `ci.yml`, o `node --test` antes do push vale só como prova local, registrada no resumo da Unit, e não como prova da CI; a CI só passa a provar o teste quando o passo existir. | `node --test` antes do push, registrado no resumo da Unit, e o texto pronto no resumo |
| NFR5.2 | A U2 não cria índice, tabela nem migração. Se uma meta do NFR5.3 ou do NFR5.4 não passar, nenhum índice entra: a decisão volta ao fundador com os números medidos (BR1.10). | contagem de changesets dos `Migration00xxIT` sem mudança e o resumo da Unit |

### Mistura da lista por `n` (NFR5.5)

| `n` | `n mod 4` | Tipo da leitura | `floor(n / 4)` | `minLiquidity` |
|---|---|---|---|---|
| 0 | 0 | sem busca | 0 | não (leitura de hoje) |
| 1 | 1 | prefixo | 0 | não |
| 2 | 2 | sem busca | 0 | não (leitura de hoje) |
| 3 | 3 | mint | 0 | não |
| 4 | 0 | sem busca | 1 | não (leitura de hoje) |
| 5 | 1 | prefixo | 1 | sim |
| 6 | 2 | sem busca | 1 | não (leitura de hoje) |
| 7 | 3 | mint | 1 | sim |
| 8 | 0 | sem busca | 2 | não (leitura de hoje) |
| 9 | 1 | prefixo | 2 | não |
| 10 | 2 | sem busca | 2 | não (leitura de hoje) |
| 11 | 3 | mint | 2 | não |
| 12 | 0 | sem busca | 3 | não (leitura de hoje) |
| 13 | 1 | prefixo | 3 | sim |
| 14 | 2 | sem busca | 3 | não (leitura de hoje) |
| 15 | 3 | mint | 3 | sim |

A partir de `n` = 16 a tabela se repete. Com o run de 600 s do cenário (`DURATION_S` padrão de `load-test.mjs`) e uma leitura a cada 15 s, cada pessoa faz cerca de 40 leituras da lista, então os quatro cruzamentos aparecem várias vezes depois do aquecimento. Duração mínima (revisão 1 do desenho NFR, R-04): `DURATION_S` e `CHARTS_WARMUP_S` são variáveis de ambiente, e os quatro cruzamentos com as quatro leituras de prefixo fixo do NFR5.6 precisam de 16 leituras da lista medidas por pessoa (240 s); com uma leitura de folga, o cenário recusa, antes de qualquer semente e com mensagem clara, um `DURATION_S` abaixo de 270 s (a janela medida, depois do aquecimento), em vez de reprovar um cruzamento por falta de tempo; o caso entra no `load-test-charts.test.mjs`.

## Portão da publicação (NFR7)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR7.1 | A publicação na AWS, fora deste intent, exige `ci` e `security` verdes no SHA, a aprovação do fundador e um run verde do cenário `charts` com a busca e a leitura do painel no mesmo SHA (`team.md`, "Fidelidade ao canvas e publicação"). | run do `load-test` no SHA final |
| NFR7.2 | O intent não implanta nada e o AI-DLC não muda nenhum arquivo de `.github/workflows/`; o fundador põe `charts` nas opções do `load-test.yml` a partir do texto pronto do NFR5.1. | diff da U2 sem arquivo de `.github/workflows/` |

## Carga da página (NFR13)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR13.1 | A U2 não acrescenta arquivo de fonte nem pacote: o teto de 107 520 bytes de fontes por app (NFR13.1 da U1) continua, e o JavaScript da tela do scanner e do painel cresce só pelo código da própria Unit, sem teto numérico novo [Q1]. O detalhe fixo não faz nenhuma chamada sem token escolhido, e o painel faz uma leitura da lista por abertura no caso normal (BR4.1, BR5.8). | `font-guard.test.ts` e `real-lint.test.ts` sem mudança; testes Jest do detalhe sem token e do painel |

## Suíte de provas (NFR1, NFR3, NFR4)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR1.1 | Os casos do `verify.sh` contados com `playwright test --list` ficam em 111 ou mais (a referência de 110 do `0367a99` mais o caso do `canvas-fidelity-slice` da U1), e nenhum caso é apagado nem sai do `verify.sh` (BR6.1). | contagem no resumo da Unit |
| NFR1.4 | Cada ajuste da tabela "Casos afetados (BR6.1)" de `rules.md` (u4-discovery, smoke da U1 do MVP, fatia, zz-pnl-chart, `AssessmentPanel.test.tsx`, `ScannerScreen.test.tsx`, `DashboardScreen.test.tsx`, `dashboard-state.test.ts` e `origin.test.ts`) confere o mesmo comportamento pelo texto ou lugar novo e entra no resumo da Unit; os `data-testid`, `data-status`, `data-state`, `id` e a estrutura continuam, e os únicos papéis que mudam são o `dialog` do detalhe, que vira `complementary`, e o botão `assessment-close`, que sai (BR6.1; Q1 do desenho funcional). | revisão do diff e resumo da Unit |
| NFR1.3 | Antes do push, rodam os testes de lista fechada que o parâmetro `search` alcança (`U7ContractsTest`, `RouteRegistryTest`, `GuestOpenApiContractTest`, `check:api` do `apps/web`) e os testes de paridade entre os apps (`lib/theme/parity.test.ts`) (BR6.5; `project.md`, 2026-12-13). | Maven e Jest locais antes do push e a CI |
| NFR3.1 | O spec da fatia ganha, só de leitura, a busca de um começo de símbolo da primeira página, o estado sem resultado com "Limpar busca" e o `href` do link "Criar bot PAPER com este token", sem criar bot e sem outra entrada da conta do smoke (limite de 10 entradas por minuto por IP) (BR6.2). | spec `canvas-fidelity-slice` verde nos jobs `smoke` e `e2e` |
| NFR3.2 | A prova do ponto de controle da U2 é o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto; o `verify-checkpoint.sh` só espera e confere esse run e não roda o `verify.sh` na máquina local. | run do `ci` do commit no GitHub Actions |
| NFR4.3 | A suíte `apps/web/e2e-captures/` ganha a captura do detalhe do token, que escolhe a primeira linha e espera `assessment-detail` antes da foto; o run nos dois temas acontece uma vez só, no fim do intent, depois da U5 (BR6.3; `project.md`, 2026-12-14). | `captures.spec.ts` no diff; o run do fim do intent |

## Qualidade conferida na CI (NFR2, NFR9, NFR10, NFR11)

| ID | Requisito | Como é conferido |
|---|---|---|
| NFR2.1 | O Jest do `apps/web` fica com pelo menos 80% de linhas, contando o detalhe fixo, o formulário com a busca e o cartão "Do scanner"; o JaCoCo da API fica com pelo menos 80%, contando o parser, o `TokenSearch` e a consulta com a busca; o `apps/admin` não muda nesta Unit (AC1.6.5). | `coverageThreshold` do Jest e o piso do JaCoCo na CI |
| NFR9.1 | Os estados novos (campo de busca, erro do campo, "Mais filtros", sem resultado com "Limpar busca", detalhe vazio, linha escolhida, cartão "Do scanner") usam só as cores do tema e os componentes do kit; o teste de contraste das duas paletas continua verde, sem par novo (BR6.7). | teste de contraste do `apps/web` |
| NFR10.4 | Pelo teclado: "Buscar token" tem rótulo visível e ajuda por `aria-describedby`; o erro do campo leva `aria-invalid`; "Mais filtros" é um botão nativo com `aria-expanded` e `aria-controls`, e o bloco é um `fieldset` com `legend`; a carga da lista é anunciada por `aria-live="polite"`; escolher uma linha não move o foco; Esc limpa a escolha e devolve o foco ao botão da linha; o foco do painel vai ao h2 "Simulado · PAPER" (BR2.1, BR2.5, BR3.2, BR4.3, BR4.7, BR5.7, BR6.7). | testes Jest do formulário, do detalhe, da tela e do painel; `u4-discovery` |
| NFR10.5 | O laço de até 30 Tabs do `keyboard.spec.ts` continua chegando a `scanner-price-*` com o campo "Buscar token" antes dos filtros; a geração de código confere a margem do laço e lista no resumo o número medido (BR2.1; tabela "Casos afetados"). | `keyboard.spec.ts` verde e resumo da Unit |
| NFR11.1 | Em 320 e 360 px a página do scanner e a do painel não rolam para o lado, nos dois temas: a tabela de tokens e a de bots rolam dentro do `TableScroll`, e o detalhe fica embaixo da tabela, sem `sticky` (BR3.6, BR5.7). | specs de largura de 320 e 360 px |

## Assumptions & Open Questions

None.
