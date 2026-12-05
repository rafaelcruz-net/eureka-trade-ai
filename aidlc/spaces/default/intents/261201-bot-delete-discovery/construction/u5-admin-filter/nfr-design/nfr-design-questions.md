# NFR Design U5 (u5-admin-filter) — Perguntas

Os requisitos não funcionais da U5 (`nfr-requirements/`) deixaram três decisões para este estágio:

- Para auditar uma recusa sem perdê-la no rollback, o código tem dois padrões. `RealCreationRefusalAudit` grava de forma síncrona, numa transação própria (`REQUIRES_NEW`). `BotRefusalAuditExecutor` grava de forma assíncrona, com fila limitada, e no máximo um evento por hora. Os dois ficam no `bots/infra`, que o `administration` não pode usar.
- A tabela `paper_order` tem os status `FILLED`, `PARTIALLY_FILLED`, `NOT_FILLED` e `CLOSE_PENDING`. Cada ordem tem o `created_at` da ordem, e cada execução tem o seu `filled_at`. O índice `paper_order_bot_created_idx (bot_id, created_at DESC, order_id DESC)` já existe.
- Entre recontar os bots afetados e gravar a versão, um bot pode ser criado ou excluído.

## Q1. [Desenvolvimento] Como a recusa de uma versão do filtro é auditada?

A. De forma síncrona, numa transação própria (`REQUIRES_NEW`), por um componente do próprio `administration` que segue o desenho do `RealCreationRefusalAudit`. Toda recusa gera exatamente um `DEFAULT_FILTER_VERSION_REFUSED`, sem limite por hora, porque só o administrador chega a essa rota. Se a própria gravação da auditoria falhar, a resposta continua sendo o 4xx de domínio, porque a recusa não gravou nada, e a falha vira um log ERROR com o `correlationId`. O teste confere um evento por recusa e o 4xx com a auditoria falhando.
B. De forma assíncrona, com fila e no máximo um evento por hora, como o `BotRefusalAuditExecutor`, numa cópia própria do `administration`. É melhor esforço: um evento pode se perder.
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Qual ordem PAPER conta como "primeira ordem" na meta de 24 horas, e qual horário vale?

A. A primeira ordem do bot com status `FILLED` ou `PARTIALLY_FILLED`, pelo `created_at` da ordem. No PAPER, a execução acontece no mesmo instante da ordem. `NOT_FILLED` (recusada por preço, liquidez ou quantidade) e `CLOSE_PENDING` não contam como "operou". A leitura usa o índice `paper_order_bot_created_idx`, que já existe, e a U5 não cria migração. Cada status tem um teste.
B. Qualquer ordem registrada, inclusive `NOT_FILLED`, porque a meta mede se o bot tentou operar no mesmo dia.
X. Other (please specify)

[Answer]: A

## Q3. [Produto] O intervalo entre recontar os bots afetados e gravar a versão fica como risco aceito?

A. Sim. A contagem informa a confirmação e não trava nada: um bot criado ou excluído nesse intervalo de milissegundos só muda o número mostrado. Mesmo assim, a versão vale para todos os bots em descoberta no próximo ciclo. Travar a criação de bots durante a gravação da versão custaria uma trava entre o `bots` e o `administration` sem ganho real.
B. Não. A recontagem e a gravação acontecem sob uma trava que impede criar, editar ou excluir bots em descoberta enquanto a versão é gravada.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
