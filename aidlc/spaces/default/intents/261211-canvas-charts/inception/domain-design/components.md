# Componentes — Gráficos do canvas

Base:
- `inception/requirements-analysis/requirements.md`;
- `inception/user-stories/stories.md` (US1.1 a US4.5);
- `inception/refined-mockups/interaction-spec.md`;
- a base de conhecimento do código (`architecture.md`, `component-inventory.md`);
- `team-practices.md`;
- `domain-design-questions.md` (Q1 a Q4).

O catálogo lista os componentes novos e os que já existem e mudam ou são usados. Os que já existem trazem só o que este intent usa ou muda. Os nomes dos módulos Java estão entre parênteses no resumo.

```yaml
components:
  - name: PaperPnlHistory
    summary: Série horária do P&L PAPER por conta (módulo pnl), com o job dos retratos, a limpeza de 31 dias e a leitura do gráfico.
    behaviour: >
      Expõe pela interface pública uma passada (runPass) que o ChartSeriesScheduler chama a cada 5 min.
      Para cada hora cheia UTC, grava um retrato por conta não anonimizada que tem ou já teve bot PAPER.
      O valor é o total do bloco PAPER, pelo mesmo cálculo do painel, reaproveitado e nunca copiado.
      A passada calcula em hh:00 e repete a cada 5 min, até hh:15, para as contas ainda desconhecidas.
      Sem valor conhecido até hh:15, grava UNKNOWN. A chave única é o par conta e hora, e um retrato nunca muda.
      A leitura devolve 1D (24 h), 7D (168 h) ou 30D (180 blocos de 4 h alinhados em UTC) só com horas fechadas.
      Uma hora fica fechada e legível a partir de hh:20, depois de acabar a última tentativa (ADR-007).
      Uma hora sem retrato é lida como UNKNOWN. O bloco de 4 h é KNOWN só se todas as horas fechadas dele forem
      KNOWN, e vale a última. O tenant vem do contexto de autenticação, e a rota não tem parâmetro de conta.
      A limpeza apaga em lotes os retratos com mais de 31 dias. Nada do REAL é lido.
      Valores em decimal exato. O relógio é injetável.
    responsibilities:
      - gravar os retratos horários do P&L PAPER e limpar os de mais de 31 dias
      - montar a série por período, com o primeiro retrato da conta (histórico desde)
      - servir a rota da série ao convidado (pnl/web)
      - publicar as métricas e o log da passada
    depends_on:
      - component: PnlTotals
        interaction: calcular o total do bloco PAPER de uma conta num instante e listar as contas com histórico PAPER
        style: sync
    dependents:
      - component: DashboardPnlChart
        interaction: ler a série do período escolhido
      - component: PrivacyRetention
        interaction: ler a declaração da limpeza de 31 dias para a conformidade do catálogo
      - component: ChartsLoadScenario
        interaction: medir a rota da série e a passada do job
      - component: ChartSeriesScheduler
        interaction: disparar a passada de retratos e da limpeza
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: tabela de retratos, com chave única por conta e hora
    entities:
      - name: PnlSnapshot
        identifier: (accountId, hourStart)
        attributes: [accountId, hourStart, status, amount, recordedAt]
        references:
          - entity: Account
            owned_by: Identity
            relationship: cada retrato pertence a uma conta, só pelo identificador interno

  - name: PnlTotals
    summary: Cálculo que já existe do P&L PAPER (módulo pnl, PnlQueryService e PaperModeBlockReader), usado sem mudança de regra.
    behaviour: >
      O total do modo PAPER é realizado mais não realizado menos taxas, a partir do ledger PAPER inteiro da conta,
      com os bots excluídos. É desconhecido quando uma posição aberta não tem preço com no máximo 5 min.
      Este intent só abre uma entrada para o cálculo rodar sem requisição web (conta e instante dados pelo job),
      com a validação de tenant das tarefas de fundo.
    responsibilities:
      - calcular o total do bloco PAPER de uma conta num instante
      - listar as contas não anonimizadas com histórico PAPER, a partir dos bots PAPER (inclusive excluídos) do módulo bots
    depends_on:
      - component: Bots
        interaction: listar as contas que têm ou já tiveram bot PAPER (consulta nova no BotDirectory, fora do tenant, só identificadores, para a tarefa de fundo)
        style: sync
      - component: Ledger
        interaction: ler os lançamentos PAPER pelo LedgerReadModel
        style: sync
      - component: MarketObservations
        interaction: preço resolvido para o não realizado
        style: sync
      - component: Identity
        interaction: saber se a conta está anonimizada
        style: sync
    dependents:
      - component: PaperPnlHistory
        interaction: total da conta para o retrato
    external_dependencies: []
    entities: []

  - name: Ledger
    summary: Ledger PAPER que já existe (módulo ledger), lido só pela interface pública LedgerReadModel.
    behaviour: >
      Append-only. Nenhuma mudança neste intent.
    responsibilities:
      - fornecer os lançamentos PAPER para o cálculo do total
    depends_on: []
    dependents:
      - component: PnlTotals
        interaction: leitura dos lançamentos PAPER
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: lançamentos do ledger
    entities:
      - name: LedgerEntry
        identifier: entryId
        attributes: [entryId, accountId, mode, amount, occurredAt]

  - name: Bots
    summary: Bots que já existem (módulo bots), que implementam o BotDirectory do pnl.
    behaviour: >
      Ganha uma consulta para a tarefa de fundo: as contas que têm ou já tiveram bot PAPER, inclusive excluído,
      devolvendo só identificadores, nunca dados do bot. A consulta fica restrita por ArchUnit ao chamador da
      tarefa de fundo, como a exceção de hoje do ownedByAnotherTenant.
    responsibilities:
      - listar as contas com bot PAPER para o retrato
    depends_on: []
    dependents:
      - component: PnlTotals
        interaction: contas com bot PAPER
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: bots
    entities:
      - name: Bot
        identifier: botId
        attributes: [botId, accountId, mode, deletedAt]
        references:
          - entity: Account
            owned_by: Identity
            relationship: cada bot pertence a uma conta

  - name: Identity
    summary: Contas que já existem (módulo identity), com o estado de anonimização.
    behaviour: >
      Nenhuma mudança neste intent. É a dona da conta que os retratos referenciam.
    responsibilities:
      - dizer se uma conta existe e se está anonimizada
    depends_on: []
    dependents:
      - component: PnlTotals
        interaction: filtrar contas anonimizadas
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: contas
    entities:
      - name: Account
        identifier: accountId
        attributes: [accountId, tenantId, anonymizedAt]

  - name: MarketObservations
    summary: Coleta e amostras de mercado que já existem (módulo marketdata), com baldes de 5 min por 24 h e a lista do scanner.
    behaviour: >
      Valida e resolve o preço por fonte (ObservationValidator, FieldResolver) e guarda as amostras de 5 min.
      A limpeza de 24 h (MarketHistoryCleanup) continua. Nenhuma chamada nova à CoinGecko.
    responsibilities:
      - fornecer as amostras válidas de preço das últimas 24 h
      - fornecer o preço resolvido atual e a lista de tokens do scanner
    depends_on: []
    dependents:
      - component: PnlTotals
        interaction: preço resolvido
      - component: MarketPriceHistory
        interaction: amostras válidas e lista do scanner
      - component: ScannerApi
        interaction: lista do scanner e preço atual
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: amostras de 5 min e tokens
      - name: CoinGecko
        kind: third-party-api
        purpose: coleta que já existe, sem chamada nova
    entities:
      - name: Token
        identifier: tokenId
        attributes: [tokenId, symbol, firstSeenAt]
      - name: ObservationSample
        identifier: (tokenId, source, bucketStart)
        attributes: [tokenId, source, bucketStart, price]
        references:
          - entity: Token
            owned_by: MarketObservations
            relationship: cada amostra é de um token

  - name: MarketPriceHistory
    summary: Preço horário por token e leituras de variação de 24 h, tendência e série de preço (módulo marketdata), expostos pela interface pública.
    behaviour: >
      Expõe pela interface pública uma passada (runPass) que o ChartSeriesScheduler chama a cada 5 min.
      Na primeira passada a partir de hh+1:05 UTC, grava a hora hh para cada token da lista do scanner. O ponto é a última amostra válida
      da hora, ou UNKNOWN, com chave única por par token e hora. A limpeza apaga em lotes os pontos com mais
      de 7 dias.
      A variação de 24 h usa o preço atual sobre a amostra válida mais antiga com idade entre 23 h 50 min e 24 h,
      medida do instante da leitura. É UNKNOWN se faltar um dos dois ou se a referência não for positiva.
      A tendência tem até 24 pontos: 23 horas fechadas e a hora corrente, cada um com a última amostra válida.
      A direção compara o primeiro e o último ponto: estável abaixo de 1%, em alta ou em baixa a partir de 1%,
      e sem dados suficientes com menos de dois pontos ou com o primeiro preço não positivo.
      A série do detalhe tem 1h (12 baldes de 5 min), 4h (48 baldes) e 1D (24 horas da tabela horária).
      Um token sem registro dá a resposta "não encontrado". Valores em decimal exato. O relógio é injetável.
    responsibilities:
      - gravar o preço horário e limpar o de mais de 7 dias
      - calcular a variação de 24 h, a tendência e a direção
      - montar a série de preço por janela
      - publicar as métricas e o log da passada
    depends_on:
      - component: MarketObservations
        interaction: amostras válidas, preço atual e lista do scanner
        style: sync
    dependents:
      - component: ScannerApi
        interaction: variação de 24 h, tendência e série de preço
      - component: ChartSeriesScheduler
        interaction: disparar a passada do preço horário e da limpeza
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: tabela horária de preço, com chave única por token e hora
    entities:
      - name: HourlyTokenPrice
        identifier: (tokenId, hourStart)
        attributes: [tokenId, hourStart, status, price, recordedAt]
        references:
          - entity: Token
            owned_by: MarketObservations
            relationship: cada ponto horário é de um token

  - name: ScannerApi
    summary: Rotas do scanner que já existem (módulo scanner, web), com a variação de 24 h na lista e duas leituras novas, a tendência e a série de preço.
    behaviour: >
      A lista passa a trazer a variação de 24 h por token. A leitura da tendência recebe no máximo 100 tokens,
      o limite da página, e devolve até 24 pontos e a direção por token. A série de preço responde 404 ProblemDetail
      para token sem registro, 200 com lacunas para token conhecido fora da lista e 400 para janela inválida.
      Nenhuma rota traz dado de conta. O contrato OpenAPI do convidado ganha as rotas e os esquemas novos.
    responsibilities:
      - servir a lista com a variação de 24 h
      - servir a leitura da tendência e a série de preço
      - registrar as rotas novas no registro de rotas
    depends_on:
      - component: MarketObservations
        interaction: lista e preço atual (como hoje)
        style: sync
      - component: MarketPriceHistory
        interaction: variação, tendência e série
        style: sync
    dependents:
      - component: ScannerChartColumns
        interaction: lista com variação e leitura da tendência
      - component: TokenDetailPriceChart
        interaction: série de preço por janela
      - component: ChartsLoadScenario
        interaction: medir as rotas do scanner
    external_dependencies: []
    entities: []

  - name: PrivacyRetention
    summary: Catálogo de retenção que já existe (módulo privacy), com a conformidade aceitando a limpeza de 31 dias dentro da linha PAPER_HISTORY.
    behaviour: >
      O texto da política não muda, e não há versão nova dos termos (ADR-004). A conformidade passa a aceitar
      a limpeza dos retratos declarada sob PAPER_HISTORY, com prazo menor que "Enquanto a conta existir".
      A anonimização de hoje mantém os retratos, porque eles não guardam dado pessoal.
    responsibilities:
      - manter a conformidade do catálogo com a limpeza nova
    depends_on:
      - component: PaperPnlHistory
        interaction: ler a declaração da limpeza de 31 dias
        style: sync
    dependents: []
    external_dependencies: []
    entities: []

  - name: ChartSeriesScheduler
    summary: Um único método agendado no worker que, a cada 5 min, chama em sequência a passada do PaperPnlHistory e a do MarketPriceHistory.
    behaviour: >
      Ocupa uma só thread do pool do worker (ADR-003). Cada passada tem o próprio ShedLock e termina em menos de
      5 min com 1 000 contas. Uma falha numa passada é registrada e não impede a outra. Fica num pacote de
      composição do worker e só chama as interfaces públicas dos dois módulos.
    responsibilities:
      - disparar as duas passadas a cada 5 min
    depends_on:
      - component: PaperPnlHistory
        interaction: passada de retratos e limpeza
        style: sync
      - component: MarketPriceHistory
        interaction: passada do preço horário e limpeza
        style: sync
    dependents: []
    external_dependencies:
      - name: ShedLock
        kind: other
        purpose: uma execução de cada passada por vez entre as instâncias do worker
    entities: []

  - name: ChartKit
    summary: Componentes de gráfico do apps/web, LineChart, PeriodToggle e Sparkline, em SVG próprio, sem pacote novo e sem style.
    behaviour: >
      Recebem a série, os estados e todo o texto por propriedade, sem texto próprio. As cores vêm só do tema
      (--primary, --gain, --loss, --muted-foreground, --unknown, --divider). O valor decimal nunca vira número
      para dinheiro: só a posição no desenho é calculada. Ficam fora de src/components/ui.
    responsibilities:
      - desenhar a linha, as lacunas, a linha do zero, a tendência e os botões de período
      - dar os nomes acessíveis e os estados vazio, carregando e erro
    depends_on: []
    dependents:
      - component: DashboardPnlChart
        interaction: LineChart e PeriodToggle
      - component: ScannerChartColumns
        interaction: Sparkline
      - component: TokenDetailPriceChart
        interaction: LineChart e PeriodToggle
    external_dependencies: []
    entities: []

  - name: DashboardPnlChart
    summary: Cartão do gráfico do P&L PAPER no painel do apps/web.
    behaviour: >
      Abre no 1D. Troca de período descartando a resposta antiga. Mostra os estados de M1 (dados, parcial, lacuna,
      sem retrato, conta sem bot PAPER, carregando e erro) sem derrubar o painel. A direção do nome acessível compara
      o primeiro e o último ponto KNOWN, sem limite percentual. Tipos gerados do OpenAPI.
    responsibilities:
      - ler a série do P&L e mostrar o cartão
    depends_on:
      - component: PaperPnlHistory
        interaction: rota da série
        style: sync
      - component: ChartKit
        interaction: desenho
        style: sync
    dependents: []
    external_dependencies: []
    entities: []

  - name: ScannerChartColumns
    summary: Colunas "24h" e "Tendência" da tabela do scanner do apps/web.
    behaviour: >
      A variação de 24 h vem da lista. A tendência vem da leitura separada da página visível, relida na troca de
      página, de filtro e de ordem e a cada 5 min. A falha da tendência mostra "—" e o aviso com "Tentar de novo"
      e nunca vira unknown. Em 360 px, as colunas rolam no TableScroll.
    responsibilities:
      - mostrar a variação e a tendência
      - tratar o carregamento e a falha da tendência
    depends_on:
      - component: ScannerApi
        interaction: lista e leitura da tendência
        style: sync
      - component: ChartKit
        interaction: Sparkline
        style: sync
    dependents: []
    external_dependencies: []
    entities: []

  - name: TokenDetailPriceChart
    summary: Gráfico de preço no painel de detalhe do token no apps/web.
    behaviour: >
      Abre no 1h, com as janelas 1h, 4h e 1D. O preço atual e a avaliação não esperam o gráfico, e a falha não
      derruba o painel. A direção segue a regra de 1% da tendência.
    responsibilities:
      - ler a série de preço e mostrar o gráfico do detalhe
    depends_on:
      - component: ScannerApi
        interaction: série de preço
        style: sync
      - component: ChartKit
        interaction: LineChart e PeriodToggle
        style: sync
    dependents: []
    external_dependencies: []
    entities: []

  - name: ChartsLoadScenario
    summary: Cenário de carga novo (scripts/load) para as rotas de série, a lista do scanner, a tendência e a passada do job de retratos.
    behaviour: >
      20 pessoas, p95 de no máximo 1 s, contêiner abaixo de 900 MB. O relatório traz as pausas do GC, o heap e a
      duração da passada do job com 1 000 contas, sem portão. Entra no B1 e cresce no B2 e no B3. O texto do
      load-test.yml sai pronto para o fundador.
    responsibilities:
      - medir as rotas novas e a passada do job
    depends_on:
      - component: PaperPnlHistory
        interaction: rota da série e passada do job
        style: sync
      - component: ScannerApi
        interaction: lista, tendência e série de preço
        style: sync
    dependents: []
    external_dependencies: []
    entities: []
```

