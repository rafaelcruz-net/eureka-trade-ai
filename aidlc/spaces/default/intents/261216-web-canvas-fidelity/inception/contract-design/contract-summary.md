# Resumo dos contratos

Entradas: `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md` (as Units e o grafo), `inception/domain-design/components.md` (as entidades e os módulos) e `inception/requirements-analysis/requirements.md` (FR9, NFR8), mais as respostas de `contract-design-questions.md`.

Entre as Units do app (U1 a U4) não há contrato de rede: elas compartilham o tema e o kit, regidos pela paridade com o admin das práticas da equipe. Os contratos novos são duas mudanças aditivas no `openapi-guest.yaml`, com o app como consumidor.

## Contratos

| # | Provider Unit | Consumer | Mechanism | Owner |
|---|---|---|---|---|
| C1 | U2 u2-painel-scanner (`apps/api`, módulo `bots`, com `ledger` e execução REAL) | External: public web (`apps/web`, painel e lista de bots) | REST, `GET /api/v1/bots` (`listBots`), campo novo `lastOrder` em `BotSummary` | Backend (`openapi-guest.yaml`) |
| C2 | U3 u3-resto-paper (`apps/api`, módulo `pnl`) | External: public web (`apps/web`, tela de P&L) | REST, `GET /api/v1/pnl` (`getPnl`), parâmetros `previousFrom` e `previousTo` e bloco `comparison` em `PnlReport` | Backend (`openapi-guest.yaml`) |
| C3 | U2 (módulos `ledger` e `realexecution`) | U2 (módulo `bots`) | Interface Java pública entre módulos (leitura em lote) | Dono de cada módulo |

## C1 Última ordem na lista de bots

- PAPER: a hora da última execução do bot. REAL: a hora da última ordem REAL confirmada; pendentes, ambíguas, falhas e canceladas não contam (Q3).
- União: `NONE` (o bot nunca operou; a tela mostra "Nenhuma ordem"), `AT` com a data e hora (a tela mostra no fuso do usuário) ou `UNKNOWN` (a leitura falhou; a tela mostra "desconhecido"). Isto substitui o critério AC2.2.2 das histórias, que mostrava "desconhecido" para o bot sem ordem (Q3).
- Cada bot só no próprio modo; tenant do contexto de autenticação; bot de outra conta nunca aparece.
- Uma falha ao ler um modo não derruba a lista: o campo vem `UNKNOWN` e o erro vai para o log (Q6).

```yaml
openapi: 3.0.3
paths:
  /api/v1/bots:
    get:
      operationId: listBots
      responses:
        "200":
          description: Lista de bots da conta; cada item traz lastOrder (campo novo, opcional para o consumidor)
components:
  schemas:
    BotSummary:
      type: object
      additionalProperties: false
      properties:
        lastOrder:
          $ref: "#/components/schemas/BotLastOrder"
    BotLastOrder:
      description: Última ordem do bot no próprio modo (PAPER - última execução; REAL - última ordem confirmada)
      oneOf:
        - $ref: "#/components/schemas/BotLastOrderNone"
        - $ref: "#/components/schemas/BotLastOrderAt"
        - $ref: "#/components/schemas/BotLastOrderUnknown"
      discriminator:
        propertyName: kind
    BotLastOrderNone:
      type: object
      additionalProperties: false
      required: [kind]
      properties:
        kind:
          type: string
          enum: [NONE]
    BotLastOrderAt:
      type: object
      additionalProperties: false
      required: [kind, at]
      properties:
        kind:
          type: string
          enum: [AT]
        at:
          type: string
          format: date-time
          description: Instante em UTC
    BotLastOrderUnknown:
      type: object
      additionalProperties: false
      required: [kind]
      properties:
        kind:
          type: string
          enum: [UNKNOWN]
```

## C2 Comparação com o período anterior no P&L

