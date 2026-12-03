# Especificação Funcional — U2 u2-bot-deletion

Base: `inception/units-generation/unit-of-work.md` (U2), `inception/user-stories/stories.md` (US2.1, US2.2, US2.3, US2.4, US2.5, US2.6, US3.1 e US3.2; a US2.3 é dividida com a U4), `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C2, C8), `inception/refined-mockups/` e `functional-design-questions.md` (Q1 a Q5). As entidades estão em `entities.md` e as regras em `rules.md`, que são a fonte da verdade delas. Este arquivo é a fonte da verdade dos fluxos e das transições.

## 1. Fluxos

### F1 — Excluir bot (DELETE /api/v1/bots/{botId})

1. A API lê o tenant e a pessoa do contexto de autenticação e exige `Idempotency-Key`. Uma chave com resposta guardada devolve essa resposta antes de qualquer leitura do bot (BR1.7). Só respostas de sucesso ficam guardadas.
2. Procura o bot da pessoa pelo id, marcado ou não.
   - Se não acha, pergunta à `BotOwnership` se o id é de outra conta. Se for, grava `TENANT_MISMATCH`. Nos dois casos, responde 404 `BOT_NOT_FOUND` (BR5.1, BR5.2, BR2.4).
3. Se o bot já tem `BotDeletion`, responde 200 `MARKED` com o `undoDeadline` existente, sem efeito novo (BR2.3).
4. Tenta a trava do bot sem esperar, por um caminho novo ao lado da trava atual que espera 2 s. Se estiver travado, ou se o `If-Match` (quando vem) não bater com a versão lida sob a trava, responde 409 `BOT_CONFLICT` (BR2.2). Só depois da trava reserva a `Idempotency-Key`, na mesma transação (BR1.7).
5. Sob a trava, confere de novo a marca (passo 3) e:
   - bot REAL → recusa `REAL_DELETE_NOT_AVAILABLE` (BR1.4);
   - estado `ACTIVE`, `PAUSED` ou `CLOSING_PENDING` → recusa `BOT_DELETE_NOT_ALLOWED` com o estado (BR1.2);
   - conta PAPER com posição `OPEN` ou `CLOSE_PENDING` → recusa `BOT_DELETE_NOT_ALLOWED` / `OPEN_POSITION` com a quantidade (BR1.2).
   - Toda recusa desfaz a transação inteira (inclusive a reserva da chave). Depois do rollback, numa transação própria, grava `BOT_DELETE_REFUSED` e conta na métrica (BR1.6). O `TENANT_MISMATCH` do passo 2 segue a mesma ordem.
6. Se o bot é `DRAFT` sem versão de limites e sem ordem, apaga o bot (cascata da seleção e do registro da criação), grava `BOT_HARD_DELETED` e responde 200 `HARD_DELETED` (BR1.3, BR2.7).
7. Senão, grava a `BotDeletion` (`undoDeadline` = agora + 15 s), aumenta a versão do bot, grava `BOT_DELETED` e responde 200 `MARKED` com o `undoDeadline` (BR2.1, BR2.7).
8. Os passos 5 a 7 rodam numa única transação. O ledger não é tocado (BR2.5), nem dados pessoais (BR2.6).

### F2 — Desfazer (POST /api/v1/bots/{botId}/deletion/undo)

1. Mesmo começo do F1 (passos 1 e 2), com 404 auditado para outra conta (BR5.1, BR5.2).
2. Bot da pessoa sem marca → 200 sem efeito (BR3.4).
3. Tenta a trava do bot sem esperar; travado → 409 `BOT_CONFLICT` (BR2.2).
4. Sob a trava, se agora > `undoDeadline`, desfaz a transação, responde 409 `UNDO_WINDOW_EXPIRED` e grava `BOT_UNDO_REFUSED` depois do rollback, em transação própria (BR3.1, BR1.6).
5. Senão, apaga a `BotDeletion`, aumenta a versão, grava `BOT_DELETION_UNDONE` e responde 200 com o bot (BR3.2, BR3.3).

### F3 — Comandos e ciclo diante da marca

1. Comandos de escrita (`PUT /draft`, `POST /commands/{command}`, `POST /limits`, `PUT /selection`) travam o bot como hoje. Se encontram a marca, respondem 409 `BOT_CONFLICT` sem gravar (BR4.3).
2. Leituras do bot pelo id respondem 404 sem auditoria para o próprio bot excluído (BR4.2). A lista e as contagens de produto ignoram os excluídos (BR4.1). O fluxo de privacidade continua contando e anonimizando os bots marcados, e a marca segue o bot (BR2.8).
3. O despacho dos ciclos não escolhe bots marcados. Um ciclo já despachado que encontra a marca ao travar o bot é pulado, sem decisão, ordem nem linha de ciclo, e conta como ciclo pulado (BR4.4).
4. Enquanto um ciclo ou comando segura a trava, a exclusão recebe 409 (passo 4 do F1). Quem grava primeiro vence (BR2.2).

### F4 — P&L com bot excluído

1. O diretório de bots do P&L traz `deletedAt` para os bots marcados.
2. A linha por bot de um excluído com ordem traz `deletedAt` e `linkable: false`. A de um excluído sem ordem é omitida (BR6.1, BR6.2).
3. Os totais por modo não mudam e continuam conferindo com o ledger do modo; PAPER e REAL nunca são somados (BR6.3).
4. O 404 auditado das leituras do P&L passa a usar `bots.api.BotOwnership` (BR5.2).

### F5 — Telas

1. **Lista (M7) e tela do bot:**
   - Cada bot traz `deletionKind` (`HARD_DELETE`, `MARK` ou `REFUSED`), calculado na leitura.
   - "Excluir" abre a variante do diálogo M5 correspondente (BR7.1).
2. **Confirmar:**
   - O botão mostra "Excluindo…".
   - Sucesso `MARKED`: aviso "Desfazer" na lista. Pela tela do bot, navega antes para a lista.
   - Sucesso `HARD_DELETED`: fecha, sem aviso (BR7.2).
   - 409 `BOT_CONFLICT`: "Este bot mudou enquanto você confirmava. Atualize e tente de novo."
   - 409 de recusa: troca para "Ainda não dá para excluir".
   - 404 logo depois de um sucesso: "já excluído" (BR7.3).
3. **"Ainda não dá para excluir":**
   - `ACTIVE` ou `PAUSED`: oferece "Parar o bot".
   - `CLOSING_PENDING`: diz que as posições estão sendo encerradas automaticamente e quantas faltam, sem botão de ação (BR1.5).
   - `STOPPED` com `OPEN_POSITION` (só depois da anonimização da conta): diz que o bot tem N posições abertas que não podem ser encerradas por esta tela, sem botão de ação (BR1.5).
   - REAL: diz que a exclusão de bot REAL ainda não está disponível.
4. **Aviso "Desfazer" (M7):**
   - Fica 10 s, pausa com foco ou mouse, e uma exclusão nova o substitui.
   - Sair da lista encerra o aviso (Q5).
   - Desfazer que chega tarde: "Não foi possível desfazer: o tempo acabou." (BR3.1, BR7.2)
5. **P&L (M8):** a linha "Excluído" mostra a data no fuso da pessoa e não tem link (BR6.1).
6. **"Bot não encontrado" (M11):** abre em todo 404 da tela do bot (BR7.4).

## 2. Transições

A máquina de estados do bot não muda (ADR-002). A marca é ortogonal ao estado:

| De | Evento | Para | Regra |
|---|---|---|---|
| sem marca (`DRAFT` sem limites e sem ordem) | excluir | bot apagado | BR1.3 |
| sem marca (`DRAFT`, `VALIDATED`, `STOPPED`, sem posição) | excluir | marcado | BR2.1 |
| sem marca (`ACTIVE`, `PAUSED`, `CLOSING_PENDING`, com posição, ou REAL) | excluir | sem marca (recusa) | BR1.2, BR1.4 |
| marcado, agora ≤ `undoDeadline` | desfazer | sem marca | BR3.2 |
| marcado, agora > `undoDeadline` | desfazer | marcado para sempre (recusa) | BR3.1 |
| marcado | excluir | marcado (sem efeito) | BR2.3 |
| marcado | comando ou ciclo | marcado (409 ou ciclo pulado) | BR4.3, BR4.4 |

```mermaid
stateDiagram-v2
  [*] --> SemMarca
  SemMarca --> Apagado: excluir DRAFT sem limites e sem ordem
  SemMarca --> Marcado: excluir DRAFT, VALIDATED ou STOPPED sem posição
  SemMarca --> SemMarca: recusa (estado, posição ou REAL)
  Marcado --> SemMarca: desfazer até undoDeadline
  Marcado --> Permanente: undoDeadline passou
  Apagado --> [*]
