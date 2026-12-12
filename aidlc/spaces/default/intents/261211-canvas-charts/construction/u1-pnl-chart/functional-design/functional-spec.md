# Especificação funcional — U1 `u1-pnl-chart`

Base:
- `entities.md` e `rules.md` desta Unit;
- `inception/units-generation/unit-of-work.md` (U1);
- `inception/user-stories/stories.md`;
- `inception/domain-design/components.md` e `decisions.md`;
- `inception/contract-design/contract-summary.md`;
- `inception/refined-mockups/mockups.md` (M1);
- `functional-design-questions.md` (Q1, Q2).

**Histórias desta Unit** (`stories.md`):
- US1.1, US1.2, US1.3, US1.4, US1.5;
- US4.1 e US4.4;
- US4.2, a parte da passada do P&L;
- US4.3, o início do cenário.

## Fluxos

### F1 — Passada de retratos (a cada 5 min, no worker)

1. O `ChartSeriesScheduler` dispara, pelo relógio injetável, e chama cada `SeriesPass` registrada, em ordem. Na U1 há só a passada do P&L (BR3.4).
2. A passada pega o próprio ShedLock. Se outra instância tem o lock, ela devolve logo, com o resultado vazio.
3. Ela calcula a hora alvo `hh`, a hora cheia de agora. Se agora está fora de `hh:00` a `hh:15`, pula para o passo 7.
4. Ela pede as contas com bot PAPER em páginas (`accountsWithPaperBots`). A consulta já exclui as anonimizadas (BR1.5, BR4.4).
5. Para cada conta sem retrato da hora `hh`, ela calcula o total do bloco PAPER no instante da tentativa, numa transação curta (BR1.1, BR1.6, BR3.2):
   - **total conhecido:** grava `KNOWN` com o valor e `recordedAt` (BR1.2);
   - **total desconhecido, antes da tentativa de `hh:15`:** não grava; a conta volta na próxima tentativa;
   - **total desconhecido, na tentativa de `hh:15`:** grava `UNKNOWN(PRICE_UNKNOWN)` (BR1.3);
   - **retrato já existe:** a chave única recusa a gravação, e a conta conta como já gravada (BR1.4);
   - **falha na conta:** registra a falha e segue para a próxima (BR3.2).
6. Ela soma o resultado no `PassOutcome`.
7. Ela apaga, em lotes, os retratos com mais de 31 dias (BR3.1).
8. Ela publica as métricas e o log do `PassOutcome` (BR3.5). Uma exceção nunca sobe ao agendador: vira `failed = true`.

### F2 — Leitura da série (`GET /api/v1/pnl/paper/history?period=`)

1. Ela valida o período: fora de `1D`, `7D` e `30D`, responde `400 VALIDATION_FAILED` (BR2.2). As regras de hoje das rotas do convidado também valem: novo aceite dos termos e limite de leitura.
2. Ela toma a conta do contexto de autenticação (BR2.1).
3. Ela calcula a última hora fechada: a maior `hh` com `hh` + 20 min ≤ agora (BR2.3).
4. Ela lê os retratos da conta no intervalo do período, o primeiro retrato da conta e se a conta tem ou teve bot PAPER (BR2.5, BR2.7).
5. Ela monta os baldes, de 1 h no 1D e no 7D e de 4 h alinhados no 30D. Cada hora recebe:
   - o retrato, se existe;
   - `UNKNOWN(BEFORE_HISTORY)`, se é anterior ao primeiro retrato;
   - `UNKNOWN(NOT_RECORDED)`, nos outros casos (BR2.4, BR2.5).

   No 30D, cada bloco segue BR2.6.
6. Ela responde `PaperPnlHistory` com o valor exato em texto (BR2.8).

### F3 — Cartão do gráfico no painel

1. Ao abrir o painel, o cartão lê o 1D e fica em `loading` (BR5.1, BR5.2).
2. Na resposta, o cartão escolhe o estado:
   - **vazio sem bot:** `hasPaperBot` é falso;
   - **vazio com bot:** não há `firstSnapshotAt`;
   - **partial:** há trecho inicial `BEFORE_HISTORY`;
   - **gap:** há `UNKNOWN` no meio;
   - **ready:** nos outros casos.

   O nome acessível segue BR5.5.
3. Na troca de período, o cartão vai para `loading`, lê o período novo e descarta a resposta de um período antigo (BR5.1).
4. Com a tela aberta, o cartão agenda uma leitura para o próximo `hh:20` no fuso UTC e a reagenda depois de cada leitura (BR5.4).
5. Numa falha, o cartão mostra o `CardError` com a ação de tentar de novo, e os outros cartões continuam (BR5.3).

### F4 — Seeder do perfil de teste

1. Na subida com o perfil `test`, depois do `SmokeAccountSeeder`, o seeder grava retratos das últimas 24 horas fechadas para a conta do smoke.
2. Os valores são `KNOWN` e crescentes, com uma hora `UNKNOWN(PRICE_UNKNOWN)` no meio.
3. Ele grava só as horas que ainda não têm retrato, então rodar de novo não duplica (BR6.1).

