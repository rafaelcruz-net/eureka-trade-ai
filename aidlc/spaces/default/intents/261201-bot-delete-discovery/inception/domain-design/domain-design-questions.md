# Domain Design — Perguntas

O backend é um monólito modular, com fronteiras verificadas por ArchUnit. A seleção de tokens já vive no módulo `decision` (`TokenSelectionResolver`: tokens explícitos, depois os aprovados pelas regras, com `unknown` fora, por liquidez, até 10, e depois as posições abertas). A exclusão não existe hoje. As perguntas abaixo decidem onde cada peça nova fica.

## Q1. [Arquitetura] Onde fica o filtro padrão versionado (versões, mínimos, contagem de bots afetados e auditoria)?

A. Num módulo novo `discovery`, dono das versões do filtro padrão, com interface pública que o `decision` lê no ciclo e rota de administração própria
B. Dentro do módulo `decision`, ao lado do `TokenSelectionResolver`
C. Dentro do módulo `administration`
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Como o bot excluído é representado no módulo `bots`?

A. Uma marcação de exclusão separada do estado (quando foi excluído e qual era o estado), sem novo estado na máquina de estados. Desfazer só apaga a marcação, e o diretório do P&L continua vendo o bot
B. Um estado novo `DELETED` na máquina de estados, com transição de volta para o estado anterior no desfazer
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] Quem guarda o registro de seleção de cada ciclo (filtro usado, versão, tokens e horário, expurgado em 30 dias)?

A. O módulo `decision`, junto da decisão explicada que ele já grava na transação do ciclo e já expurga
B. O módulo `bots`, numa tabela própria do ciclo
X. Other (please specify)

[Answer]: A

## Q4. [Arquitetura] Como "Encerrar posições" de um bot parado funciona?

O REAL já tem a liquidação "vender tudo e sacar", mas ela vende a carteira inteira, não só as posições de um bot.

A. PAPER usa o fechamento do `ledger` (`ClosingService`); REAL cria ordens de venda do próprio bot no `realexecution`, com uma origem nova de encerramento pedido pela pessoa, passando pela barreira de saída, pela idempotência e pelo TxSigner, e permitida com o kill switch acionado, como o saque
B. REAL reaproveita a liquidação "vender tudo" da carteira do bot
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- O filtro padrão versionado fica num módulo novo `discovery`, com interface pública que o `decision` lê no ciclo e rota de administração própria (Q1)
- O bot excluído é uma marcação separada do estado no módulo `bots` (quando e qual era o estado), sem estado novo; desfazer apaga a marcação e o diretório do P&L continua vendo o bot (Q2)
- O registro de seleção de cada ciclo fica no `decision`, junto da decisão explicada, na mesma transação do ciclo e com o expurgo de 30 dias (Q3)
- "Encerrar posições": PAPER pelo fechamento do `ledger`; REAL por ordens de venda do próprio bot no `realexecution`, com origem nova, barreira de saída, idempotência e TxSigner, permitidas com o kill switch acionado (Q4)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
