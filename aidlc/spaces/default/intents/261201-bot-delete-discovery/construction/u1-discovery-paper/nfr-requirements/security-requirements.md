# Requisitos de segurança — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Revisado depois da revisão 1 (R-04, R-05, R-07, R-08).

A U1 abre três rotas de leitura ou escrita da seleção para o usuário convidado (`PUT /api/v1/bots/{botId}/selection`, `GET /api/v1/bots/{botId}/selection/last-cycle`, `GET /api/v1/discovery/default-filter`) e muda a seleção que viaja no `PUT /api/v1/bots/{botId}/draft`. Nenhuma rota nova toca o REAL além de recusar a descoberta num bot REAL (BR1.3). Os requisitos herdam o NFR2 (separação dos modos) e o NFR3 (segurança e isolamento) do intent e seguem a resposta Q5 [Q5].

## Autenticação e isolamento

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR3.1 | O tenant de toda rota nova vem do contexto de autenticação, nunca do corpo, da query nem do caminho. | Nenhum DTO das rotas novas tem campo `tenantId`; teste de integração com um `tenantId` no corpo confere a recusa `422` por campo desconhecido (NFR3.7), sem gravação. |
| NFR3.2 | Bot de outra conta responde 404 em `PUT /selection`, `GET /selection/last-cycle` e na seleção do `PUT /draft`, sem nenhum dado do bot. | Teste de integração com duas contas, uma chamada por rota: status 404, corpo `ProblemDetail` igual ao de um id inexistente (mesmo `type` e `code`), e nenhuma linha gravada. |
| NFR3.3 | Nas rotas e no caminho de pedido do usuário, a consulta fora do tenant só acontece pelo caminho do 404 já restrito (`BotDirectory.ownedByAnotherTenant`, exceção da `team.md`); as rotas novas não criam outra consulta fora do tenant. | A regra ArchUnit `ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` continua verde e ganha as classes novas da seleção na lista do que é verificado; todo método dos repositórios novos chamado por classe web ou de serviço de pedido recebe `tenantId` (o filtro padrão não é dado de cliente). As únicas consultas sem `tenantId` são as duas tarefas de sistema de NFR3.11. |
| NFR3.11 | Duas tarefas de sistema do worker consultam todas as contas, no mesmo padrão das que já existem (o expurgo por idade `JdbcCycleRepository.purgeWithoutDecision` e o gauge `real_own_holdings_stuck_bots`): o expurgo de `CYCLE_SELECTION_RECORDS`, que só apaga por idade e não devolve linha, e o cálculo do gauge `discovery_bots_without_selection_24h`, que devolve só uma contagem por modo. Nenhuma das duas devolve id de bot, tenant, mint ou outro dado de cliente para fora do repositório. Elas não são exceção ao isolamento do pedido do usuário (NFR3.3): são tarefas de retenção e de métrica sem dado de cliente na saída, como as atuais. | Regra ArchUnit nova: os dois métodos sem `tenantId` (`purgeOlderThan` e `countStarvedDiscoveryBots`, nomes do NFR Design) só são chamados pelas classes de retenção e de métricas do worker (`@ProcessRole(WORKER)`), nunca por classe web; os tipos de retorno são `int` e `Map<Mode, Long>`. |
| NFR3.4 | `GET /discovery/default-filter` exige login de usuário (`BETA_USER` ou `ADMIN`), mesmo sem ser dado de cliente. | Teste: sem token → 401; com token de usuário → 200 com as cinco regras, a versão e a versão dos pesos de risco. |
| NFR3.5 | A tarefa do worker que monta a seleção do ciclo valida o tenant do bot, como as demais tarefas em segundo plano (`team.md`, testes obrigatórios por risco). | O registro de ciclo é gravado com o `tenantId` do bot lido pelo próprio worker; teste de integração confere que um registro nunca aparece na leitura de outra conta. |

## Validação de entrada

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR3.6 | A seleção é validada no servidor em toda gravação nova: `kind` obrigatório; `DISCOVERY` sem tokens nem regras; `CUSTOM_RULES` com 1 a 5 regras, uma por campo, valor decimal não negativo, operador `GTE` ou `LTE`; `TOKENS` com 1 a 10 mints sem repetição (BR1.2, BR4.1). | Testes de unidade do validador, um por recusa, todos com `422 BOT_SELECTION_INVALID` e o campo apontado em `errors[]`; nenhum valor de entrada aparece no log. |
| NFR3.7 | O corpo da seleção rejeita campos desconhecidos e tem tamanho limitado. Como a API não tem hoje limite configurado de corpo JSON (nenhum `max-http-*` nem `maxPostSize` na configuração), a U1 cria um limite explícito de 16 KB para `PUT /selection` e `PUT /draft` (a seleção tem no máximo 10 mints e 5 regras). | Teste: corpo com campo desconhecido → 422 sem gravação; corpo acima de 16 KB → 413, sem chegar ao domínio. |
| NFR3.12 | `PUT /selection` exige `Idempotency-Key` e usa o mecanismo comum de idempotência do módulo de identidade (`project.md`, Corrections). | Teste de replay: a mesma chave com o mesmo corpo devolve a mesma resposta, sem segunda gravação e com um único `BOT_SELECTION_CHANGED`; a mesma chave com corpo diferente devolve o erro de chave reutilizada já existente. |

