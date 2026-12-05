# Functional Design U4 (u4-real-close-delete) — Perguntas

Estas perguntas fecham o que o código atual deixa em aberto para encerrar as posições de um bot REAL parado e excluí-lo:

- **A rota de encerrar posições não existe.** A U2 não a construiu, porque o bot PAPER já fecha as posições ao parar (`CLOSING_PENDING` até o fim). O bot REAL parado guarda os tokens na carteira do bot, e o caminho de hoje é "vender tudo e sacar", que vende a carteira inteira e atinge outros bots.
- **As posições REAL do bot são calculadas, não guardadas.** O `pnl` já atribui cada lote ao bot pela ordem e reparte as vendas sem bot (`RealBotHoldings`, com a quantidade própria e a quantidade disponível descontadas as vendas em andamento). Hoje essa leitura só existe no worker e roda fora de transação.
- **O kill switch hoje para toda venda.** O `RealRiskPolicy` deixa a liquidação passar sem a liberação, mas o kill switch, a divergência e a restauração param também a liquidação, e a conferência antes do envio cancela qualquer ordem com o kill switch. O ADR-004 deste intent decidiu que o encerramento passa com o kill switch acionado e sem a liberação, com as flags do REAL ligadas.
- **As origens de ordem REAL são `BOT` e `USER_LIQUIDATION`.** O banco aceita uma venda em andamento por pessoa e mint, e uma ordem em andamento por bot.
- **A Jupiter sem rota** já leva a ordem a `FAILED` com `NO_ROUTE`.

## Q1. [Produto] Quais travas do REAL param uma venda de encerramento?

A. Seguir o ADR-004: o kill switch e a falta da liberação vigente não param o encerramento. A divergência do ledger e a restauração (`DIVERGENCE`, `RESTORE`, `RESTORE_CHECK_PENDING`) continuam parando, porque nesses estados o saldo do bot não é confiável. Com as flags do REAL desligadas, o pedido é recusado com `REAL_DISABLED`, e a saída é o saque.
B. Tratar como a liquidação de hoje: o kill switch também para o encerramento, e a pessoa espera o kill switch ser desligado.
X. Other (please specify)

[Answer]: A

## Q2. [Desenvolvimento] De onde vêm as posições REAL de um bot para o encerramento e para a exclusão?

A. Da leitura que o P&L REAL já usa (`RealBotHoldings`), exposta também à API pela porta `realexecution.api.PositionClose.openPositions`. Uma posição está aberta quando a quantidade própria do bot tem pelo menos 1 unidade base. O encerramento vende a quantidade disponível de cada mint. Se a leitura falha, a exclusão e o pedido respondem 503, e nada é decidido sem a leitura.
B. Uma consulta nova, só para a exclusão, que soma as compras e vendas do bot direto nas ordens, sem a repartição das vendas sem bot.
X. Other (please specify)

[Answer]: A

## Q3. [Produto] O que acontece com uma posição que não consegue ser vendida (sem rota na Jupiter ou falha depois das tentativas)?

A. O bot continua sem poder ser excluído enquanto tiver qualquer posição aberta, como pede o FR6.5. A tela do pedido mostra a posição como "Sem rota de venda" ou "Falhou", com o motivo, e oferece "Tentar de novo", que abre um pedido novo só com o que sobrou.
B. Depois de um pedido terminado, as posições "Sem rota de venda" deixam de bloquear a exclusão, com uma confirmação explícita. Os tokens ficam na carteira do bot.
X. Other (please specify)

[Answer]: A

## Q4. [Desenvolvimento] Como são assinadas as vendas de encerramento?

A. Do mesmo jeito que as vendas do próprio bot, pelo modo de assinatura do bot. No modo automático, o TxSigner assina sozinho. Nos modos em que a carteira principal assina, a pessoa assina cada venda no navegador pelo fluxo existente, e o servidor monta, envia e acompanha. A política do TxSigner não muda.
B. Sempre pelo TxSigner sozinho, em qualquer modo.
X. Other (please specify)

[Answer]: A

## Q5. [Desenvolvimento] O que acontece quando já há uma venda do mesmo mint em andamento (outro bot ou o "vender tudo e sacar")?

A. A venda de encerramento daquele mint espera, e o job tenta de novo com a mesma chave até a outra venda terminar, por no máximo 10 minutos. Depois disso ela fica `FAILED` com o motivo "Outra venda deste token em andamento", e a pessoa pode tentar de novo.
B. A venda daquele mint falha na hora, com o mesmo motivo.
X. Other (please specify)

[Answer]: A

## Q6. [Produto] A rota de encerrar posições atende bot PAPER?

A. Não. O bot PAPER já fecha as posições ao parar. Para um bot PAPER, a rota responde 409 `BOT_STATE_FORBIDS_CLOSE`, e a tela não mostra "Encerrar posições" no PAPER. O diálogo de exclusão do PAPER continua mandando parar o bot.
B. Sim. Um bot PAPER parado com posição (caso raro, por exemplo um fechamento que falhou) também pode pedir o encerramento.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Resumo das respostas:

- **Travas (Q1).** O encerramento REAL passa com o kill switch acionado e sem a liberação vigente. Continua parando na divergência do ledger e na restauração. Com as flags do REAL desligadas, o pedido é recusado com `REAL_DISABLED` e a saída é o saque.
- **Posições (Q2).** As posições vêm da leitura do P&L REAL (`RealBotHoldings`), exposta também à API por `realexecution.api.PositionClose.openPositions`. Uma posição está aberta com pelo menos 1 unidade base própria do bot. O encerramento vende a quantidade disponível de cada mint. Se a leitura falha, a resposta é 503.
- **Sem rota (Q3).** Enquanto houver posição aberta, o bot não pode ser excluído. A tela mostra "Sem rota de venda" ou "Falhou" com o motivo, e "Tentar de novo" abre um pedido novo com o que sobrou.
- **Assinatura (Q4).** As vendas seguem o modo de assinatura do bot, como as vendas dele. A política do TxSigner não muda.
- **Conflito (Q5).** Se outra venda do mesmo mint estiver em andamento, a venda espera e é tentada de novo com a mesma chave por até 10 minutos. Depois disso fica "Falhou" com o motivo "Outra venda deste token em andamento".
- **PAPER (Q6).** A rota é só para o REAL. Para um bot PAPER, ela responde 409 `BOT_STATE_FORBIDS_CLOSE`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
