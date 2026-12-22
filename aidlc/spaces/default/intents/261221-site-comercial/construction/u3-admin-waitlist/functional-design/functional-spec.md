# Especificação funcional: U3 `u3-admin-waitlist`

A U3 dá ao fundador a tela "Lista de espera" no admin: ver os pedidos de convite, emitir o convite de um pedido e apagar um pedido. Implementa US4.1, US4.2 e US4.3 (`stories.md`). O resumo de visitas no topo da tela é da U6.

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `contract-summary.md` (C3, C5, C6), `mockups.md` (T6, T7) e `interaction-spec.md`. As decisões ficam em `rules.md`, e os dados em `entities.md`.

## Fluxos

### F1. Abrir a lista

1. O fundador escolhe "Lista de espera" no menu (BR4.8).
2. A tela mostra o carregamento e pede a primeira página.
3. A API confere a sessão e o papel (BR1.1) e devolve os pedidos mais antigos primeiro, cada um com a data de apagamento (BR1.2, BR1.3).
4. A tela mostra a tabela com E-mail, Pedido em, Apagado em e Ações, ou o texto de lista vazia (BR1.4, BR1.5).
5. Se há mais pedidos, "Carregar mais" acrescenta a página seguinte.
6. Se a leitura falha, a tela mostra o erro e "Tentar de novo" (BR1.4).

### F2. Emitir o convite na tela

1. O fundador clica em "Emitir convite" numa linha. A tela gera uma chave de repetição e abre o diálogo com o e-mail e o aviso (BR2.6).
2. Ele escolhe o tenant e a validade e confirma. Um campo inválido é apontado sem chamar a API.
3. O diálogo fica em andamento (BR4.1) e chama F3.
4. Conforme a resposta:
   - **Emitido com o código**: a linha sai da lista por trás do diálogo, e ele mostra o link uma vez e o e-mail.
   - **Emitido sem o código, ou conflito de chave depois de uma tentativa sem resposta**: a linha sai, e o diálogo avisa que o link não pode mais ser mostrado (BR2.7).
   - **Pedido já saiu**: segue BR4.3.
   - **Recusa ou falha**: mensagem no diálogo; a linha fica (BR4.2).
5. Ao fechar, o foco segue BR4.4.

Fechar sem copiar o link não tem volta: o fundador revoga o convite em "Convites" e emite outro por lá.

### F3. Emitir o convite na API

1. Conferir a sessão e o papel (BR1.1), a chave de repetição e a forma do corpo.
2. Abrir a transação e procurar a chave. Se ela já tem resposta para o mesmo conteúdo, devolver o convite sem o código e terminar (BR2.5).
3. Conferir se o pedido está na lista e dentro do prazo e apagá-lo. Se não está, recusar com 404 (BR2.2, BR2.3).
4. Emitir o convite pela interface do Identity (BR2.4). Uma recusa desfaz o passo 3.
5. Registrar a auditoria (BR4.5) e guardar a resposta sem o código.
6. Concluir a transação e só então devolver o convite com o código.

O contrato C6 descreve "emite e apaga". A ordem aqui é apagar e depois emitir, na mesma transação: o resultado é o mesmo, e duas emissões do mesmo pedido ficam em fila no apagamento.

### F4. Apagar um pedido

1. O fundador clica em "Apagar", e o diálogo pede a confirmação (BR3.1).
2. Ao confirmar, a API confere o papel e a chave e, numa transação, apaga, audita e guarda a resposta (BR3.2).
3. Com sucesso, o diálogo fecha, a linha sai, a tela anuncia "Pedido apagado." e o foco segue BR4.4.
4. Pedido que já saiu segue BR4.3; outra falha segue BR4.2.

### F5. Ação sem resposta

1. A conexão cai, ou passam 30 segundos, e a tela não sabe se a ação concluiu.
2. O diálogo diz que não foi possível confirmar e que é seguro tentar de novo.
3. Tentar de novo sem mudar nada repete a mesma chave e o mesmo conteúdo:
   - se a primeira não concluiu, a ação acontece agora;
   - se o apagamento concluiu, a resposta é de sucesso;
   - se a emissão concluiu, a resposta vem sem o código e vale BR2.7.
4. Se ele muda o tenant ou a validade antes de tentar e a primeira concluiu, a API responde com conflito, e vale BR2.7.
5. Se ele fecha o diálogo, a lista é lida de novo.

## Estados

### Pedido

| De | Evento | Para |
|---|---|---|
| Na lista | Convite emitido (BR2.1) | Apagado; existe um convite PENDING |
| Na lista | Apagado à mão (BR3.2) | Apagado |
| Na lista | Completa 90 dias | Fora da lista; a limpeza da U1 apaga em até 1 hora |
| Na lista | Emissão recusada ou desfeita | Na lista, com a mesma data |
| Fora da lista, ainda não limpo | Apagado à mão | Apagado |
| Fora da lista ou apagado | Emissão | Sem mudança; 404 |

### Diálogo de convite

