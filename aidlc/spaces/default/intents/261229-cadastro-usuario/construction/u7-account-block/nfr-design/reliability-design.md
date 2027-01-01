# Desenho de confiabilidade: U7 `u7-account-block`

Fontes: `reliability-requirements.md`, `functional-spec.md` F1 a F6, `contract-summary.md` C9, C10 e C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## RD-1. Bloquear

1. Uma transação toma a chave de repetição. Repetida: devolve o `204` guardado, sem olhar a situação de agora.
2. Confere o motivo.
3. Trava a conta (exclusiva, até 2 s) e só então a lê, em dois comandos.
4. Não existe ou é de administrador: a transação é desfeita, inclusive a chave de repetição. Já bloqueada: nada é gravado além da resposta.
5. Grava o bloqueio, o evento e a resposta vazia, e confirma.

## RD-2. Desbloquear

Os passos 1 a 3 são os mesmos. Depois, na mesma transação: apaga o bloqueio, pausa os bots, guarda o motivo, grava o evento e a resposta. Uma falha em qualquer ponto desfaz tudo, e a conta continua bloqueada.

`AccountBotRelease` exige uma transação aberta:

1. trava a linha do dono, se existir; sem ela, não há bot, e termina;
2. trava todos os bots da conta num comando, em ordem;
3. para cada bot ativo ou pausado, `BotStateMachine.releaseByAdmin` acrescenta `ADMIN_RELEASED` e mantém os outros motivos;
4. grava só os que mudaram, com um `BOT_PAUSED` cada.

## RD-3. Travas

| Quem | Ordem |
|---|---|
| Bloquear | chave de repetição, conta (exclusiva) |
| Desbloquear | chave de repetição, conta (exclusiva), dono, bots |
| Ciclo | conta (compartilhada), bot, pessoa |
| Fila de decisões REAL | decisão, pessoa, conta (compartilhada) |
| Assinatura da pessoa e envio | conta (compartilhada), ordem |
| Iniciar e retomar | pausa do sistema, dono, bot |
| Kill switch | pausa do sistema, sozinha; depois, um bot por transação |
| Exclusão | sessões, conta (exclusiva), carteira do bot, dono, bots |

- Não há espera em círculo: quem pede a conta depois do bot não existe, e quem pede a exclusiva nunca pede a trava da pessoa, nem a pausa do sistema. Um bot pausado pelo kill switch fica com os dois motivos, e o desligamento dele não o ativa.
- **Espera esgotada.** A falha por tempo, `55P03`, pode chegar sem tipo próprio. `AccountBlocks` a reconhece na trava da conta, e `LockOrder` já a reconhece na do dono e na dos bots. As rotas respondem `503 LOCK_TIMEOUT` às duas, sem a mensagem do banco; outra falha é `503 SERVICE_UNAVAILABLE`. Há um teste para cada trava.
- **Assinatura em andamento.** O pedido ao serviço de assinatura acontece sem trava de conta presa, como a U4 decidiu. Se o bloqueio chega nesse meio, a assinatura termina, mas o envio confere de novo, com a conta travada, e cancela a compra.
- Durante um desbloqueio, um comando que não espera o bot pode responder "ocupado" à pessoa, como hoje durante um ciclo; ela repete.
- A exclusiva é a da U4, `FOR NO KEY UPDATE`: barra quem compra e não barra saque, fechamento, liquidação nem saída automática (NFR5.4). A venda decidida num ciclo e a renovação da sessão podem esperá-la.
- **Com o cadastro desligado, quem compra passa a travar a conta também.** É o que faz a compra e o bloqueio se esperarem (NFR8.2).
- Durante o bloqueio, um ciclo não compra. No desbloqueio, a conta só fica livre para ele depois de os bots estarem pausados (NFR8.3).
- Um retomar que já tinha passado pela trava de rotas quando o bloqueio chegou pode ativar o bot. Ele não compra enquanto durar o bloqueio, e o desbloqueio o pausa.

## RD-4. Banco

Migração `0043-account-block.sql`, com `--rollback`: tabela `account_block`, com as colunas de C12, a conta como chave, as chaves para a conta e para o administrador e o tamanho do motivo. A aplicação grava, lê e apaga; não muda uma linha.

A versão anterior não lê a tabela nova e continua a criar conta, entrar, excluir e sacar.

## RD-5. Falhas

| Falha | Efeito |
|---|---|
| Banco fora | `503`; o diálogo mantém o texto |
| Conta travada por mais de 2 s | `503 LOCK_TIMEOUT`; o admin tenta de novo |
| Situação ilegível | rota fechada `503`, nenhuma compra; saque, carteira e saídas seguem. Vale também com o cadastro desligado |
| Resposta perdida depois de gravar | repetir com a mesma chave devolve `204` |
| Exclusão feita por uma versão anterior | o bloqueio sobra; a consulta do runbook passa a achá-lo, e repetir a exclusão o apaga |
| Volta da imagem | ninguém fica bloqueado até a versão nova subir; o runbook lista antes as contas bloqueadas e lembra os dois kill switches, o do PAPER e o do REAL |
| API e worker em versões diferentes | o lado antigo ainda compra para uma conta bloqueada; por isso, não bloquear durante uma implantação. O runbook diz isso |