## Component Diagram

```mermaid
graph LR
  DashboardPnlChart -->|série do P&L| PaperPnlHistory
  DashboardPnlChart -->|desenho| ChartKit
  ScannerChartColumns -->|lista e tendência| ScannerApi
  ScannerChartColumns -->|Sparkline| ChartKit
  TokenDetailPriceChart -->|série de preço| ScannerApi
  TokenDetailPriceChart -->|desenho| ChartKit
  PaperPnlHistory -->|total PAPER| PnlTotals
  PnlTotals -->|contas com bot PAPER| Bots
  ChartSeriesScheduler -->|passada| PaperPnlHistory
  ChartSeriesScheduler -->|passada| MarketPriceHistory
  PnlTotals -->|lançamentos| Ledger
  PnlTotals -->|preço| MarketObservations
  PnlTotals -->|anonimização| Identity
  ScannerApi -->|variação, tendência, série| MarketPriceHistory
  ScannerApi -->|lista e preço| MarketObservations
  MarketPriceHistory -->|amostras| MarketObservations
  PrivacyRetention -->|declaração da limpeza| PaperPnlHistory
  ChartsLoadScenario -->|mede| PaperPnlHistory
  ChartsLoadScenario -->|mede| ScannerApi
```

<!-- Texto alternativo: os três componentes de tela do apps/web usam o ChartKit para desenhar. O DashboardPnlChart lê a série do PaperPnlHistory, que pede o total ao PnlTotals. O PnlTotals lê o Bots, o Ledger, o MarketObservations e o Identity. O ChartSeriesScheduler dispara as passadas do PaperPnlHistory e do MarketPriceHistory. O ScannerChartColumns e o TokenDetailPriceChart leem o ScannerApi, que usa o MarketPriceHistory e o MarketObservations. O MarketPriceHistory lê as amostras do MarketObservations. O PrivacyRetention lê a declaração de limpeza do PaperPnlHistory. O ChartsLoadScenario mede o PaperPnlHistory e o ScannerApi. Não há ciclo. -->

