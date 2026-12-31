# Especificação funcional: U4 `u4-account-standing`

Fontes: `unit-of-work.md`, `unit-of-work-story-map.md`, `stories.md`, `requirements.md`, `components.md`, `decisions.md`, `contract-summary.md` (C2, C4, C8, C9, C11, C12, C13) e `functional-design-questions.md`.

Histórias (`stories.md`): US3.1, US3.2 e US3.3 sem as telas, que são da U5; AC2.4.7; e as partes desta Unit em US7.1, US8.2 e US8.3.

Este arquivo manda nos fluxos, nos estados e na lista de rotas. A forma dos dados está em `entities.md`, e as decisões, em `rules.md`. Esta parte não tem tela.

## Fluxos

### F1. Completar o cadastro

1. A pessoa entra e aceita a política vigente. A situação da conta é "pendente" (BR3.1).
2. Envia nome, e-mail, país, data de nascimento e, se mora no Brasil, CPF.
3. A API confere nesta ordem:

| Passo | Conferência | Recusa | Muda a situação? |
|---|---|---|---|
| a | Cadastro ligado | `404`, sem ler o corpo | não |
| b | Endereço de rede dentro do limite (BR1.5) | `429` | não |
| c | Corpo e chave de repetição (BR1.4) | `400` ou `409` | não |
| d | Conta sem cadastro (BR1.1) | `409 REGISTRATION_ALREADY_COMPLETE` | não |
| e | Campos (BR1.2) | `422`, com todos os campos | não |
| f | Conta dentro do limite (BR1.5) | `429` | não |
| g | Idade (BR2.1) | `422 UNDERAGE` | fica recusada |
| h | CPF em outra conta (BR2.2) | `409 REGISTRATION_NOT_ACCEPTED` | fica recusada |

4. Aceito: cadastro, fim da recusa, evento e resposta nascem juntos (BR1.3). A conta fica ativa já na requisição seguinte.

Um envio repetido depois do sucesso, com a mesma chave, recebe a mesma resposta antes do passo d.

### F2. Recusar

1. A tentativa é desfeita por inteiro.
2. Uma segunda transação trava a conta e grava só o motivo e o evento (BR2.3).
3. Se outra aba completou o cadastro nesse meio-tempo, nada é gravado, e a resposta diz que ele já está completo.
4. Se a segunda transação falha, a resposta é `503` e a pessoa tenta de novo.
5. A partir da confirmação, nenhum bot da conta compra (BR5.8). As saídas continuam.

### F3. Passar pela trava de rotas

1. Rota pública ou do admin: não passa pela trava.
2. Carteira do bot e saques: passam sem ler a situação (BR4.2).
3. Sem o aceite vigente: a recusa de hoje (BR4.1).
4. Sair, renovar a sessão e textos legais: passam sem ler a situação.
5. Cadastro desligado: passa, sem leitura nova (BR7.2).
6. Rota da lista (BR4.3): passa sem ler a situação.
7. As demais: a situação é lida uma vez. Ativa: passa. Pendente ou recusada: `403`. Falha: `503` (BR4.5).

### F4. Decidir uma compra no PAPER

1. O ciclo trava a conta antes do bot (BR5.8).
2. O bot decide. Uma venda segue como hoje (BR5.6).
3. Uma compra chega à barreira. Repetida: a resposta de hoje. Conta recusada: `ACCOUNT_RESTRICTED`, e nenhuma ordem (BR5.1). Ativa ou pendente: as conferências de hoje.
4. Falha ao ler a situação: o ciclo é desfeito (BR5.7).

### F5. Decidir e executar uma compra no REAL

| Passo | Pergunta | Conta recusada |
|---|---|---|
| Barreira, no ciclo | os bots podem comprar? | recusada, sem reserva |
| Antes de reservar | os bots podem comprar? | decisão fechada com `ACCOUNT_RESTRICTED`, reserva devolvida |
| Assinatura pela pessoa | a pessoa pode assinar compra? | `403`; a ordem espera e vence |
| Antes de assinar, inclusive ao repetir uma assinatura que falhou | os bots podem comprar? | cancelada, reserva devolvida |
| Antes de enviar | os bots podem comprar? | cancelada, reserva devolvida |
| Já enviada | nenhuma | segue até o fim |