## Separação dos modos

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR2.1 | Na U1, a descoberta só existe no PAPER: `kind = DISCOVERY` num bot REAL é recusado no `PUT /draft`, no `PUT /selection` e na validação do rascunho (BR1.3). | Testes de integração das três entradas com bot REAL: `422 BOT_SELECTION_INVALID`; com a configuração padrão, nenhuma carteira do bot é criada e nenhuma chamada ao TxSigner acontece (contador igual a 0). |
| NFR2.2 | A seleção, o registro de ciclo e as métricas nunca misturam PAPER e REAL e não criam total que some os dois modos. | As métricas novas levam o rótulo `mode` e nenhuma série sem ele (teste do registro de métricas); o registro de ciclo é lido sempre filtrado pelo bot, que tem um só modo. |
| NFR2.3 | Os bots REAL que já existem com regras (`CUSTOM_RULES`, ou `TOKENS` com regras de complemento) passam pelo caminho novo da seleção, porque o ciclo usa a mesma leitura para os dois modos: a exclusão de `unknown`, velho e sem avaliação vale para eles como declarado na BR4.4; a marca `EXIT_ONLY` (BR2.7) vale no REAL; e nenhum caminho novo assina ou envia transação com o REAL desligado. | Testes de integração com um bot REAL `CUSTOM_RULES` e outro `TOKENS` com regras: a seleção exclui o token `unknown` e o velho, uma compra para mint `EXIT_ONLY` é descartada, e, com a configuração padrão (REAL desligado), o contador de chamadas ao TxSigner e ao KMS simulado fica em 0; as métricas `discovery_*` desses ciclos saem com `mode=REAL`. |

## Auditoria e dados pessoais

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR3.8 | Toda troca de seleção (no `PUT /draft` ou no `PUT /selection`, quando muda o `kind`, as regras ou os mints) gera o evento de auditoria `BOT_SELECTION_CHANGED` com `botId`, `kindBefore`, `kindAfter`, `rulesBefore` e `rulesAfter` (os campos e operadores, sem os valores), `mintsAdded` e `mintsRemoved` (contagens), a versão do bot e o `correlationId`, sem endereço de carteira nem outro dado pessoal [Q5]. | Teste de integração: um evento por troca aceita (inclusive troca só de mints em `TOKENS`), nenhum por recusa, por gravação sem mudança nem por replay (NFR3.12); o evento passa pela anonimização da exclusão de conta sem deixar endereço de carteira. As recusas de domínio (`BOT_SELECTION_INVALID`, `BOT_STATE_FORBIDS_EDIT`) seguem a regra atual de erros de domínio auditados (`team.md`, Code Style). |
| NFR3.9 | O registro de ciclo e o `BotCreationFact` não guardam dado pessoal além do tenant e são apagados pela exclusão de conta (BR1.4, BR2.5). | Teste de integração da exclusão de conta: 0 linhas do tenant nas duas tabelas depois do fluxo. |
| NFR3.10 | Nenhum log das rotas novas registra cabeçalho `Authorization`, token de sessão ou o corpo inteiro da requisição. | Teste de log (captura do appender) nas rotas novas: só `botId`, `kind` e `correlationId`. |

## Ameaças consideradas

| Ameaça | Controle |
|---|---|
| Ler a seleção ou o último ciclo do bot de outra pessoa por id | NFR3.1, NFR3.2, NFR3.3 |
| Ligar a descoberta num bot REAL antes da U3 e fazer o bot comprar sozinho com dinheiro real | NFR2.1 |
| O caminho novo da seleção mudar o que um bot REAL existente compra sem controle | NFR2.3, NFR4.13 |
| Repetir a troca de seleção para gerar gravações ou eventos em dobro | NFR3.12 |
| Corpo enorme na rota de seleção | NFR3.7 |
| Regra com valor negativo ou campo repetido que esvazia ou alarga o filtro | NFR3.6 |
| Trocar a seleção sem rastro | NFR3.8 |
| Token com dado ausente tratado como seguro | BR2.3 e NFR5.6 (conferência no domínio) |

## Sources

- `nfr-requirements-questions.md`: Q5 e o resumo confirmado [Q5].
- `inception/requirements-analysis/requirements.md`: NFR2, NFR3.
- `construction/u1-discovery-paper/functional-design/rules.md`: BR1.2, BR1.3, BR1.4, BR2.3, BR2.5, BR4.1, BR4.3; `functional-spec.md`: códigos de erro.
- `inception/contract-design/contract-summary.md`: C1, C6, C7.
- `aidlc/spaces/default/memory/team.md`: Code Style (tenant, erros, exceção do `BotDirectory`) e Testing Posture (testes obrigatórios por risco); `project.md`: Forbidden e Mandated (REAL desligado por padrão, nada de segredo em log).

- `reviews/review-01.md`: R-04, R-05, R-07, R-08.
- Código lido: `bots/infra/JdbcCycleRepository.java` e `bots/infra/OwnQuantityMetrics.java` (tarefas de sistema que já consultam todas as contas), `apps/api/src/main/resources/application.yml` (sem limite de corpo JSON).

## Assumptions & Open Questions

1. [assumption] O limite de 16 KB (NFR3.7) é escolha deste estágio, folgado para 10 mints e 5 regras; o NFR Design pode baixá-lo.
