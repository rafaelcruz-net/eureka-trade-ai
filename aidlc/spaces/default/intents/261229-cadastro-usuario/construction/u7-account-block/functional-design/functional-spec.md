# Especificação funcional: U7 `u7-account-block`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `decisions.md`, `contract-summary.md` (C2, C4, C6, C9, C10, C12, C13), `interaction-spec.md`, `mockups.md` e `functional-design-questions.md`.

Histórias (`stories.md`): US6.1, US6.2, US6.3 e a parte desta Unit em US5.1, US7.1, US8.2 e US8.3.

Este arquivo manda nos fluxos e nas telas. A forma dos dados está em `entities.md`, e as decisões, em `rules.md`.

## Fluxos

### F1. Bloquear

1. Em "Usuários", o admin aperta "Bloquear" na linha da pessoa. O diálogo diz que o saque continua e pede o motivo (BR6.2).
2. A API confere nesta ordem:

| Passo | Conferência | Recusa |
|---|---|---|
| a | Papel de administrador (BR1.1) | `403` |
| b | Corpo e chave de repetição (BR1.6) | `400` ou `409 IDEMPOTENCY_CONFLICT` |
| c | Motivo (BR1.3) | `422` |
| d | Conta travada e em uso (BR1.2) | `404` ou `503 LOCK_TIMEOUT` |
| e | Conta de convidado (BR1.2) | `409 ADMIN_ACCOUNT_NOT_BLOCKABLE` |
| f | Ainda não bloqueada (BR1.4) | `204`, sem gravar |

3. Bloqueio, evento e resposta são gravados juntos (BR1.5). A resposta é `204`.
4. Com o cadastro desligado, as duas rotas funcionam igual. O `404` de "cadastro desligado", que a entrada das rotas de usuários dá na correção, não vale para elas.
5. A partir daí, a pessoa só usa as saídas, e nenhum bot dela compra (BR3.3, BR4.1). Os bots continuam nos estados em que estavam.

### F2. Desbloquear

1. "Desbloquear" abre o diálogo, que avisa que os bots ficam pausados e pede o motivo.
2. As conferências são as do F1, sem o passo e: uma conta de administrador é `404`. Se a conta não está bloqueada, a resposta é `204`, sem gravar (BR2.3).
3. O bloqueio sai, os bots são pausados e o motivo e o evento são gravados, tudo junto (BR2.2).
4. A conta volta à situação que o cadastro dela tem agora (BR2.1).

### F3. A pessoa está com a conta bloqueada

1. Ela entra com a carteira, como sempre. O app lê a situação e abre "Sua conta está bloqueada" (BR7.1).
2. Se o bloqueio chega com a sessão aberta, a próxima ação fechada é recusada com `ACCOUNT_BLOCKED`. O app lê a situação de novo e abre a mesma página. O painel ao vivo fecha (BR3.6).
3. Dessa página ela saca, vende tudo, assina uma venda, cancela uma saída automática, vê e para os bots e faz pedidos sobre os dados.
4. Com uma versão nova dos termos por aceitar, o aceite vem antes, como hoje. Até lá, só a carteira e o saque (BR4.1).

### F4. Uma compra encontra o bloqueio

| Onde a compra está | O que acontece |
|---|---|
| Bot PAPER decide comprar | recusada na barreira, com `ACCOUNT_RESTRICTED` |
| Bot REAL decide comprar | recusada na avaliação ou na entrega; a reserva volta |
| Esperando a assinatura da pessoa | assinar é recusado; ela expira pelas regras de hoje |
| Assinada e não enviada | cancelada; a reserva volta |
| Enviada | segue até o fim |

Um ciclo que já tinha a conta travada quando o bloqueio chegou termina primeiro; o bloqueio espera por ele até 2 s.

### F5. A pessoa volta depois do desbloqueio

1. A próxima leitura da situação diz ativa, e o app abre completo. Se o cadastro está pendente ou recusado, ela vai para ele.
2. Cada bot aparece com "pausado pela administração; retome quando quiser", texto que já existe.
3. Ela retoma um por um (BR2.5).

### F6. Excluir uma conta bloqueada

1. A pessoa pede a exclusão, e o admin a atende, como hoje. Posição, saldo ou ordem em andamento a impedem, como hoje.
2. O bloqueio sai junto com o cadastro (BR5.1).
3. Com um convite novo e o mesmo CPF, a pessoa entra com uma conta nova e ativa (BR5.2).

## Telas

| Prancheta | Tela | Estados |
|---|---|---|
| 10 | App, `/conta-bloqueada`, "Sua conta está bloqueada" | com e sem venda a assinar, com e sem carteira do bot |
| 11, 19 a 22 | Telas de saída da U5 | faixa "Conta bloqueada: só saídas" |
| 14 | Admin, "Usuários" | linha bloqueada, filtro "Bloqueada", botões Bloquear e Desbloquear |
| 16 | Admin, diálogo de bloqueio | motivo, campo errado, salvando, falha |
| 16 | Admin, diálogo de desbloqueio | motivo, campo errado, salvando, falha |

As pranchetas mandam no visual, e `interaction-spec.md`, nos textos e no comportamento. O que elas não trazem e a tela precisa:

| Caso | Texto |
|---|---|
| Depois de bloquear | "Conta bloqueada." |
| Depois de desbloquear | "Conta desbloqueada. Os bots ficam pausados até a pessoa retomar." |
| Motivo vazio, longo ou com CPF | os textos do diálogo de correção |
| Conta que sumiu | "Esta conta não está mais na lista." |
| Conta de administrador | "Uma conta de administrador não pode ser bloqueada." |
| Bloqueada e sem dados do cadastro | "sem cadastro" |
| Sem o e-mail de suporte configurado | o link para a política, como na U5 |

