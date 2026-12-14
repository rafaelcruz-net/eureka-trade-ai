# Especificação funcional — U2 `u2-scanner-painel`

Histórias desta Unit (`inception/user-stories/stories.md`): US2.1, US2.2, US2.3, US2.4 e US2.5, mais a US1.6, que a U1 criou e que esta Unit aplica à parte B2 [desc].

Base: `functional-design-questions.md` (Q1 a Q3, Q5 e Q6 com A; Q4 e Q7 com A por decisão do fundador; Q1 e Q3 com a premissa corrigida na revisão 1) [Q1] [Q2] [Q3] [Q4] [Q5] [Q6] [Q7], `entities.md` e `rules.md` desta pasta, `inception/requirements-analysis/requirements.md` (FR7 a FR11; NFR5 a NFR8), `inception/units-generation/unit-of-work.md` (U2), `inception/domain-design/components.md` (`ScannerListing`, `MarketListing`, `WebScannerScreen`, `WebDashboardScreen`, `ScannerLoadScenario`, `CapturesSuite`), `inception/contract-design/contract-summary.md` (C1, C2, C6), `inception/delivery-planning/bolt-plan.md` (B2) e `inception/refined-mockups/interaction-spec.md` [scope].

Esta especificação é a fonte dos fluxos e das transições de estado. O diagrama de entidades é derivado de `entities.md`, e o resumo das regras é derivado de `rules.md`; os dois arquivos YAML são a fonte.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q7]: as perguntas de `functional-design-questions.md`, nesta pasta.
- Decisões levadas dos requisitos não funcionais desta Unit: a Q3 dos NFR (B, decisão do fundador de 2026-12-14, "Tirar search da URL") muda F2; a revisão 1 dos NFR (R-01, R-04) muda F5.

## Fluxos

### F1 — Pedido da lista com busca, no servidor (US2.1; BR1.1 a BR1.10)

1. `GET /api/v1/scanner/tokens?search=<termo>&…` chega com o token de acesso; o tenant vem do contexto de autenticação, e um `tenantId` na query é ignorado (BR1.8).
2. O `ScannerQueryParser` confere a lista fechada `ACCEPTED`, agora com `search`. Um parâmetro repetido entra na lista de campos inválidos (BR1.2).
3. O parser apara o termo. Vazio, com mais de 44 caracteres ou com caractere fora de `^[A-Za-z0-9$._-]+$` → `search` entra na lista de campos inválidos. Com algum campo inválido, a resposta é `400 VALIDATION_FAILED` no `ProblemDetail` de hoje, com todos os campos (BR1.2).
4. Termo válido → `TokenSearch(symbolPrefix = termo aparado, mint = termo quando ele inteiro é Base58 com 32 a 44 caracteres)` (BR1.4).
5. O `ScannerQuery` leva o `TokenSearch`. Com cursor, o `ScannerCursor` confere que o `filtersDigest` do cursor é igual ao do pedido; o digest com busca acrescenta `|search=<prefixo em minúsculas>|mint=<mint ou vazio>`. Um cursor de outra busca, ou sem busca, é recusado como hoje (BR1.6).
6. O `ScannerService` monta o `ListingRequest` com `search` e chama `MarketListingQuery.list`.
7. O `JdbcMarketListingQuery` acrescenta à CTE de candidatos `((starts_with(lower(t.symbol), lower(:searchPrefix)) and lower(t.symbol) <> 'unknown') or t.mint = :searchMint)`; sem mint, só a primeira metade. Tudo com parâmetros ligados (BR1.3 a BR1.5).
8. Os filtros, a classificação `fails` e `unknowns`, os contadores, a ordem, o cursor e o limite seguem sem mudança sobre os candidatos que casam (BR1.6, BR1.7).
9. A resposta é a `ScannerPage` de hoje. O limite de 60 leituras por pessoa em 60 s do grupo `scanner` (lista, tendência e série de preço) não muda (BR1.10).

### F2 — Buscar na tela do scanner (US2.1, US2.3; BR2.1 a BR2.7, BR3.2)

