# Functional Design U2 (u2-bot-deletion) — Perguntas

Estas perguntas fecham os pontos que o código atual deixa em aberto para a exclusão:

- **Parar um bot PAPER já encerra as posições.** O comando de parar chama `PaperExecution.closePositions` e deixa o bot em `CLOSING_PENDING`. O `ClosingCheckJob` só passa o bot para `STOPPED` quando a conta PAPER fica `CLOSED`, ou seja, sem posição aberta. As posições que ficaram sem preço confiável (`CLOSE_PENDING`) são fechadas depois, por uma tarefa, quando o preço volta.
- **O `bot` já tem uma coluna `version`.** Ela serve para a atualização condicional (ADR-002).
- **O registro da criação apaga em cascata.** O `bot_creation_fact` da U1 tem `ON DELETE CASCADE` para o `bot`.
- **Não existe rota de clonar bot na API.** O "clonar" do FR6.6 não tem caminho para recusar.

## Q1. [Produto] O bot PAPER precisa de uma ação "Encerrar posições" nesta Unit?

A. Não. Um bot PAPER `STOPPED` nunca tem posição aberta, porque parar já encerra as posições e o bot só chega a `STOPPED` com a conta fechada. Na recusa de um bot `CLOSING_PENDING`, o diálogo explica que as posições estão sendo encerradas automaticamente e mostra quantas faltam. A rota `POST /api/v1/bots/{botId}/position-close-requests` fica inteira para a U4 (REAL).
B. Sim. Criar a rota para o PAPER como "tentar encerrar agora" num bot `CLOSING_PENDING`.
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Qual é a folga do servidor na janela de 10 segundos do desfazer (FR7.4)?

A. 5 segundos. O servidor aceita o desfazer até 15 segundos depois da exclusão registrada, e o `undoDeadline` devolvido já inclui a folga.
B. 2 segundos (12 segundos no servidor).
X. Other (please specify)

[Answer]: A

## Q3. [Produto] O que acontece com o registro da criação do rascunho apagado de verdade?

A. É apagado junto, pela cascata que já existe. A meta "bots criados sem mint nem regra" conta só os bots que continuam existindo, marcados como excluídos ou não. Um rascunho que nunca operou e foi apagado não conta.
B. Fica guardado sem o bot, para a meta contar também os rascunhos apagados.
X. Other (please specify)

[Answer]: A

## Q4. [Desenvolvimento] O que a exclusão faz quando um ciclo ou outro comando está usando o bot naquele momento?

A. Tenta a trava do bot sem esperar. Se o bot está travado por um ciclo ou por outro comando, ou se a versão mudou, responde 409 `BOT_CONFLICT`, e a tela pede para tentar de novo. A primeira gravação vence (AC2.6.1).
B. Espera a trava por até 2 segundos e só então responde 409.
X. Other (please specify)

[Answer]: A

## Q5. [Produto] O aviso "Desfazer" continua se a pessoa sai da lista de bots antes dos 10 segundos?

A. Não. O aviso vive só na lista de bots. Sair dela encerra o aviso antes do tempo, e o bot fica excluído.
B. Sim. O aviso acompanha a pessoa em qualquer tela até acabar o tempo.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
