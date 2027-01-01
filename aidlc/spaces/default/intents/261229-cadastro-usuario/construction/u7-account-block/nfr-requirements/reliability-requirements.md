# Requisitos de confiabilidade: U7 `u7-account-block`

Fontes: `requirements.md` NFR5 e NFR8, `functional-spec.md` F1 a F6, `rules.md`, `contract-summary.md` C9, C10 e C12 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR5.1 | Saque e leitura da carteira do bot | respondem com a conta bloqueada, combinada com kill switch, REAL desligado, cadastro pendente, recusado e desligado e novo aceite pendente | teste antes do código, com todas as combinações |
| NFR5.2 | Ações de saída | as do FR4.8 respondem bloqueada, nos três modos do REAL e no PAPER, com os limites dele: com o REAL desligado ou o kill switch, só o que o FR4.8 garante; antes do novo aceite, só carteira e saque | teste de cada ação, com o resultado esperado em cada caso |
| NFR5.3 | Situação ilegível | rota fechada é `503` e nada é comprado; saque, carteira e saídas seguem, com o cadastro ligado ou desligado | teste com a leitura falhando |
| NFR5.4 | Saídas durante um bloqueio ou desbloqueio | saque, fechamento, liquidação e saída automática não esperam a trava da conta. Podem esperar até 2 s a venda decidida num ciclo, que fica para o ciclo seguinte, e a renovação da sessão, que o app repete | teste de concorrência |
| NFR8.1 | Bloqueio e desbloqueio completos, ou nada | falha em qualquer gravação deixa bloqueio, bots, motivo, evento e resposta como estavam | teste antes do código, com falha em cada gravação |
| NFR8.2 | Compra contra bloqueio | confirmado o bloqueio, nenhuma compra é aprovada nem marcada como enviada, e nenhuma assinatura nova começa; uma já em andamento pode terminar, mas não é enviada | teste de concorrência nas duas ordens, PAPER e REAL, com o cadastro ligado e desligado |
| NFR8.3 | Desbloqueio contra ciclo e retomada | nenhum bot compra entre o desbloqueio e a pausa; nenhuma espera em círculo | teste de concorrência |
| NFR8.11 | Desbloquear quem nunca criou um bot | funciona, sem bot pausado | teste antes do código |
| NFR8.4 | Bloqueio contra exclusão e contra envio do cadastro | não sobra bloqueio depois da exclusão; nada que a pessoa envie do cadastro é gravado depois do bloqueio | teste de concorrência, nas duas ordens |
| NFR8.5 | Dois bloqueios, ou bloqueio e desbloqueio, ao mesmo tempo | um de cada vez, sem erro, com um evento por mudança | teste de concorrência |
| NFR8.6 | Espera pela trava | até 2 s; depois `503 LOCK_TIMEOUT`, nada muda e o admin tenta de novo. Com os ciclos no ritmo de produção, o bloqueio entra no limite; compras sem pausa poderiam atrasá-lo | teste com a linha travada e com ciclos seguidos de quatro bots da mesma conta |
| NFR8.7 | Banco compatível | a migração só acrescenta; a versão anterior cria conta, entra, exclui e saca com o banco novo | `MigrationsBackwardCompatIT` e teste da migração |
| NFR8.8 | Ligar e desligar o cadastro | o bloqueio continua nos dois sentidos | teste nos dois estados |
| NFR8.9 | Repetição do envio | mesma chave e mesmo corpo devolvem o mesmo `204`, sem bloquear de novo uma conta já liberada; outro corpo é `409` | teste antes do código |
| NFR8.10 | Exclusões feitas por uma versão anterior | a consulta do runbook acha também o bloqueio que sobrou, e repetir a exclusão o apaga | teste |

## Volta e recuperação

Desligar o cadastro não desbloqueia ninguém. Voltar a imagem, sim: a versão anterior não lê o bloqueio, e a pessoa volta a operar até a versão nova subir. Nada é apagado, e o bloqueio volta a valer com ela. O runbook manda listar antes as contas bloqueadas e, se for preciso segurar as compras, acionar o kill switch [Q5]. Durante uma troca de versão, o lado antigo, API ou worker, também não vê um bloqueio feito no novo: o runbook manda não bloquear enquanto a troca não termina, e conferir depois. Hoje nenhuma versão está publicada.

## Pontos da revisão

A revisão deu os requisitos como prontos, com um ponto maior e cinco menores, todos corrigidos: o que pode esperar a trava da conta, o bloqueio com ciclos seguidos, a correção do admin durante o bloqueio, a página da pessoa sem cópia guardada, os limites das saídas e a troca de versão.