1. A tela abre com o formulário: "Buscar token" (ajuda "Símbolo ou endereço"), "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" e "Aplicar". O bloco "Mais filtros" começa aberto só quando um dos seus 6 campos tem valor no endereço.
2. A pessoa digita: nada é pedido.
3. A pessoa clica em "Aplicar" ou aperta Enter:
   1. o app apara o termo e valida os campos (os de hoje mais a busca);
   2. com erro → a mensagem do catálogo aparece abaixo do campo, `aria-invalid`, nada é enviado e o foco fica onde estava;
   3. sem erro → o termo aparado vai ao estado da tela (nunca ao endereço da página nem ao histórico, BR2.4); o endereço passa a ter só os demais filtros com valor, a ordem e o sentido, como hoje; o cursor é descartado e sai uma leitura da lista, com `search` só quando o termo aparado não é vazio.
4. Durante a carga: a região da tabela mantém o lugar e mostra "Carregando a lista…" (`aria-live="polite"`); o detalhe continua com o último token.
5. Resposta com tokens → a tabela com as 7 colunas e a nota sobre "desconhecido".
6. Resposta vazia com busca → "Nenhum token encontrado para "<termo>"." e "Limpar busca", com o mesmo texto para começo de símbolo e para mint; o detalhe mostra "Escolha um token na lista.".
7. "Limpar busca" → o campo fica vazio, o termo sai do estado da tela, sai uma leitura sem busca e o foco volta ao campo "Buscar token".
8. Resposta 400 com `search` na lista de campos → o erro de formato do catálogo abaixo do campo, sem repetir o pedido; 429 → espera o `Retry-After`, como hoje; 503 → o estado de fonte indisponível de hoje.
9. "Próxima página" → leva o mesmo `search` do estado e o cursor da resposta.
10. Recarregar a página ou abri-la por um link → a busca se perde: o campo começa vazio e a lista vem sem busca, com os filtros do endereço. Um `search` que chegue no endereço (link antigo ou digitado) é ignorado e sai no `router.replace` seguinte (BR2.4). É o desvio do FR7.5 e da AC2.1.4 decidido pelo fundador na Q3 dos NFR: o termo nunca fica no endereço, no histórico nem num link compartilhado; o pedido à API continua com `?search=` (C1).

### F3 — Detalhe do token e o link para o assistente (US2.2, US2.3; BR4.1 a BR4.7)

1. Sem token escolhido, o `aside` do detalhe (papel `complementary`, logo depois da tabela no DOM) mostra só "Escolha um token na lista." e não chama nada.
2. A pessoa escolhe uma linha (clique ou Enter): a linha fica com `aria-selected="true"` e o fundo de linha escolhida, o detalhe mostra o token e sai a chamada da avaliação, como hoje; o foco e a rolagem não mudam.
3. O detalhe mostra:
   - o h2 com o símbolo (`id="assessment-title"`) e a linha "fonte · horário";
   - o preço e a variação de 24 h;
   - o seletor do gráfico (1h, 4h e 1D, com `aria-pressed`);
   - Liquidez, Volume 24h, Holders, Idade e Risco, cada um com `data-status`;
   - o bloco do Indicador de hoje, sem mudança ("Indicador em validação", score ou motivo da indisponibilidade com NO_TRADE, decisão, versão, cobertura, horário e fatores, com os mesmos `data-testid`);
   - o link "Criar bot PAPER com este token".
4. Esc, com um token escolhido e o foco fora de campo de texto e de diálogo → a escolha é limpa, o detalhe volta a "Escolha um token na lista." sem nenhum campo, a linha perde `aria-selected` e o foco volta ao botão dela (BR4.7).
5. A pessoa ativa o link → `/bots/new?chain=<chain>&mint=<mint>`.
6. Sem sessão ou com sessão expirada → a entrada recebe a origem `/bots/new?chain=…&mint=…`. Depois do login, o `safeOrigin` devolve a pessoa a esse endereço porque, pela Q7 (decisão do fundador), o caminho exato `/bots/new` entra em `GUEST_ROUTES`; as demais conferências do `safeOrigin` não mudam, e `/bots/new/<botId>` continua indo ao painel (BR4.5).
7. `BotCreate`: Simulado marcado, nome e estratégia. Sair daqui não cria nada. "Criar rascunho" → `/bots/new/<botId>?chain=…&mint=…`.
8. O assistente começa em "Escolher tokens" com o token uma vez só na seleção. A etapa 2 mostra "desconhecido" onde faltar dado. Os rascunhos que já existem não mudam.

