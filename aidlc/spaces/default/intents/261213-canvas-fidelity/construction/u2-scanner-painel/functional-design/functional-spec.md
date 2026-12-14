# Especificação funcional — U2 `u2-scanner-painel`

Histórias desta Unit (`inception/user-stories/stories.md`): US2.1, US2.2, US2.3, US2.4 e US2.5, mais a US1.6, que a U1 criou e que esta Unit aplica à parte B2 [desc].

Base: `functional-design-questions.md` (Q1 a Q3, Q5 e Q6 com A; Q4 com o fundador) [Q1] [Q2] [Q3] [Q5] [Q6], `entities.md` e `rules.md` desta pasta, `inception/requirements-analysis/requirements.md` (FR7 a FR11; NFR5 a NFR8), `inception/units-generation/unit-of-work.md` (U2), `inception/domain-design/components.md` (`ScannerListing`, `MarketListing`, `WebScannerScreen`, `WebDashboardScreen`, `ScannerLoadScenario`, `CapturesSuite`), `inception/contract-design/contract-summary.md` (C1, C2, C6), `inception/delivery-planning/bolt-plan.md` (B2) e `inception/refined-mockups/interaction-spec.md` [scope].

Esta especificação é a fonte dos fluxos e das transições de estado. O diagrama de entidades é derivado de `entities.md`, e o resumo das regras é derivado de `rules.md`; os dois arquivos YAML são a fonte.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q6]: as perguntas de `functional-design-questions.md`, nesta pasta.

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
9. A resposta é a `ScannerPage` de hoje. O limite de 60 leituras por minuto não muda (BR1.10).

### F2 — Buscar na tela do scanner (US2.1, US2.3; BR2.1 a BR2.7, BR3.2)

1. A tela abre com o formulário: "Buscar token" (ajuda "Símbolo ou endereço"), "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" e "Aplicar". O bloco "Mais filtros" começa aberto só quando um dos seus 6 campos tem valor no endereço.
2. A pessoa digita: nada é pedido.
3. A pessoa clica em "Aplicar" ou aperta Enter:
   1. o app apara o termo e valida os campos (os de hoje mais a busca);
   2. com erro → a mensagem do catálogo aparece abaixo do campo, `aria-invalid`, nada é enviado e o foco fica onde estava;
   3. sem erro → o endereço passa a ter só os parâmetros com valor (`search` só quando o termo aparado não é vazio), o cursor é descartado e sai uma leitura da lista.
4. Durante a carga: a região da tabela mantém o lugar e mostra "Carregando a lista…" (`aria-live="polite"`); o detalhe continua com o último token.
5. Resposta com tokens → a tabela com as 7 colunas e a nota sobre "desconhecido".
6. Resposta vazia com busca → "Nenhum token encontrado para "<termo>"." e "Limpar busca"; o detalhe mostra "Escolha um token na lista.".
7. "Limpar busca" → o campo fica vazio, o endereço perde `search`, sai uma leitura sem busca e o foco volta ao campo "Buscar token".
8. Resposta 400 com `search` na lista de campos → o erro de formato do catálogo abaixo do campo, sem repetir o pedido; 429 → espera o `Retry-After`, como hoje; 503 → o estado de fonte indisponível de hoje.
9. "Próxima página" → leva o mesmo `search` e o cursor da resposta.

### F3 — Detalhe do token e o link para o assistente (US2.2, US2.3; BR4.1 a BR4.6)

1. Sem token escolhido, o `aside` do detalhe mostra "Escolha um token na lista.".
2. A pessoa escolhe uma linha (clique ou Enter): a linha fica com `aria-selected="true"` e o fundo de linha escolhida, o detalhe mostra o token, e o foco e a rolagem não mudam.
3. O detalhe mostra:
   - o h2 com o símbolo (`id="assessment-title"`) e a linha "fonte · horário";
   - o preço e a variação de 24 h;
   - o seletor do gráfico (1h, 4h e 1D, com `aria-pressed`);
   - Liquidez, Volume 24h, Holders, Idade e Risco, cada um com `data-status`;
   - o link "Criar bot PAPER com este token".
4. A pessoa ativa o link → `/bots/new?chain=<chain>&mint=<mint>`.
5. Sem sessão ou com sessão expirada → a entrada recebe a origem `/bots/new?chain=…&mint=…`. Depois do login, o `safeOrigin` de hoje devolve a pessoa a esse endereço, porque o caminho está na lista de rotas.
6. `BotCreate`: Simulado marcado, nome e estratégia. Sair daqui não cria nada. "Criar rascunho" → `/bots/new/<botId>?chain=…&mint=…`.
7. O assistente começa em "Escolher tokens" com o token uma vez só na seleção. A etapa 2 mostra "desconhecido" onde faltar dado. Os rascunhos que já existem não mudam.

### F4 — Painel (US2.4; BR5.1 a BR5.7)