```

Texto alternativo: o bot começa sem marca. A exclusão o apaga (rascunho sem limites e sem ordem), o marca (rascunho, validado ou parado, sem posição) ou é recusada. Um bot marcado volta a ficar sem marca se desfeito até o prazo; depois do prazo, a marca é permanente.

## 3. Modelo de dados (derivado de `entities.md`)

```mermaid
erDiagram
  BOT ||--o| BOT_DELETION : "tem no máximo uma marca"
  BOT ||--o| BOT_CREATION_FACT : "registro da criação (U1)"
  BOT ||--o{ PNL_BOT_LINE : "linhas do P&L do modo"
  BOT_DELETION {
    uuid botId
    uuid tenantId
    instant deletedAt
    instant undoDeadline
    enum stateBeforeDeletion
    enum market
    uuid actorUserId
  }
```

Texto alternativo: cada bot tem no máximo uma marca de exclusão, no máximo um registro da criação e várias linhas no P&L do seu modo.

## 4. Resumo das regras (derivado de `rules.md`)

- **BR1.x:**
  - exclui só bot próprio em `DRAFT`, `VALIDATED` ou `STOPPED`, sem posição;
  - apaga de verdade só o rascunho sem limites e sem ordem;
  - recusa REAL até a U4;
  - sem "Encerrar posições" no PAPER;
  - toda recusa é auditada depois do rollback, em transação própria;
  - só o sucesso fica guardado sob a `Idempotency-Key`.
- **BR2.x:** a marca vive só em `BotDeletion`; a trava sem espera dá 409 a quem perde; a repetição não tem efeito; ledger e dados pessoais ficam intactos; o fluxo de privacidade enxerga os bots marcados; tudo é auditado.
- **BR3.x:** o desfazer vale até 15 s no servidor, devolve o bot igual, é auditado e, repetido, não tem efeito.
- **BR4.x:** lista e contagens sem excluídos; 404 do próprio excluído sem auditoria; 409 nos comandos; nenhum ciclo.
- **BR5.x:** outra conta recebe 404, e a tentativa é auditada pela consulta de dono, com só três chamadores.
- **BR6.x:** a linha "Excluído" tem data e não tem link; o excluído sem ordem é omitido; os totais conferem com o ledger, sem somar modos.
- **BR7.x:** variantes do diálogo, aviso "Desfazer", "já excluído" e "Bot não encontrado".

## 5. Desvios e decisões em relação ao contrato C2

- **Sem rota de encerrar posições PAPER** (Q1). `POST /position-close-requests` e o `GET` do pedido ficam inteiros para a U4. Na U2, o PAPER já encerra as posições ao parar.
- **`deletionKind` (aditivo).** O campo novo vai nas linhas de `GET /api/v1/bots` e em `GET /api/v1/bots/{botId}`, para o diálogo abrir a variante certa sem uma rota nova.
- **Corpo das recusas.** As recusas 409 `BOT_DELETE_NOT_ALLOWED` e `REAL_DELETE_NOT_AVAILABLE` levam `reason`, `state` e `openPositions` no `ProblemDetail`, como extensões.
- **Desfazer sem marca.** O desfazer de um bot próprio sem marca responde 200 sem efeito (BR3.4), em vez de um 409 que o contrato não lista.
- **Comando sobre bot excluído.** Responde 409 `BOT_CONFLICT` (BR4.3). A leitura responde 404 (BR4.2).
- **Consulta de dono.** `ownedByAnotherTenant` sai do `pnl.api.BotDirectory` e vai para `bots.api.BotOwnership` (ADR-006). Com isso, o `pnl` passa a depender de `bots.api` só por essa consulta.

## 6. Histórias

Implementa a US2.1, a US2.2, a US2.3 na parte PAPER (a REAL é da U4), a US2.4, a US2.5, a US2.6, a US3.1 e a US3.2 de `inception/user-stories/stories.md`.

## Assumptions & Open Questions

- A posição PAPER `CLOSE_PENDING`, sem preço confiável, mantém o bot em `CLOSING_PENDING` até a tarefa existente fechá-la. A exclusão espera por isso. [assumption]
- O tratamento de uma posição REAL "sem rota de venda" (M6) fica para o Functional Design da U4. [assumption]
- Os nomes exatos das métricas novas seguem o padrão das existentes e são fixados no NFR Design. [assumption]