### F4 — Painel (US2.4; BR5.1 a BR5.7)

1. A moldura desenha o h1 "Painel"; o foco vai ao h2 do primeiro cartão, "Simulado · PAPER".
2. O conteúdo aparece nesta ordem:
   1. aviso "Fonte simulada ativa. Os dados de mercado não são reais." (com a fonte simulada) e os avisos de dados desatualizados de hoje;
   2. os cartões "Simulado · PAPER" (US$) e "Real · carteira do bot" (SOL), cada um com o resultado "desde o início" do próprio modo, os bots ativos do modo e a frase de rodapé da prancheta. Nada soma os dois;
   3. o gráfico do P&L PAPER, aberto em 7D, ao lado do cartão "Do scanner" (os 4 primeiros tokens da lista na ordem padrão, com símbolo, fonte, preço e variação de 24 h, tudo da mesma resposta; um campo ausente mostra "desconhecido" sem derrubar o cartão; sem leitura da tendência);
   4. "Seus bots": tabela com Nome, Modo, Estado, P&L e Última ordem, e o link "Novo bot". A coluna "Ações" com "Pausar" nos bots ativos e a linha de contagem abaixo da tabela ficam (Q4, desvio nº 22).
3. Abaixo de 1280 px tudo fica em uma coluna; em 360 px a tabela de bots rola dentro do `TableScroll`.
4. O canal ao vivo de hoje continua atualizando estado, P&L e última ordem sem recarregar; ele não atualiza o cartão "Do scanner".
5. Leituras (BR5.8): na abertura autenticada, junto com bots e reconciliação, sai uma única leitura `GET /api/v1/scanner/tokens?limit=4` para o cartão, sem repetição periódica. Se nenhum `data.status` chega em 5 s, o fallback das fontes usa essa mesma resposta (200 → fontes da página; 503 `SOURCE_UNAVAILABLE` → fontes do erro); só quando a leitura do cartão falha por outro motivo, ou ainda está em voo aos 5 s, o fallback lê `limit=1` na hora, como hoje; o aviso das fontes continua saindo em 5 s no total (correção da revisão 1 do desenho NFR, R-05). A leitura conta no grupo `scanner` do limitador (60 por pessoa em 60 s); um 429 mostra o `CardError` do cartão, com "Tentar de novo", e o resto do painel continua.

### F5 — Cenário de carga com a busca (US2.5; BR7.1 a BR7.3)

