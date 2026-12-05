# Requisitos de segurança — U4 `u4-real-close-delete`

A U4 abre um caminho novo de venda REAL, que passa com o kill switch acionado (ADR-004). Os requisitos abaixo limitam esse caminho ao dono do bot, às posições do próprio bot e à política atual do TxSigner.

## Autenticação e autorização

- **NFR3.1** O tenant e a pessoa do pedido de encerramento, da leitura do pedido e da exclusão vêm do token de acesso, nunca do corpo nem da rota. O dono do bot REAL é conferido por `bots.api.RealBotOwnership`. Teste: um pedido com `botId` de outra conta responde 404 sem dado, e a tentativa fica auditada como `TENANT_MISMATCH` (BR1.1).
- **NFR3.2** A leitura de um pedido por id confere a conta e o bot. Um `requestId` de outra conta, ou de outro bot da mesma conta, responde 404. Teste de integração com duas contas.
- **NFR3.3** Toda consulta nova (pedido, itens, ordens do pedido, ordem em andamento do bot) filtra pelo tenant. As regras ArchUnit do `bots` e do `realexecution` cobrem os repositórios novos, e o `realexecution` não importa o `pnl` (BR2.1). Teste: ArchUnit com uma amostra que viola cada regra.
- **NFR3.11** O job de encerramento tira o tenant e o bot do próprio pedido gravado, nunca de outra fonte. Ele usa esses valores na releitura da quantidade (`CloseQuantitySource.available`), na conferência de dono e na criação da ordem. Teste: um item cujo pedido aponta para um bot de outra conta não gera leitura nem ordem, e a tentativa fica registrada.

## Venda: limites e travas

- **NFR3.4** A quantidade de cada venda nunca passa da posição atribuída ao bot no mint, relida na criação da ordem (BR1.6). Teste escrito antes do código: duas pessoas, dois bots da mesma pessoa com o mesmo mint, e o encerramento de um não vende tokens do outro.
- **NFR3.5** Uma única transação por item: repetir o POST com a mesma chave, reprocessar o job ou repetir depois de uma ordem `AMBIGUOUS` nunca cria segunda ordem nem segunda assinatura (BR1.4, BR1.6). Testes escritos antes do código, um para cada caminho de repetição.
- **NFR3.6** O kill switch não para a venda `CLOSE_REQUEST`. Continuam parando a venda:
  - a divergência e a restauração;
  - o REAL desligado;
  - a flag do encerramento desligada (NFR10.2).

  Os caminhos de cancelamento seguem a BR3.2. Teste escrito antes do código para cada caminho:
  - o acionamento do kill switch e o job de cada minuto;
  - a revogação da liberação;
  - "vender tudo e sacar";
  - o rebaixamento do modo;
  - as pausas `DIVERGENCE`, `RESTORE` e `RESTORE_CHECK_PENDING`.
- **NFR3.7** REAL desligado por padrão, no teste obrigatório do time:
  - com a configuração padrão, o pedido responde 409 `REAL_DISABLED`;
  - o job não cria ordem;
  - nenhuma assinatura é pedida ao TxSigner nem ao KMS.

  O teste cobre as duas flags: `memetrade.real.enabled` e `memetrade.real.close-requests.enabled`.
- **NFR3.8** A política de conteúdo do TxSigner não muda. A venda de encerramento passa pelos testes atuais da `SwapPolicy`, e um teste de integração confere uma venda `CLOSE_REQUEST` recusada pela política. Exemplo: a saída mínima abaixo da cotação menos a derrapagem. A ordem fica `FAILED` com `SIGNING_REFUSED`.

## Auditoria e proteção contra excesso

- **NFR3.9** São auditados:
  - o pedido aceito (`REAL_CLOSE_REQUESTED`);
  - o fim do pedido (`REAL_CLOSE_FINISHED`, uma vez por pedido);
  - a exclusão de bot REAL.

  As vendas seguem a auditoria atual das ordens REAL.
- **NFR3.10** As recusas 409 do pedido e da exclusão REAL vão ao executor de recusas depois do rollback, com as operações `CLOSE_REQUEST` e `DELETE`. Valem o mesmo limite das recusas da U2 (uma por hora para a mesma pessoa, bot e motivo) e a fila de 64. Uma fila cheia não muda a resposta.

## Integridade e separação

- **NFR1.1** Excluir um bot REAL não faz UPDATE nem DELETE em lançamento do ledger REAL. Teste: exclui um bot REAL com histórico e compara o ledger REAL byte a byte antes e depois.
- **NFR2.1** O encerramento existe só no REAL. Teste: um bot PAPER recebe 409 `BOT_STATE_FORBIDS_CLOSE`, e nenhuma leitura do ledger PAPER acontece no pedido. O bot REAL excluído aparece só no bloco REAL do P&L, em SOL.

## Sources

- **Desenho funcional:** `functional-design/rules.md` (BR1.1 a BR1.11, BR2.1, BR3.1 a BR3.4, BR4.1 a BR4.5) e `functional-spec.md`.
- **Requisitos:** `inception/requirements-analysis/requirements.md` (NFR1, NFR2, NFR3).
- **Domínio:** `inception/domain-design/decisions.md` (ADR-004).
- **Regras do time:** `aidlc/spaces/default/memory/team.md` (Testes obrigatórios por risco, Code Style).
- **Perguntas:** `nfr-requirements-questions.md` (Q1).

## Assumptions & Open Questions

None.