## Component Summary

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| PaperPnlHistory (novo, `pnl`) | Série horária do P&L PAPER | PnlTotals | DashboardPnlChart, PrivacyRetention, ChartsLoadScenario, ChartSeriesScheduler | PnlSnapshot |
| PnlTotals (existe, `pnl`) | Total do bloco PAPER | Bots, Ledger, MarketObservations, Identity | PaperPnlHistory | — |
| Bots (muda, `bots`) | Contas com bot PAPER | — | PnlTotals | Bot |
| Ledger (existe, `ledger`) | Lançamentos PAPER | — | PnlTotals | LedgerEntry |
| Identity (existe, `identity`) | Contas e anonimização | — | PnlTotals | Account |
| MarketObservations (existe, `marketdata`) | Amostras de 5 min e lista | — | PnlTotals, MarketPriceHistory, ScannerApi | Token, ObservationSample |
| MarketPriceHistory (novo, `marketdata`) | Preço horário, 24 h, tendência e série | MarketObservations | ScannerApi, ChartSeriesScheduler | HourlyTokenPrice |
| ChartSeriesScheduler (novo, worker) | Uma thread para as duas passadas | PaperPnlHistory, MarketPriceHistory | — | — |
| ScannerApi (muda, `scanner`) | Rotas do scanner | MarketObservations, MarketPriceHistory | ScannerChartColumns, TokenDetailPriceChart, ChartsLoadScenario | — |
| PrivacyRetention (muda, `privacy`) | Conformidade do catálogo | PaperPnlHistory | — | — |
| ChartKit (novo, `apps/web`) | Componentes SVG de gráfico | — | DashboardPnlChart, ScannerChartColumns, TokenDetailPriceChart | — |
| DashboardPnlChart (novo, `apps/web`) | Cartão do P&L | PaperPnlHistory, ChartKit | — | — |
| ScannerChartColumns (novo, `apps/web`) | Colunas 24h e Tendência | ScannerApi, ChartKit | — | — |
| TokenDetailPriceChart (novo, `apps/web`) | Gráfico de preço do detalhe | ScannerApi, ChartKit | — | — |
| ChartsLoadScenario (novo, `scripts/load`) | Prova de carga | PaperPnlHistory, ScannerApi | — | — |