Com o cadastro pendente, só a linha "assinatura pela pessoa" recusa. Uma compra que o próprio sistema assina segue (BR5.2).

### F6. Assinar

1. A API acha a ordem na conta da pessoa. De outra conta: `404`.
2. Venda: como hoje.
3. Compra: com a conta ativa, como hoje; senão, `403` com o código da situação, tanto ao abrir quanto ao enviar (BR5.5).

### F7. Encerrar sem o cadastro

1. A pessoa para o bot, confere o que será vendido e pede o fechamento, ou usa "vender tudo e sacar".
2. As vendas são assinadas pelo sistema ou por ela, conforme o modo.
3. O SOL chega à carteira do bot, e ela saca para a carteira principal.
4. Em cada passo valem as travas de hoje do REAL (BR4.6).

### F8. Acompanhar pelo painel ao vivo

1. O canal só abre com a conta ativa.
2. Antes de cada envio, a situação é lida. Mudou, ou não pôde ser lida: o canal fecha sem enviar (BR4.7).

### F9. Ver as posições

1. Por bot: o modo e as quantidades (BR6.1).
2. Da carteira REAL: as quantidades por token (BR6.2).
3. Falha: `503`, nunca uma lista vazia (BR6.3).

### F10. Excluir a conta

1. A exclusão trava a conta, depois os bots (BR5.8).
2. Apaga a recusa junto com o cadastro (BR7.1).
3. Repetir a exclusão apaga de novo o que uma versão anterior tenha deixado.

## Rotas liberadas

Todos os caminhos começam por `/api/v1`.

| Grupo | Rotas | Lê a situação? |
|---|---|---|
| Sempre | `GET real/bot-wallet`; `GET` e `POST real/bot-wallet/withdrawals`; `GET real/bot-wallet/withdrawals/{id}` | não, nem o aceite |
| Sessão e textos | `POST auth/logout`; `POST auth/refresh`; `GET legal/**` | não |
| Comuns | `POST terms/acceptances`; `GET` e `POST privacy/requests`; `GET privacy/requests/{id}`; `GET account-standing` | sim |
| Cadastro | `POST registration` | sim |
| Ver, para sair | `GET bots`; `GET bots/{id}`; `GET bots/{id}/positions`; `GET bots/{id}/trades`; `GET real/positions`; `GET real/orders`; `GET real/orders/{id}`; `GET real/conditional-orders` | sim |
| Sair | `POST bots/{id}/commands/stop`; `GET bots/{id}/position-close-requests/preview`; `POST bots/{id}/position-close-requests`; `GET bots/{id}/position-close-requests/{id}`; `GET` e `POST real/orders/{id}/signing-session`; `POST real/orders/{id}/reject`; `POST real/liquidations`; `DELETE real/conditional-orders/{id}` | sim |

Fechadas de propósito, por não serem necessárias para sair: a tela Conta, o painel ao vivo, o P&L, o scanner, criar, mudar ou retomar um bot, criar ou assinar uma saída automática nova e mudar o modo do REAL.

## Situação da conta

```mermaid
stateDiagram-v2
  [*] --> Pendente: conta sem cadastro
  [*] --> Ativa: conta criada com cadastro
  Pendente --> Ativa: cadastro válido
  Pendente --> Recusada: menor de 18 ou CPF em outra conta
  Recusada --> Recusada: nova recusa
  Recusada --> Ativa: cadastro válido
  Ativa --> [*]: exclusão
  Pendente --> [*]: exclusão
  Recusada --> [*]: exclusão
```

Texto do diagrama: uma conta sem cadastro começa pendente. Um cadastro válido a torna ativa. Uma recusa a deixa recusada, e um cadastro válido depois a torna ativa. A exclusão apaga tudo em qualquer situação. Com o cadastro desligado, toda conta é tratada como ativa.