A página da pessoa é privada: sai com `no-store`, como as demais. O app trata `ACCOUNT_BLOCKED` como as outras recusas por situação e lê a situação de novo. Nela, o foco vai ao título. Ela nunca mostra o formulário do cadastro. Cada página leva à certa: quem está bloqueado e abre a do cadastro vai para a do bloqueio; quem não está bloqueado e abre a do bloqueio vai para o painel ou, se pendente ou recusado, para a do cadastro.

## Vida do bloqueio

```mermaid
stateDiagram-v2
  [*] --> Livre: conta criada
  Livre --> Bloqueada: bloquear com motivo
  Bloqueada --> Bloqueada: bloquear de novo, sem mudança
  Bloqueada --> Livre: desbloquear com motivo e pausar os bots
  Livre --> [*]: exclusão da conta
  Bloqueada --> [*]: exclusão da conta
```

Texto do diagrama: a conta nasce livre. Bloquear a torna bloqueada, e bloquear de novo não muda nada. Desbloquear a torna livre e pausa os bots. A exclusão da conta encerra os dois casos. Livre quer dizer ativa, pendente ou recusada, conforme o cadastro.

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
  ACCOUNT ||--o| ACCOUNT_BLOCK : "tem"
  ACCOUNT ||--o| USER_REGISTRATION : "tem"
  ACCOUNT ||--o{ ADMIN_ACTION_REASON : "recebeu"
  ACCOUNT ||--o{ BOT : "é dona de"
  ACCOUNT_BLOCK {
    uuid userId
    uuid tenantId
    text reason
    uuid adminId
    instant blockedAt
  }
  ADMIN_ACTION_REASON {
    uuid reasonId
    uuid userId
    text action
    text reason
  }
  BOT {
    uuid botId
    text state
    text pauseReasons
  }
```

Texto do diagrama: uma conta tem no máximo um bloqueio e um cadastro. Pode ter vários motivos de ações do admin e vários bots.

## Regras (derivado de `rules.md`)

| Grupo | Regras | Fluxos |
|---|---|---|
| Bloquear | BR1.1 a BR1.6 | F1 |
| Desbloquear | BR2.1 a BR2.5 | F2, F5 |
| Situação bloqueada | BR3.1 a BR3.6 | F3, F4 |
| O que a pessoa pode fazer | BR4.1 a BR4.5 | F3 |
| Exclusão | BR5.1, BR5.2 | F6 |
| Admin e acompanhamento | BR6.1 a BR6.3 | F1, F2 |
| Telas da pessoa | BR7.1, BR7.2 | F3, F5 |
| Entrega | BR8.1 | fechamento da Unit |

## Mudanças em relação ao desenho anterior

- **R-04, no que faltava**: o bloqueio funciona com o cadastro ligado ou desligado. Por isso, a situação passa a ser lida do banco nos dois casos, e uma falha de leitura fecha as rotas e as compras nos dois [Q1]. A U4 não lia nada com o cadastro desligado.
- **Trava de quem compra**: pelo mesmo motivo, o ciclo e a entrega do REAL passam a travar a linha da conta também com o cadastro desligado.
- **Enviar o cadastro**: a U4 deixou essa rota aberta em qualquer situação. Ela passa a ser recusada para a conta bloqueada, também quando o bloqueio chega durante o envio (BR4.2).
- **Código próprio**: até a U6, uma conta bloqueada receberia o código de cadastro recusado. Passa a ser `ACCOUNT_BLOCKED`.
- **`BLOCKED` no contrato do admin**: entra na linha e no filtro, como a U6 deixou combinado.
- **Motivo com CPF**: recusado também aqui, pela regra da U6. O contrato limitava só o tamanho.
- **Página própria**: a U5 mostrava uma tela neutra, "Só saídas disponíveis", para uma situação sem tela. Ela deixa de ser usada.
- **Ordem das conferências**: o motivo é conferido antes de procurar a conta, porque não depende dela. O contrato não dizia a ordem.

## Pontos da revisão

A revisão deu o desenho como pronto, com um ponto maior e quatro menores. Quatro foram corrigidos: desbloquear quem nunca criou um bot, conferir o bloqueio também na mudança do cadastro, as rotas com o cadastro desligado e o endereço da página. O quinto virou a primeira suposição abaixo.

## Suposições

- Uma compra REAL criada antes do bloqueio e ainda não enviada pode seguir se o desbloqueio vier antes de ela ser cancelada ou expirar. O bot já está pausado, mas a ordem já existia. É o que acontece hoje em toda pausa, e a janela é a do prazo da ordem.

- Um bot pausado não decide vender. Depois do desbloqueio, a venda por decisão do bot, em PAPER e em REAL, só volta quando a pessoa o retoma; os stops e alvos do REAL já registrados continuam. É o que toda pausa faz hoje, e o FR7.7 pede a pausa.
- Durante o bloqueio, um bot pausado só pela perda do dia ainda volta a ativo à meia-noite, como hoje. Ele não compra, e o desbloqueio o pausa.
- A tela de desbloqueio não diz qual era a situação anterior: o diálogo fala em "situação em que estava".
- O admin não vê na tela o motivo do bloqueio em vigor. Nenhum requisito pede; o motivo fica no banco.
- Uma pessoa bloqueada que pede a exclusão pode voltar com um convite novo (FR8.2). Quem decide emitir o convite é o admin.
- Dois administradores agindo ao mesmo tempo na mesma conta são atendidos um de cada vez, pela trava da conta.