## Entity Ownership

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| PnlSnapshot (nova) | PaperPnlHistory | (accountId, hourStart) | accountId, hourStart, status, amount, recordedAt | Account (Identity) |
| HourlyTokenPrice (nova) | MarketPriceHistory | (tokenId, hourStart) | tokenId, hourStart, status, price, recordedAt | Token (MarketObservations) |
| LedgerEntry (existe) | Ledger | entryId | entryId, accountId, mode, amount, occurredAt | — |
| Bot (existe) | Bots | botId | botId, accountId, mode, deletedAt | Account (Identity) |
| Account (existe) | Identity | accountId | accountId, tenantId, anonymizedAt | — |
| Token (existe) | MarketObservations | tokenId | tokenId, symbol, firstSeenAt | — |
| ObservationSample (existe) | MarketObservations | (tokenId, source, bucketStart) | tokenId, source, bucketStart, price | Token |

## External Dependencies

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| PaperPnlHistory | PostgreSQL | database | tabela de retratos |
| MarketPriceHistory | PostgreSQL | database | tabela horária de preço |
| ChartSeriesScheduler | ShedLock | other | uma execução de cada passada por vez |
| Bots | PostgreSQL | database | bots |
| Ledger | PostgreSQL | database | lançamentos |
| Identity | PostgreSQL | database | contas |
| MarketObservations | PostgreSQL | database | amostras e tokens |
| MarketObservations | CoinGecko | third-party-api | coleta que já existe, sem chamada nova |