1. O cenário `charts` sobe as 20 pessoas e lê a primeira página da lista de uma delas, para tirar os termos: os 2 primeiros caracteres do símbolo da primeira linha com símbolo conhecido, de 2 caracteres ou mais e no formato, e o mint da primeira linha com mint Base58 de 32 a 44 caracteres. Sem linha que sirva (símbolo `unknown` ou com menos de 2 caracteres), o prefixo é `CH` e o mint é `chartsMint(0)`, os dois semeados. Antes disso o cenário roda as sementes: os 100 `CHRT` (agora também com uma observação de preço recente em `market_observation`, sem liquidez, para entrarem na lista), os 5 000 `PRCE` e, com os tokens das fontes simuladas, um universo de mais de 5 100 tokens, não os cerca de 400 do beta. Uma sonda lê o total casado (`total + excludedByUnknown + pendingNewTokens`) da lista sem busca, de `CH` e de `PR`; universo abaixo de 5 100, `CH` abaixo de 100 ou `PR` abaixo de 5 000 é medida inválida e deixa o run vermelho sem tráfego. Um `DURATION_S` abaixo de 270 s é recusado antes das sementes, com mensagem clara. Correção da revisão 1 do desenho NFR (R-01, R-04): a versão anterior dizia que `CH` casando todos os `CHRT` era o pior caso; os `CHRT` nem estavam na lista, e o pior caso de custo é a lista sem busca sobre todo o universo (o da busca, um prefixo largo).
2. Cada pessoa lê a lista a cada 15 s, alternando metade sem busca, um quarto com prefixo e um quarto com mint (pelo contador `n`: `n mod 4` igual a 0 ou 2 sem busca, 1 prefixo, 3 mint). Metade das leituras com busca leva também `minLiquidity`, alternando dentro de cada tipo pela paridade de `floor(n / 4)` (par sem, ímpar com): prefixo sem em `n` = 1, 9, … e com em `n` = 5, 13, …; mint sem em `n` = 3, 11, … e com em `n` = 7, 15, … (tabela de 0 a 15 no NFR5.5). O relatório conta as leituras medidas de cada um dos quatro cruzamentos, e um cruzamento sem leitura medida deixa o run vermelho. A 1ª e a 2ª leituras com prefixo medidas de cada pessoa usam o prefixo de controle `CH` (os 100 `CHRT`), a 3ª e a 4ª o prefixo largo `PR` (os 5 000 `PRCE`, o pior caso da busca), e as seguintes o termo tirado no passo 1; cada prefixo fixo sai uma vez sem e uma vez com `minLiquidity`. Cada pessoa lê também a lista do painel (`limit=4`, sem filtro) a cada 60 s. As demais leituras do cenário (série do P&L, tendência e série de preço) seguem iguais; no grupo `scanner`, cada pessoa passa de 11 para 12 leituras por minuto.
3. No fim, o relatório traz o universo do run, o p95 da lista com busca, o da lista sem busca e o da leitura do painel (meta de até 1 s cada), os p95 das leituras com `CH` e com `PR` à parte (também até 1 s) com o menor total casado de cada um, as contagens dos quatro cruzamentos, o pico de memória de cada contêiner (abaixo de 900 MB) e as pausas do GC e o heap, sem portão.
4. Uma meta não cumprida deixa o run vermelho. Na busca, isso leva a decisão ao fundador com os números, sem índice.

## Estados

### Lista do scanner

```mermaid
stateDiagram-v2
    [*] --> Carregando: abrir a tela
    Carregando --> ComTokens: 200 com tokens
    Carregando --> SemResultadoBusca: 200 vazio com busca
    Carregando --> VaziaSemBusca: 200 vazio sem busca
    Carregando --> ErroCampo: 400 com search
    Carregando --> Erro: 429, 503 ou rede
    ComTokens --> Carregando: Aplicar ou Enter, ou página seguinte
    SemResultadoBusca --> Carregando: Limpar busca ou Aplicar
    VaziaSemBusca --> Carregando: Aplicar
    ErroCampo --> Carregando: Aplicar com termo válido
    Erro --> Carregando: Tentar de novo
```

Texto: a lista começa carregando. Ela vai a "com tokens", "sem resultado da busca", "vazia sem busca" (os textos de vazio de hoje), "erro do campo" (400) ou "erro" (os estados de hoje). Todo envio válido volta a "carregando". O erro de validação no app não sai do estado atual, porque nenhum pedido é enviado.

### Detalhe do token

```mermaid
stateDiagram-v2
    [*] --> SemEscolha
    SemEscolha --> Escolhido: escolher linha
    Escolhido --> Escolhido: escolher outra linha
    Escolhido --> Escolhido: lista carregando (mantém o último)
    Escolhido --> SemEscolha: busca sem resultado
    Escolhido --> SemEscolha: Esc
```

Texto: o detalhe começa sem escolha. Escolher uma linha o leva a "escolhido", e outra linha só troca o token. Durante a carga ele mantém o último token. Uma busca sem resultado ou o Esc o devolvem a "sem escolha"; com o Esc, o foco volta à linha que estava escolhida.

### Bloco "Mais filtros"