| Situação | Usa o produto | Bots compram | Pessoa assina compra | Saídas e saque |
|---|---|---|---|---|
| Ativa | sim | sim | sim | sim |
| Pendente | não | sim | não | sim |
| Recusada | não | não | não | sim |

## Entidades (derivado de `entities.md`)

```mermaid
erDiagram
  ACCOUNT ||--o| USER_REGISTRATION : "tem"
  ACCOUNT ||--o| REGISTRATION_REFUSAL : "tem"
  ACCOUNT ||--o{ REAL_ORDER : "tem"
  REGISTRATION_REFUSAL {
    uuid userId
    uuid tenantId
    text reason
    instant refusedAt
  }
  USER_REGISTRATION {
    uuid userId
  }
  REAL_ORDER {
    text side
    text failureCode
  }
```

Texto do diagrama: uma conta tem no máximo um cadastro e no máximo uma recusa, nunca os dois, e pode ter várias ordens REAL.

## Regras (derivado de `rules.md`)

| Grupo | Regras | Fluxos |
|---|---|---|
| Completar | BR1.1 a BR1.5 | F1 |
| Recusa | BR2.1 a BR2.5 | F1, F2 |
| Situação | BR3.1 a BR3.3 | F1, F3 |
| Trava de rotas | BR4.1 a BR4.7 | F3, F7, F8 |
| Compras e assinaturas | BR5.1 a BR5.8 | F2, F4, F5, F6, F10 |
| Posições | BR6.1 a BR6.3 | F9 |
| Exclusão, chave e contagem | BR7.1 a BR7.3 | F3, F10 |
| Entrega | BR8.1 a BR8.3 | fechamento da Unit |

## Mudanças em relação ao desenho anterior

- A recusa por idade também conta no limite de 5 por hora da conta. O contrato contava só a tentativa que chega ao CPF [Q3].
- No limite por endereço de rede conta todo envio, como a U1 já faz na conferência do convite.
- Com o cadastro desligado, o ciclo não trava a conta. O contrato previa a trava desde a U4; sem recusa nem bloqueio possíveis, ela não protege nada. A U7 a liga quando o bloqueio existir.
- No REAL, a barreira dentro do ciclo usa a trava da conta tomada no começo do ciclo, e não uma nova depois da trava da pessoa. A conferência antes de reservar segue a ordem do contrato.
- A exclusão da conta passa a travar a conta antes da carteira do bot e dos bots. Sem isso, uma exclusão poderia esperar por um ciclo ou pela fila de ordens, e eles por ela.
- O contrato dizia que nenhuma compra seria assinada depois da recusa. O pedido de assinatura sai sem trava, então a garantia é que nenhuma é aprovada nem enviada (BR5.8).
- `ACCOUNT_RESTRICTED` entra também nos motivos com que a fila fecha uma decisão.
- O "Onde muda" da U4 não citava `apps/web`. O contrato do convidado muda, então os tipos gerados e o texto do motivo novo entram nesta parte, sem tela nova.

## Pontos da revisão

A revisão deu o desenho como pronto, com dois pontos maiores e cinco menores, todos corrigidos: ordem das travas com a carteira do bot, compra assinada depois da recusa, ordem do limite, motivo na fila, volta para a versão anterior, tela Conta antes do aceite e o critério dos testes por risco.

## Suposições

- Numa volta para a versão anterior da API, ela não conhece `ACCOUNT_RESTRICTED`: as listas de recusas e de ordens REAL de uma conta recusada podem falhar nela. Saque, vendas e ciclos não dependem dessas listas. A volta começa por desligar a chave, e o runbook avisa.
- As telas chegam na U5. Até lá, com o cadastro desligado fora do teste, nenhum convidado é afetado.
- No ambiente de teste, onde o cadastro fica ligado, todas as contas dos specs de hoje já têm cadastro desde a U1.
- Como a situação é declarada pela própria pessoa, quem foi recusado por idade pode informar outra data. A auditoria guarda as duas tentativas, sem as datas.