### F5 — Anonimização

1. A anonimização de hoje marca a conta. Daí em diante, a conta sai de `accountsWithPaperBots` (BR4.2).
2. Os retratos já gravados ficam até a limpeza de 31 dias, presos só ao identificador interno (BR4.1, BR4.3).

## Estados do cartão

```mermaid
stateDiagram-v2
  [*] --> loading
  loading --> ready: dois ou mais pontos KNOWN, sem lacuna
  loading --> partial: trecho inicial BEFORE_HISTORY
  loading --> gap: UNKNOWN no meio
  loading --> emptyWithBot: sem firstSnapshotAt e hasPaperBot
  loading --> emptyNoBot: hasPaperBot falso
  loading --> error: falha da leitura
  ready --> loading: troca de período ou hh:20
  partial --> loading: troca de período ou hh:20
  gap --> loading: troca de período ou hh:20
  emptyWithBot --> loading: troca de período ou hh:20
  emptyNoBot --> loading: troca de período
  error --> loading: tentar de novo
```

<!-- Texto alternativo: o cartão começa em carregando. A resposta leva a um destes estados: pronto, parcial, lacuna, vazio com bot, vazio sem bot ou erro. Todos voltam a carregando na troca de período; os de dados e o vazio com bot também voltam a cada hh:20; o erro volta com tentar de novo. Um estado pode ser parcial e com lacuna ao mesmo tempo; a legenda da lacuna aparece em qualquer estado com UNKNOWN no meio. -->

## Retrato por hora (gravação)

```mermaid
stateDiagram-v2
  [*] --> semRetrato
  semRetrato --> KNOWN: total conhecido entre hh:00 e hh:15
  semRetrato --> semRetrato: total desconhecido antes de hh:15
  semRetrato --> UNKNOWN: total desconhecido em hh:15
  semRetrato --> naoGravado: nenhuma tentativa (servidor fora do ar)
  KNOWN --> [*]: limpeza depois de 31 dias
  UNKNOWN --> [*]: limpeza depois de 31 dias
```

<!-- Texto alternativo: a hora começa sem retrato. Com total conhecido entre hh:00 e hh:15, vira KNOWN; com total desconhecido antes de hh:15, continua sem retrato até a próxima tentativa; com total desconhecido em hh:15, vira UNKNOWN. Sem nenhuma tentativa, fica não gravada e é lida como NOT_RECORDED. KNOWN e UNKNOWN nunca mudam e saem só pela limpeza de 31 dias. -->

## Relação entre as entidades

```mermaid
erDiagram
  Account ||--o{ PnlSnapshot : "tem retratos"
  Account ||--o{ Bot : "tem bots"
  PnlSeries ||--|{ SeriesPoint : "contém"
  PnlSeries }o--o{ PnlSnapshot : "lê"
```

<!-- Texto alternativo: uma conta tem muitos retratos e muitos bots. Uma série contém vários pontos e é montada lendo os retratos da conta. -->

## Resumo das regras

| Regras | O quê |
|---|---|
| BR1.1 a BR1.7 | O valor é o total PAPER do painel. A janela das tentativas vai de `hh:00` a `hh:15`. A hora vira `UNKNOWN` em `hh:15`. Há um retrato só por conta e hora, só para contas com bot PAPER, e nada do REAL |
| BR2.1 a BR2.8 | Só a conta autenticada. Baldes de 1 h e de 4 h em UTC. A hora fica legível a partir de `hh:20`, com `NOT_RECORDED` e `BEFORE_HISTORY`. Os blocos de 4 h e o `hasPaperBot`. Decimal exato |
| BR3.1 a BR3.6 | Limpeza de 31 dias. Falha isolada por conta. Passada de menos de 5 min. Um agendador só e os pools. Métricas e volume |
| BR4.1 a BR4.4 | Sem dado pessoal. Anonimização. Catálogo `PAPER_HISTORY`. Consulta fora do tenant restrita |
| BR5.1 a BR5.9 | Abre no 1D. Estados. Erro isolado. Relê depois de `hh:20`. Nome acessível e direção. Botões. SVG com o tema. 360 px e CSP. Eixo e "histórico desde" |
| BR6.1 a BR6.2 | Seeder do perfil de teste e cenário de carga |

## Ações do fundador nesta Unit

- Acrescentar ao `verify.sh` a linha do spec novo da fatia (pasta `zz-`, depois do `zz-paper-real-unico`), com o texto pronto da geração de código.
- Colar no `load-test.yml` o trecho do cenário novo e rodar o `load-test` antes da publicação, que fica fora deste intent.

## Assumptions & Open Questions

- [assumption] A passada e o seeder usam o mesmo caminho de gravação, então a chave única protege os dois.
- [assumption] O nome exato da pasta do spec e os nomes das métricas ficam para a geração de código e para o desenho não funcional.