Fechado (`aria-expanded="false"`, bloco `hidden`) ↔ aberto (`aria-expanded="true"`), pelo botão. O estado inicial é aberto quando algum dos 6 campos tem valor no endereço (a busca não está no endereço e não conta).

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
    SearchTerm ||--o| TokenSearch : "valido gera"
    TokenSearch |o--|| ListingRequest : "search"
    ScannerQuery ||--|| ListingRequest : "monta"
    ScannerQuery ||--o| TokenSearch : "search"
    ScannerFormState ||--o| SearchTerm : "envia"
    ScannerFormState ||--|| TokenSelection : "tela"
    DashboardScannerTokens }o--|| ListingRequest : "limit 4, sem busca, sem tendencia"
    LoadSearchMix ||--o{ SearchTerm : "gera"
```

Texto: um `SearchTerm` válido gera um `TokenSearch`, que vai no `ScannerQuery` e no `ListingRequest`. O formulário (`ScannerFormState`) envia o termo, e a tela guarda a `TokenSelection`. O cartão "Do scanner" usa um `ListingRequest` com `limit=4` e sem busca, e tira preço e variação da própria resposta, sem a tendência. O cenário de carga gera termos e a leitura do painel com o `LoadSearchMix`.

## Resumo das regras (derivado de `rules.md`)

| Regra | Em uma linha |
|---|---|
| BR1.1 a BR1.10 | `search` opcional, aparado e validado no servidor; prefixo sem caixa e sem o símbolo `unknown`, ou mint exato; literais; dentro dos candidatos e do cursor; `unknown` nunca vira achado; tenant do contexto; contrato e listas fechadas juntos; sem índice e com o limite de hoje |
| BR2.1 a BR2.7 | campo nativo com ajuda "Símbolo ou endereço"; envio só em "Aplicar" ou Enter; vazio não envia; erro junto do campo; busca só no estado da tela, fora do endereço e do histórico (Q3 dos NFR, desvio do FR7.5); carga no lugar; sem resultado com "Limpar busca"; 400, 429 e 503 |
| BR3.1 a BR3.6 | 7 colunas sob o h2 "Tokens"; "Mais filtros" nativo; 5 ordens; campos nativos com os `data-testid` de hoje; "desconhecido" com `data-status`; 360 px |
| BR4.1 a BR4.7 | detalhe `aside` sempre presente, sem chamada sem token; campos com `data-status` e o Indicador de hoje; seletor 1h, 4h e 1D; linha escolhida sem mover o foco; link para `/bots/new?chain=&mint=`; origem com query e `/bots/new` em `GUEST_ROUTES` (Q7); assistente novo sem criar nada antes de "Criar rascunho"; Esc limpa a escolha e devolve o foco à linha |
| BR5.1 a BR5.8 | aviso da fonte simulada; cartões por modo sem soma; "Do scanner" com preço e variação da própria linha; "Seus bots" com "Pausar" e contagem (Q4, desvio nº 22); 7D; grade e foco; leitura incondicional com `limit=4` reaproveitada pelo fallback das fontes |
| BR6.1 a BR6.7 | ajustes de teste listados caso a caso (tabela "Casos afetados (BR6.1)" de `rules.md`) e nenhum caso apagado; fatia com a busca e o link; captura do detalhe; guardas e piso; listas fechadas antes do push; comparação com os desvios da parte; acessibilidade |
| BR7.1 a BR7.3 | mistura de buscas com `minLiquidity` alternando dentro de cada tipo e leitura do painel no cenário `charts`, controle `CH` e pior caso da busca `PR` lidos por cada pessoa com p95 à parte, sonda do universo com medida inválida, duração mínima de 270 s, metas e texto pronto do `load-test.yml` (prova do `node:test` local até o passo do `ci.yml`) |

## Assumptions & Open Questions

- A Q4 foi respondida pelo fundador (A): a coluna "Ações" com "Pausar" e a linha de contagem ficam no painel como desvio nº 22.
- A Q7 foi respondida pelo fundador (A, 2026-12-14, "Acrescentar /bots/new"): o caminho exato `/bots/new` entra em `GUEST_ROUTES`.
- As premissas da Q1 e da Q3 foram corrigidas na revisão 1, conferidas no código; as respostas continuam A.
- A Q3 dos NFR foi respondida pelo fundador (B, 2026-12-14, "Tirar search da URL"): a busca fica só no estado da tela (F2, passos 3, 7, 9 e 10), como desvio do FR7.5 e da AC2.1.4.
