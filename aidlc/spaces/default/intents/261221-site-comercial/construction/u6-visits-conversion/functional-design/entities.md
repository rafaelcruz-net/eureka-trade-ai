# Entidades: U6 `u6-visits-conversion`

Fontes: `unit-of-work.md`, `components.md`, `contract-summary.md` (C2, C4, C5, C10), `requirements.md`, `stories.md` e as entidades da U1.

```yaml
entities:
  - name: SiteVisitDay
    description: Quantas aberturas da página contaram em cada dia UTC. Não é dado pessoal.
    storage: persistente, dono SiteVisits
    attributes:
      - { name: day, type: date, required: true, unique: true, constraints: dia em UTC }
      - { name: visits, type: integer, required: true, min: 0, constraints: inteiro de 64 bits }
    constraints:
      - Só cresce e nunca é apagado
      - Dia sem visita não tem linha
      - Nenhum outro dado da chamada é guardado, nem a chave de repetição
    relationships: []

  - name: VisitAttemptWindow
    description: As chamadas de uma origem no último minuto, para o limite por IP.
    storage: só na memória do processo
    attributes:
      - { name: origin, type: text, required: true, unique: true, constraints: IPv4, ou o bloco /64 do IPv6 }
      - { name: attempts, type: lista de instantes, required: true, constraints: no máximo 60, do último minuto }
    constraints:
      - No máximo 10.000 origens; a de tentativa mais antiga sai
      - Separada da janela do pedido de convite
    relationships: []

  - name: InviteRequestDailyTotal
    description: Pedidos novos por dia UTC (entidade da U1, sem mudança).
    storage: persistente, dono Waitlist
    attributes:
      - { name: day, type: date, required: true, unique: true }
      - { name: newRequests, type: integer, required: true, min: 0 }
    constraints:
      - Apagar um pedido não diminui o total
    relationships: []

  - name: ConversionSummary
    description: O resumo que a administração vê.
    storage: nenhum; montado a cada leitura
    attributes:
      - { name: asOf, type: instant, required: true, constraints: "o instante, em UTC, que define os três períodos" }
      - { name: periods, type: lista de SummaryPeriod, required: true, constraints: sempre três, na ordem TODAY, LAST_7_DAYS, LAST_28_DAYS }
    constraints: []
    relationships:
      - { to: SummaryPeriod, cardinality: "1:3", direction: contém }

  - name: SummaryPeriod
    description: Uma linha do resumo que a administração vê.
    storage: nenhum; montado a cada leitura
    attributes:
      - { name: period, type: enum, required: true, allowed: [TODAY, LAST_7_DAYS, LAST_28_DAYS] }
      - { name: visits, type: integer, required: true, min: 0 }
      - { name: requests, type: integer, required: true, min: 0 }
      - { name: conversion, type: decimal, required: false, constraints: pedidos ÷ visitas com 4 casas, cortadas; ausente com zero visitas; pode passar de 1 }
    constraints: []
    relationships:
      - { to: SiteVisitDay, cardinality: "1:0..28", direction: soma os dias do período }
      - { to: InviteRequestDailyTotal, cardinality: "1:0..28", direction: soma os dias do período }
```

## Resumo

- **SiteVisitDay** é a única tabela nova: um dia e um total.
- **VisitAttemptWindow** existe só na memória e some em um minuto.
- **ConversionSummary** traz os três **SummaryPeriod**, que juntam os dois totais para a tela do admin.