1. A moldura desenha o h1 "Painel"; o foco vai ao h2 do primeiro cartão, "Simulado · PAPER".
2. O conteúdo aparece nesta ordem:
   1. aviso "Fonte simulada ativa. Os dados de mercado não são reais." (com a fonte simulada) e os avisos de dados desatualizados de hoje;
   2. os cartões "Simulado · PAPER" (US$) e "Real · carteira do bot" (SOL), cada um com o resultado "desde o início" do próprio modo, os bots ativos do modo e a frase de rodapé da prancheta. Nada soma os dois;
   3. o gráfico do P&L PAPER, aberto em 7D, ao lado do cartão "Do scanner" (os 4 primeiros tokens da lista, da leitura que o painel já faz com `limit=4`, e a variação de 24 h da leitura da tendência);
   4. "Seus bots": tabela com Nome, Modo, Estado, P&L e Última ordem, e o link "Novo bot". A coluna "Ações" e a linha de contagem dependem da Q4.
3. Abaixo de 1280 px tudo fica em uma coluna; em 360 px a tabela de bots rola dentro do `TableScroll`.
4. O canal ao vivo de hoje continua atualizando estado, P&L e última ordem sem recarregar.

### F5 — Cenário de carga com a busca (US2.5; BR7.1 a BR7.3)

1. O cenário `charts` sobe as 20 pessoas e lê a primeira página da lista de uma delas, para tirar os termos: 2 caracteres de um símbolo e um mint inteiro.
2. Cada pessoa lê a lista a cada 15 s, alternando metade sem busca, um quarto com prefixo e um quarto com mint; metade das leituras com busca leva também `minLiquidity`. As demais leituras do cenário (série do P&L e tendência) seguem iguais.
3. No fim, o relatório traz o p95 da lista com busca e o da lista sem busca (meta de até 1 s cada), o pico de memória de cada contêiner (abaixo de 900 MB) e as pausas do GC e o heap, sem portão.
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
```

Texto: o detalhe começa sem escolha. Escolher uma linha o leva a "escolhido", e outra linha só troca o token. Durante a carga ele mantém o último token, e uma busca sem resultado o devolve a "sem escolha".

### Bloco "Mais filtros"

Fechado (`aria-expanded="false"`, bloco `hidden`) ↔ aberto (`aria-expanded="true"`), pelo botão. O estado inicial é aberto quando algum dos 6 campos tem valor no endereço.

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
    SearchTerm ||--o| TokenSearch : "valido gera"
    TokenSearch |o--|| ListingRequest : "search"
    ScannerQuery ||--|| ListingRequest : "monta"
    ScannerQuery ||--o| TokenSearch : "search"
    ScannerFormState ||--o| SearchTerm : "envia"
    ScannerFormState ||--|| TokenSelection : "tela"
    DashboardScannerTokens }o--|| ListingRequest : "limit 4, sem busca"
    LoadSearchMix ||--o{ SearchTerm : "gera"
```

Texto: um `SearchTerm` válido gera um `TokenSearch`, que vai no `ScannerQuery` e no `ListingRequest`. O formulário (`ScannerFormState`) envia o termo, e a tela guarda a `TokenSelection`. O cartão "Do scanner" usa um `ListingRequest` com `limit=4` e sem busca. O cenário de carga gera termos com o `LoadSearchMix`.

## Resumo das regras (derivado de `rules.md`)

| Regra | Em uma linha |
|---|---|
| BR1.1 a BR1.10 | `search` opcional, aparado e validado no servidor; prefixo sem caixa e sem o símbolo `unknown`, ou mint exato; literais; dentro dos candidatos e do cursor; `unknown` nunca vira achado; tenant do contexto; contrato e listas fechadas juntos; sem índice e com o limite de hoje |
| BR2.1 a BR2.7 | campo nativo com ajuda "Símbolo ou endereço"; envio só em "Aplicar" ou Enter; vazio não envia; erro junto do campo; busca no endereço; carga no lugar; sem resultado com "Limpar busca"; 400, 429 e 503 |
| BR3.1 a BR3.6 | 7 colunas sob o h2 "Tokens"; "Mais filtros" nativo; 5 ordens; campos nativos com os `data-testid` de hoje; "desconhecido" com `data-status`; 360 px |
| BR4.1 a BR4.6 | detalhe `aside` sempre presente; campos com `data-status`; seletor 1h, 4h e 1D; linha escolhida sem mover o foco; link para `/bots/new?chain=&mint=`; origem com query; assistente novo sem criar nada antes de "Criar rascunho" |
| BR5.1 a BR5.7 | aviso da fonte simulada; cartões por modo sem soma; "Do scanner" da leitura de hoje; "Seus bots" (Q4 pendente); 7D; grade e foco |
| BR6.1 a BR6.7 | ajustes de teste listados e nenhum caso apagado; fatia com a busca e o link; captura do detalhe; guardas e piso; listas fechadas antes do push; comparação com os desvios da parte; acessibilidade |
| BR7.1 a BR7.3 | mistura de buscas no cenário `charts`, metas e texto pronto do `load-test.yml` |

## Assumptions & Open Questions

- A Q4 (coluna "Ações" com "Pausar" e a linha de contagem no painel) espera o fundador. O resto do painel não depende dela.