## Rationale

| Component | Por que é um bloco separado |
|---|---|
| PaperPnlHistory | Tem dado próprio (retratos), um ciclo de vida horário e uma limpeza própria. Fica no `pnl` para reaproveitar o total sem copiar o cálculo (ADR-001). |
| MarketPriceHistory | Tem dado próprio (preço horário), muda num ritmo diferente da coleta e concentra as regras de variação e tendência. Fica no `marketdata`, onde estão as amostras (ADR-002). |
| ScannerApi | Já é a porta do convidado para o scanner. As rotas novas ficam onde o convidado lê o scanner, e o `marketdata` continua sem rota web (ADR-002). |
| PrivacyRetention | A conformidade do catálogo é do `privacy`. Só a regra da limpeza dentro da linha muda (ADR-004). |
| ChartKit | É o desenho comum aos três gráficos, com regras de acessibilidade e de CSP. Separado das telas para ser testado uma vez (ADR-005). |
| DashboardPnlChart, ScannerChartColumns, TokenDetailPriceChart | Cada um muda com a sua tela e as suas leituras, e cada um falha sozinho, sem derrubar a tela. |
| ChartSeriesScheduler | Junta as duas passadas numa só thread do worker, para o pool caber no teto da `RuntimeSettingsGuard` também com o REAL ligado (ADR-003). Os dois módulos continuam sem se conhecer. |
| ChartsLoadScenario | É a prova de carga do portão de publicação, com ciclo de vida próprio em `scripts/load`. |
| PnlTotals, Ledger, Identity, MarketObservations | Já existem. Entram no catálogo só como dependências, sem regra nova. |
| Bots | Já existe. Ganha só a consulta das contas com bot PAPER para a tarefa de fundo. |

**Alternatives Rejected:**
- **Um módulo novo `charts` para as séries:** obrigaria a copiar o cálculo do total ou a abrir o `pnl` a outro módulo para algo que só o `pnl` sabe fazer (Q1, ADR-001).
- **O scanner lendo as tabelas do `marketdata`:** quebra a regra de que um módulo só fala com outro pela interface pública (Q2, ADR-002).
- **Os jobs na API:** somariam threads ao pool da API, que serve o convidado (Q3, ADR-003).
- **Um método agendado por job:** levaria o pool do worker a 34 com o REAL ligado, acima do teto de 33 (ADR-003).

## Assumptions & Open Questions

- [assumption] Os nomes dos atributos são de forma, não de esquema. Os tipos, as restrições e os nomes das colunas ficam para o desenho funcional (`entities.md`).
- [assumption] A premissa A-01 foi substituída: o retrato usa o total do `PnlTotals`, e não o `equity_peak`. A premissa A-02 foi confirmada: os tokens do scanner são os da lista no momento da coleta. A premissa A-03 foi confirmada por Q4 e ADR-004.
