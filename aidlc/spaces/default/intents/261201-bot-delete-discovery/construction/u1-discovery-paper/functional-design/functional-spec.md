# Especificação Funcional — U1 u1-discovery-paper

Base: `entities.md`, `rules.md`, `inception/user-stories/stories.md` (US1.1 a US1.5, implementadas por esta Unit), `inception/refined-mockups/mockups.md` (M1, M2, M4, M10) e `inception/contract-design/contract-summary.md`.

## Fluxos

### F1 — Criar bot PAPER em descoberta (US1.1)

1. O usuário cria o bot (`POST /bots`: modelo, nome, mercado PAPER), como hoje.
2. Na etapa 2 do assistente, "Descoberta automática" vem marcada (BR1.1); a tela lê o filtro vigente (`GET /discovery/default-filter`) e mostra as cinco regras (BR1.5, BR5.1).
3. O assistente grava a seleção com `kind: DISCOVERY` no passo 1 da API (`PUT /draft`, onde a seleção viaja junto com os parâmetros); a "etapa 2" é a da tela (BR1.2).
4. As etapas seguintes seguem iguais; a validação (passo 3 da API) aceita a seleção `DISCOVERY`; ao concluir, o bot vira `VALIDATED` e o `BotCreationFact` é gravado com o instante de criação do bot (BR1.2, BR1.4).
5. Erros: filtro indisponível mostra erro com "Tentar de novo" e bloqueia "Continuar" (BR5.3); bot REAL com descoberta é recusado (BR1.3).

### F2 — Ciclo do bot em descoberta (US1.3, US1.5)

1. O worker inicia o ciclo de um bot `ACTIVE` (atualização condicional na versão do bot).
2. Se `kind = DISCOVERY`, lê a versão vigente do filtro (BR3.2).
3. Lê a listagem do scanner já filtrada no banco pelas regras, sobre todos os tokens listados (BR2.9), e as posições abertas do bot.
4. O `decision` confere as regras (BR2.1, BR2.3), ordena e corta em 10 (BR2.2) e acrescenta as posições abertas marcadas `EXIT_ONLY`, para as quais o motor só decide venda ou manter (BR2.7).
5. A decisão segue o caminho atual de barreira e execução PAPER (BR2.4); sem token, nenhuma compra (BR2.8).
6. Grava o `CycleSelectionRecord` na mesma transação da decisão (BR2.5) e publica as métricas (BR2.6).

### F3 — Ver filtros e tokens do último ciclo (US1.2)

1. A tela do bot pede `GET /bots/{botId}/selection/last-cycle`.
2. Mostra o filtro usado (padrão com versão ou próprio) e até 10 tokens com os cinco campos, fonte e horário do dado, no fuso do usuário (BR5.1, BR5.3).
3. Antes do primeiro ciclo: "Ainda procurando tokens."; ciclo vazio: "Nenhum token passou no filtro no último ciclo." (BR2.8).

### F4 — Usar filtros próprios ou voltar ao padrão (US1.4)

1. No rascunho, pelo `PUT /draft`; fora dele, por `PUT /selection` (BR4.3).
2. Regras próprias: até 5, uma por campo (BR4.1); voltar ao padrão grava `DISCOVERY` (BR4.2).
3. Bot `ACTIVE` ou `CLOSING_PENDING`: a ação aparece desativada com "Pause o bot para editar a seleção." (BR4.3).
4. Bots existentes mantêm a seleção, com `kind` derivado e sem perder regras (BR4.4).

## Máquina de estados

A U1 não muda a máquina de estados do bot (`DRAFT → VALIDATED → ACTIVE ↔ PAUSED → CLOSING_PENDING → STOPPED`). A seleção muda dentro de um estado, nunca o estado.

```mermaid
stateDiagram-v2
  [*] --> DISCOVERY: bot novo (BR1.1)
  DISCOVERY --> CUSTOM_RULES: usar meus filtros (BR4.1)
  CUSTOM_RULES --> DISCOVERY: usar filtro padrão (BR4.2)
  DISCOVERY --> TOKENS: escolher mints
  TOKENS --> DISCOVERY: usar filtro padrão
```

Texto alternativo: a seleção do bot nasce em DISCOVERY e pode ir para filtros próprios ou tokens e voltar ao padrão.

## Diagrama de entidades (derivado de `entities.md`)

```mermaid
erDiagram
  Bot ||--|| BotSelection : tem
  Bot ||--|| BotCreationFact : registra
  Bot ||--o{ CycleSelectionRecord : gera
  DefaultFilterVersion |o--o{ CycleSelectionRecord : usado_em
  CycleSelectionRecord ||--o{ SelectedToken : escolhe
```

## Resumo das regras (derivado de `rules.md`)

BR1.1 a BR1.5 (criação e exibição), BR2.1 a BR2.9 (seleção do ciclo, retenção e universo do scanner), BR3.1 e BR3.2 (filtro padrão), BR4.1 a BR4.4 (filtros próprios, edição e bots existentes), BR5.1 a BR5.4 (telas).

## Códigos de erro

| Código | Status | Origem | Observação |
|---|---|---|---|
| `BOT_SELECTION_INVALID` | 422 | novo na U1 | seleção mal formada (DISCOVERY com tokens ou regras, mais de 5 regras, campo repetido, valor negativo) e bot REAL em descoberta até a U3 (BR1.3) |
| `BOT_STATE_FORBIDS_EDIT` | 409 | novo na U1 | editar seleção em ACTIVE ou CLOSING_PENDING |
| `BOT_CONFLICT` | 409 | novo na U1 | a versão do bot mudou durante a gravação |

Os três entram no catálogo de erros e no `openapi-guest.yaml`. Ajuste em relação ao contrato C1: a recusa de bot REAL em descoberta usa `BOT_SELECTION_INVALID`, sem o código temporário `REAL_DISCOVERY_NOT_AVAILABLE`; o `BOT_VALIDATION_FAILED` atual continua para os demais erros de validação do rascunho.

## Integrações

- `discovery.api.DefaultFilterQuery.current()` (novo) e a migração da versão 1.
- `decision.api` novo, com a entrada da seleção e a leitura do último ciclo; regra ArchUnit do `discovery` e do `decision.api`.
- `PUT /draft` (seleção com `kind`), `PUT /selection`, `GET /bots/{botId}/selection/last-cycle` e `GET /discovery/default-filter` no `openapi-guest.yaml`.
- Spec de ponta a ponta `zz-` no `verify.sh`, depois de `zz-paper-real-unico`.

## Assumptions & Open Questions

None.
