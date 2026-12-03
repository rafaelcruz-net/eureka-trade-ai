# Entidades — U2 u2-bot-deletion

Base: `inception/domain-design/components.md` (Bots, Pnl, ADR-002, ADR-006), `inception/contract-design/contract-summary.md` (C2, C8), `inception/requirements-analysis/requirements.md` (FR6 a FR9), `inception/user-stories/stories.md` (US2.1 a US2.6, US3.1, US3.2) e `functional-design-questions.md` (Q1 a Q5).

```yaml
entities:
  - name: BotDeletion
    owner: Bots
    description: A marca de exclusão de um bot. É a única fonte da marca (ADR-002); o bot não ganha estado novo nem coluna repetida.
    attributes:
      - { name: botId, type: uuid, required: true, unique: true, references: Bot, constraints: "chave; um bot tem no máximo uma marca vigente" }
      - { name: tenantId, type: uuid, required: true, constraints: "o mesmo tenant do bot; toda leitura filtra por ele" }
      - { name: deletedAt, type: instant, required: true, constraints: "UTC; relógio injetável" }
      - { name: undoDeadline, type: instant, required: true, constraints: "deletedAt + 10 s da tela + 5 s de folga do servidor (Q2)" }
      - { name: stateBeforeDeletion, type: enum, required: true, allowed: [DRAFT, VALIDATED, STOPPED], constraints: "informativo e auditado; a exclusão não muda o estado do bot" }
      - { name: market, type: enum, required: true, allowed: [PAPER, REAL], constraints: "copiado do bot para auditoria e métricas" }
      - { name: actorUserId, type: uuid, required: true, constraints: "a pessoa dona do bot que pediu a exclusão" }
    constraints:
      - "existe só para bot marcado; o rascunho apagado de verdade não tem marca"
      - "desfazer dentro da janela remove a marca; uma exclusão nova depois disso cria uma marca nova, com janela nova"
      - "depois do undoDeadline a marca é permanente: nenhum caminho a remove"
      - "nunca guarda dado pessoal além dos ids"
    relationships:
      - { to: Bot, cardinality: "0..1:1", direction: "BotDeletion -> Bot" }

  - name: Bot
    owner: Bots
    description: O bot existente (sem mudança de forma). A versão do bot é a base da atualização condicional entre excluir, desfazer, comandos e ciclo.
    attributes:
      - { name: botId, type: uuid, required: true, unique: true }
      - { name: tenantId, type: uuid, required: true }
      - { name: market, type: enum, required: true, allowed: [PAPER, REAL] }
      - { name: state, type: enum, required: true, allowed: [DRAFT, VALIDATED, ACTIVE, PAUSED, CLOSING_PENDING, STOPPED], constraints: "a máquina de estados não muda (ADR-002)" }
      - { name: currentLimitsVersion, type: integer, required: false, constraints: "ausente só em rascunho que nunca gravou limites" }
      - { name: version, type: integer, required: true, constraints: "cresce a cada gravação do bot, inclusive marcar e desfazer a exclusão" }
    constraints:
      - "um bot marcado como excluído não roda ciclo, não aparece na lista nem nas contagens e responde 404 na leitura pelo id"
    relationships:
      - { to: BotDeletion, cardinality: "1:0..1" }

  - name: DeletionResult
    owner: Bots
    description: A resposta da exclusão (contrato C2).
    attributes:
      - { name: outcome, type: enum, required: true, allowed: [MARKED, HARD_DELETED] }
      - { name: undoDeadline, type: instant, required: false, constraints: "presente só com MARKED; o mesmo valor da marca" }
    relationships: []

  - name: DeletionRefusal
    owner: Bots
    description: O motivo de uma exclusão recusada, devolvido no ProblemDetail e gravado na auditoria.
    attributes:
      - { name: code, type: enum, required: true, allowed: [BOT_DELETE_NOT_ALLOWED, REAL_DELETE_NOT_AVAILABLE] }
      - { name: reason, type: enum, required: true, allowed: [STATE_ACTIVE, STATE_PAUSED, STATE_CLOSING_PENDING, OPEN_POSITION, REAL_NOT_AVAILABLE] }
      - { name: state, type: enum, required: true, allowed: [DRAFT, VALIDATED, ACTIVE, PAUSED, CLOSING_PENDING, STOPPED] }
      - { name: openPositions, type: integer, required: true, min: 0, constraints: "posições PAPER abertas ou com fechamento pendente; 0 quando não se aplica" }
    relationships: []

  - name: DeletionKind
    owner: Bots
    description: O que uma exclusão faria agora, mostrado na lista e na tela do bot para o diálogo abrir a variante certa (C5).
    attributes:
      - { name: value, type: enum, required: true, allowed: [HARD_DELETE, MARK, REFUSED] }
    constraints:
      - "calculado na leitura, nunca gravado; a exclusão confere tudo de novo sob a trava"
    relationships: []

  - name: PnlBotLine
    owner: Pnl
    description: A linha por bot do P&L (existente), com dois campos novos para o bot excluído.
    attributes:
      - { name: deletedAt, type: instant, required: false, constraints: "presente só no bot marcado como excluído" }
      - { name: linkable, type: boolean, required: true, default: true, constraints: "false no bot excluído" }
    relationships:
      - { to: BotDeletion, cardinality: "N:0..1", direction: "lida pela consulta do diretório de bots" }
```

## Resumo

- **BotDeletion** é a única entidade nova. Ela guarda a marca, a janela do desfazer e o estado do bot no momento da exclusão. Desfazer apaga a marca. Ninguém mais grava nela.
- **Bot** não muda de forma. A coluna `version`, que já existe, decide quem vence quando excluir disputa com outro comando ou com o ciclo.
- **DeletionResult**, **DeletionRefusal** e **DeletionKind** são valores de resposta, sem tabela.
- **PnlBotLine** ganha `deletedAt` e `linkable`, como manda o contrato C2.
- O rascunho apagado de verdade some junto com as linhas que dependem dele (seleção e registro da criação, por cascata). O ledger não é tocado, porque um rascunho apagado nunca tem ordem.