```mermaid
stateDiagram-v2
  [*] --> Preenchendo
  Preenchendo --> Emitindo: confirma com campos válidos
  Preenchendo --> [*]: cancela
  Emitindo --> ComLink: convite com código
  Emitindo --> SemLink: convite sem código ou conflito
  Emitindo --> Preenchendo: recusa ou falha, com mensagem
  Emitindo --> [*]: pedido já saiu
  ComLink --> [*]: fecha
  SemLink --> [*]: fecha
```

Texto do diagrama: o diálogo começa no preenchimento e pode ser cancelado. Ao confirmar, passa a "emitindo". Daí vai para o link, para o aviso de link perdido, de volta ao preenchimento com uma mensagem, ou fecha se o pedido já saiu. As duas telas finais só fecham. O conflito só leva a "sem link" depois de uma tentativa sem resposta; em outro caso é uma falha comum.

O diálogo de apagar tem três estados: confirmando, apagando e fechado. Uma falha volta para confirmando, com a mensagem.

## Cenários de conferência

| # | Cenário | Resultado esperado |
|---|---|---|
| S1 | Emissão com tenant inativo | 422; o pedido continua, com a mesma data; nenhum convite nem auditoria de emissão |
| S2 | Falha ao auditar durante a emissão | Nada muda |
| S3 | Duas emissões simultâneas do mesmo pedido, com chaves diferentes | Um convite; a outra recebe 404 |
| S4 | Emitir e apagar o mesmo pedido ao mesmo tempo | Só uma das duas acontece |
| S5 | A mesma chave duas vezes na emissão | O mesmo convite; a segunda resposta sem o código; um registro de cada ação |
| S6 | A mesma chave com outro pedido ou outra validade | 409; nada muda |
| S7 | Pedido com 90 dias completos, antes da limpeza | Fora da lista; emissão dá 404; apagar à mão funciona |
| S8 | Convidado ou sem sessão nas três rotas | 403 ou 401, sem dado |
| S9 | Trava do pedido público desligada | As três rotas do admin funcionam |
| S10 | E-mail com marcação ou caractere de controle gravado direto no banco | Aparece como texto; o caractere de controle vira "�" |
| S11 | Apagar a linha do meio, a última e a única | Foco na seguinte, na anterior e no título |
| S12 | Emissão concluída com a resposta perdida, e nova tentativa | Aviso de link perdido, com o e-mail |
| S13 | Procurar o e-mail em log, auditoria, erros, resposta guardada e convite | Não aparece |
| S14 | Tela em 360 px, nos dois temas | Só a tabela rola para o lado |

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
  INVITE_REQUEST ||--|| WAITLIST_ITEM : "aparece como"
  INVITE_REQUEST ||..o| INVITE : "vira, e é apagado"
  INVITE_REQUEST ||..o{ AUDIT_EVENT : "identificador em"
  INVITE_REQUEST {
    uuid requestId
    text normalizedEmail
    instant requestedAt
  }
  WAITLIST_ITEM {
    uuid requestId
    text email
    instant requestedAt
    instant deleteBy
  }
  INVITE {
    uuid inviteId
    uuid tenantId
    instant expiresAt
    text status
  }
  AUDIT_EVENT {
    text action
    text target
    instant occurredAt
  }
```

Texto do diagrama: cada pedido aparece na tela como um item da lista. Ao virar convite, o pedido é apagado e o convite não guarda referência a ele. A auditoria guarda só o identificador do pedido.

## Regras (derivado de `rules.md`)

| Regras | Assunto |
|---|---|
| BR1.1 a BR1.6 | Quem vê, ordem, data de apagamento, situações da lista, e-mail como texto, 360 px |
| BR2.1 a BR2.7 | Emissão com apagamento, um convite por pedido, regras do convite, repetição, diálogo, link perdido |
| BR3.1, BR3.2 | Confirmação e apagamento à mão |
| BR4.1 a BR4.8 | Ação em andamento, falha, pedido que já saiu, foco, auditoria, sigilo do e-mail, contrato, menu |

## Diferenças das telas desenhadas

| Desenho | Aqui | Motivo |
|---|---|---|
| "‹ Anterior", "Página 1", "Próxima ›" (T6) | "Carregar mais" | FR4.2 pede a paginação das outras listas do admin, que é essa |
| "Conta (tenant)" e validade em lista (T7) | "Tenant" e validade em horas | FR4.4 pede o diálogo de hoje |
| Sem aviso para o link perdido | Aviso de BR2.7 | Sem ele, o diálogo mostraria um link vazio |
| Foco na linha seguinte | Se a última linha saiu, foco na anterior | AC4.2.5 e AC4.3.4 não dizem o que fazer nesse caso |

## O que a U6 recebe

A tela tem um lugar no topo, antes da lista, para o resumo. O carregamento e a falha do resumo não afetam a lista. Emitir ou apagar não muda o total diário de pedidos.

## Suposições

- Depois da emissão, o fundador manda o link pela própria caixa de e-mail; o admin não envia nada.
- O volume é pequeno (dezenas a poucas centenas de pedidos), então a tela não tem busca nem filtro, que nenhum requisito pede.
