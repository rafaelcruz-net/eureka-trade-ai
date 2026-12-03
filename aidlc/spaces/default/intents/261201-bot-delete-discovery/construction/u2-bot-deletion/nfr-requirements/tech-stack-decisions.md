# Decisões de tecnologia — U2 `u2-bot-deletion`

A U2 não acrescenta tecnologia nova. Ela usa as mesmas peças das Units anteriores, conforme `codekb/eureka-trader-ai/technology-stack.md`.

| Área | Escolha | Por quê |
|---|---|---|
| Backend | Spring Boot no módulo `bots` (API e worker), `JdbcClient`, transações com `TransactionTemplate` | É o padrão do módulo e do `BotCommandService`. A auditoria de recusa em transação própria segue o `auditRefusal` existente. |
| Banco | PostgreSQL, migração Liquibase nova (tabela da marca, chave única por bot, índice pelo tenant), em SQL formatado | Expand-contract (NFR10.5); o papel da aplicação recebe só INSERT, SELECT e DELETE na tabela da marca, sem UPDATE. |
| Trava | `SELECT ... FOR UPDATE NOWAIT` num caminho novo da ordem de travas (`LockOrder`) | É a trava sem espera que a BR2.2 pede (NFR4.4); o caminho atual, que espera 2 s, continua igual para os outros comandos. |
| Limite de auditoria | A interface pública `audit.api.RateLimitedAuditPublisher.publishOncePerHour`, chamada de forma síncrona pelo `bots` com a impressão digital própria de excluir e desfazer (NFR3.7, NFR3.8); o `ReadRefusalAudit` do `pnl`, com a fila dele, não é usado | Reaproveita um caminho testado sem atravessar a fronteira de módulos (o `bots` fala só com `audit.api`) e sem perder evento por fila cheia [Q2]. |
| Métricas | Micrometer, com contadores no padrão existente | NFR5.1 a NFR5.4. |
| Contrato | `openapi-guest.yaml` com as duas rotas e o campo `deletionKind`; tipos do app web gerados do contrato | NFR9 do intent. |
| Frontend | Next.js no `apps/web`, componentes do diálogo e do aviso com Testing Library; spec de ponta a ponta no Playwright | Padrão do app. |
| Testes | JUnit 5, Testcontainers, ArchUnit e JaCoCo com piso de 80% | `team.md`, Testing Posture. As regras de exclusão têm os testes escritos antes do código (NFR8). |

## Sources

- `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md`.
- `aidlc/spaces/default/memory/team.md`: Testing Posture e Code Style.
- `nfr-requirements-questions.md`, Q2 [Q2].

## Assumptions & Open Questions

None.
