# Plano de Bolts — Excluir bot e descoberta automática

Base: `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md`, `inception/user-stories/stories.md`, `inception/contract-design/contract-summary.md`, `inception/practices-discovery/team-practices.md` e `delivery-planning-questions.md` (Q1 a Q6).

Um **Bolt** é uma passada de construção sobre um pedaço do trabalho que termina em algo que roda. Aqui há um Bolt por Unit (Q3), construídos um por vez (Q4), cada um fechado pelo ponto de controle da Unit antes do seguinte. A **fatia fina de ponta a ponta** (walking skeleton) é o primeiro Bolt: a menor versão que atravessa o sistema inteiro, construída antes do resto para provar que as peças se conectam.

Verificação de cada Bolt: `bash scripts/verify-checkpoint.sh` (roda o `verify.sh` local; se a máquina não aguentar, vale o run verde do `ci` do mesmo commit).

## B1 — U1 `u1-discovery-paper` (walking skeleton)

- **Units:** U1.
- **Pronto quando:**
  - um bot PAPER criado sem mint nem regra roda o ciclo com o filtro padrão v1 (adaptador de mercado simulado), faz uma ordem PAPER e mostra filtros e tokens do último ciclo;
  - a recusa de bot REAL com seleção vazia continua (teste);
  - testes da seleção escritos antes do código, verdes; regra ArchUnit do `discovery` e do `decision.api`; métricas da descoberta;
  - spec `zz-` novo no `verify.sh` e `bash scripts/verify-checkpoint.sh` verde; cobertura de 80% mantida.
- **O que prova:** que a descoberta automática funciona de ponta a ponta sem mint nem regra, e que a seleção nunca escolhe token `unknown` nem passa de 10.
- **Demo:** no navegador, criar "Descoberta automática" no assistente, esperar um ciclo e ver na tela do bot os tokens do ciclo e a primeira ordem PAPER.

## B2 — U2 `u2-bot-deletion`

- **Units:** U2.
- **Pronto quando:**
  - excluir, apagar rascunho, desfazer em 10 s, 404 auditado de outra conta, exclusão mútua com ativar, editar e ciclo, lista e P&L com o bot excluído, encerrar posições PAPER;
  - exclusão de bot REAL recusada até B5 (teste);
  - ledger idêntico antes e depois das exclusões (teste); testes das regras de exclusão escritos antes do código.
- **O que prova:** que excluir limpa a lista sem tocar no dinheiro nem no histórico.
- **Demo:** excluir um bot PAPER parado, desfazer, excluir de novo e ver a linha "Excluído" no P&L.

## B3 — U5 `u5-admin-filter`

- **Units:** U5.
- **Pronto quando:** tela do filtro padrão no admin com mínimos, confirmação ao afrouxar com recontagem no servidor (409 se mudou), histórico de versões, consulta das metas do beta, alerta de 24 horas sem token e verificação da amostra gravada do CoinGecko (pelo menos 1 token passa no filtro v1).
- **O que prova:** que o filtro pode ser ajustado com segurança e que a fonte real alimenta a descoberta antes dos convites.
- **Demo:** afrouxar a liquidez no admin, ver a confirmação com os bots afetados e o próximo ciclo usando a versão nova.

## B4 — U3 `u3-real-discovery`

- **Units:** U3.
- **Pronto quando:** aceite do REAL na criação e na edição, lista de bloqueio aplicada na seleção do bot REAL, telas M3 e M10 com o aceite, tudo no validador local; REAL continua desligado por padrão (teste).
- **O que prova:** que um bot REAL só escolhe tokens sozinho depois do aceite e nunca compra token bloqueado.
- **Demo:** no ambiente local com o REAL ligado, criar bot REAL em descoberta com o aceite e ver um token bloqueado ficar de fora.

## B5 — U4 `u4-real-close-delete`

- **Units:** U4.
- **Pronto quando:** encerrar posições REAL com uma ordem por mint (chave `requestId` + mint, um pedido aberto por bot), permitido com kill switch e sem liberação, recusado com o REAL desligado; exclusão de bot REAL só parado e sem posição; testes de estados e idempotência escritos antes do código; nenhuma segunda transação ao repetir.
- **O que prova:** que o usuário sempre consegue sair das posições de um bot REAL e excluir o bot sem perder dinheiro de vista.
- **Demo:** no validador local, parar um bot REAL com posição, encerrar, ver as posições fecharem e excluir o bot.

## Assumptions & Open Questions

- A ordem entre B3 (U5) e B4 (U3) veio do desempate WSJF (ver `risk-and-sequencing-rationale.md`). [assumption]
