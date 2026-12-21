# Design de segurança da U2 (u2-painel-scanner)

Entradas: `construction/u2-painel-scanner/nfr-requirements/security-requirements.md` e `performance-requirements.md`; `construction/u2-painel-scanner/functional-design/functional-spec.md` e `rules.md`; `inception/contract-design/contract-summary.md`; as regras do projeto em `aidlc/spaces/default/memory/`; as respostas de `nfr-design-questions.md`.

## Tenant e pessoa (NFR8.7, NFR8.8)

- `BotQueries.list` passa às leituras em lote o `TenantId` e a pessoa do contexto de autenticação que a lista já usa; as consultas filtram por `tenant_id` e pela pessoa além dos `bot_id`, então um id de outra conta nunca volta, mesmo que entre na lista por engano.
- A rota do patrimônio PAPER não recebe id: o controlador lê o tenant e a pessoa do contexto; parâmetros `userId` ou `tenantId` na consulta são ignorados. Entra no `route-registry.yml` como CLIENT, com o teste negativo no padrão de `/api/v1/pnl/paper/history`.
- Testes de integração com duas contas: a última ordem e o patrimônio da conta B nunca aparecem para a conta A.

## Fronteiras de módulo (NFR8.10, NFR8.11)

- `ledger.api` ganha `LedgerReadModel.lastPaperExecutionByBot` e `realexecution.api` ganha `RealExecutionPort.lastConfirmedRealOrderByBot`, cada um com o tenant e a pessoa e devolvendo o tipo selado `LastOrderRead` (`Available` ou `Unavailable`) do próprio módulo. O módulo `bots` só usa essas interfaces; `BotsArchitectureTest` e `U5AdminFilterArchitectureTest` continuam barrando `infra` de outro módulo e `PaperFirstOrder`.
- O `pnl` obtém as contas PAPER abertas pela interface pública nova `LedgerReadModel.activePaperAccounts`; nunca lê `paper_account` direto.
- Os tipos novos do patrimônio ficam em `pnl` com nome `Paper*` e entram nas listas `PAPER_DOMAIN` e `PAPER_DTOS` do `NeverSumModesArchitectureTest` (decisão registrada no resumo do código). Nenhum tipo junta PAPER e REAL; os cartões do painel leem cada valor de uma rota própria.

## Falha e registro (NFR8.12)

- Leitura com falha ou tempo-limite: o módulo dono desfaz só o savepoint e devolve `Unavailable`; o `bots` transforma em `UNKNOWN`, nunca zero, e incrementa `bots_last_order_unknown{mode}`; o patrimônio incrementa `pnl_paper_equity_unknown{reason}`; log em nível WARN com o `correlationId`, o modo e o código do erro; nada de SQL, token, cabeçalho `Authorization` nem endereço de carteira no log.
- Nenhum `catch` vazio: a exceção técnica vira o resultado `UNKNOWN` dentro do módulo dono, com o log.

## Contrato (NFR8.9)

- `BotSummary.lastOrder` opcional, fora de `required`, com a união `NONE` / `AT` / `UNKNOWN` e `additionalProperties: false`; a rota do patrimônio com a união `AT` / `UNKNOWN`. `GuestOpenApiContractTest` ganha as asserções dos dois esquemas, no padrão de `selectionKind`.
- Os tipos do app vêm do `gen:api`; o `check:api` confere.

## Dados e migrações (NFR8.13)

- Um arquivo de migração aditiva `0037` com um changeset: o índice parcial de `real_order`. Nenhuma coluna removida; o ledger continua só de inserção; nenhuma escrita nova em `real_order` nem no ledger.

## Interface (NFR1.1, NFR3.1, NFR10.1)

- CSP sem mudança; nada usa `style`; cores e sombras do tema; o SVG da tendência usa atributos e classes.
- Estado do bot com ponto e texto; contraste conferido nas duas paletas.
- Todo texto novo no catálogo, inclusive os rótulos das regiões das tabelas.

## Casos apagados (NFR5.1)

- O resumo da Unit lista cada caso apagado por Q6 e aponta os testes do backend que continuam cobrindo "nunca token `unknown`" e "no máximo 10 tokens por ciclo" na descoberta.

## Assumptions & Open Questions

None.