- O app calcula as janelas no fuso do usuário: para Hoje, o mesmo trecho de ontem; para 7 dias, as 168 horas anteriores; e manda `previousFrom` e `previousTo` só quando a caixa está marcada (Q2).
- Com os dois parâmetros, a resposta traz `comparison` com o total do período atual e o do anterior, os dois pelos retratos horários (P&L total no fim da janela menos no início), em decimal exato, só PAPER; o "Total do período" principal (`realized`, `unrealized`, `fees`) continua vindo do ledger (Q1).
- Um total fica `unknown` quando falta retrato numa ponta da janela ou o retrato é `unknown`, ou quando a janela começa antes do primeiro retrato da conta; nunca zero.
- Janela anterior maior que 7 dias, futura, invertida ou fora dos 31 dias de retratos responde 400 em `ProblemDetail`; só um dos dois parâmetros também (Q6).

```yaml
openapi: 3.0.3
paths:
  /api/v1/pnl:
    get:
      operationId: getPnl
      parameters:
        - in: query
          name: previousFrom
          required: false
          description: Início da janela do período anterior, em UTC; vai junto com previousTo
          schema:
            type: string
            format: date-time
        - in: query
          name: previousTo
          required: false
          description: Fim da janela do período anterior, em UTC; vai junto com previousFrom
          schema:
            type: string
            format: date-time
      responses:
        "200":
          description: PnlReport; traz comparison só quando previousFrom e previousTo vieram
        "400":
          description: Janela anterior inválida (ProblemDetail)
components:
  schemas:
    PnlReport:
      type: object
      additionalProperties: false
      properties:
        comparison:
          $ref: "#/components/schemas/PnlPeriodComparison"
    PnlPeriodComparison:
      type: object
      additionalProperties: false
      required: [current, previous]
      properties:
        current:
          $ref: "#/components/schemas/PnlSnapshotTotal"
        previous:
          $ref: "#/components/schemas/PnlSnapshotTotal"
    PnlSnapshotTotal:
      description: Variação do P&L PAPER total na janela, pelos retratos horários
      oneOf:
        - type: object
          additionalProperties: false
          required: [kind, amount]
          properties:
            kind:
              type: string
              enum: [KNOWN]
            amount:
              type: string
              pattern: ^-?\d+(\.\d+)?$
        - type: object
          additionalProperties: false
          required: [kind]
          properties:
            kind:
              type: string
              enum: [UNKNOWN]
      discriminator:
        propertyName: kind
```

## C3 Leitura em lote entre módulos

- O módulo `bots` pede, numa consulta por modo, a última ordem de todos os bots da página: ao `ledger` para os bots PAPER e à execução REAL para os bots REAL, pelas interfaces públicas; nunca lê tabela de outro módulo (Q4).

```yaml
shared-schema: java-public-interfaces
ledger.api:
  lastPaperExecutionByBot:
    input: { tenantId: TenantId, botIds: "Set<BotId>" }
    output: "Map<BotId, Instant>   # bot sem execução fica fora do mapa"
realexecution.api:
  lastConfirmedRealOrderByBot:
    input: { tenantId: TenantId, botIds: "Set<BotId>" }
    output: "Map<BotId, Instant>   # só ordens confirmadas; bot sem ordem fica fora do mapa"
```

## Regras de contrato

- O backend é dono do `openapi-guest.yaml`; os tipos do app são gerados dele, nunca escritos à mão (Q5).
- Só mudanças aditivas: campos e parâmetros novos opcionais; nada removido nem renomeado; o app ignora campos desconhecidos.
- Cada mudança entra com os tipos do app gerados de novo, o `check:api`, os testes de contrato (`GuestOpenApiContractTest`) e as listas de rotas que o parâmetro alcança.
- Isolamento por conta nas duas rotas: recurso de outra conta responde 403 ou 404, nunca o dado.
- A leitura da lista de bots e a rota do P&L com a comparação entram no cenário de carga do painel antes da publicação.

## Open questions

| Contract | Question | Blocks |
|---|---|---|
| C1 | Os nomes exatos das leituras em lote nas interfaces públicas do `ledger` e da execução REAL, conferidos com o código | U2 |
| C2 | O cálculo exato da variação por retrato quando a janela não cai em hora cheia (fuso com meia hora ou horário de verão) | U3 |
