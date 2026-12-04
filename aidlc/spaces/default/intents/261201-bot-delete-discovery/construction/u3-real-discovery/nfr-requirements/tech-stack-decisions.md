# Decisões de tecnologia — U3 `u3-real-discovery`

A U3 não acrescenta tecnologia nova. Ela usa as mesmas peças das Units anteriores, conforme `codekb/eureka-trader-ai/technology-stack.md`.

| Área | Escolha | Por quê |
|---|---|---|
| Backend | Spring Boot nos módulos `bots` (API e worker), `marketdata` (consulta dos candidatos) e `decision` (valor novo de estado e campo novo no registro), com `JdbcClient` e as transações existentes | É o padrão desses módulos. A lista é lida por um método novo de `riskcontrol.api.RealRiskGate`, só de mints e participante da transação de leitura da U1 (NFR4.5). Ela vai como array para a consulta do `marketdata` (NFR4.6). |
| Banco | PostgreSQL, com migração Liquibase nova em SQL formatado: a tabela dos aceites, com índice pelo bot e chave estrangeira com cascata; a coluna `blocked_removed` e o novo valor de estado do registro do ciclo | Expand-contract (NFR10.1). O papel da aplicação recebe só INSERT e SELECT nos aceites (NFR3.5). |
| Auditoria | `audit.api.RateLimitedAuditPublisher.publishOncePerHour` para as recusas; publicação na transação do comando para os aceites | O mesmo caminho da U2, sem atravessar a fronteira de módulos [Q4]. |
| Métricas | Micrometer, com as métricas existentes da descoberta e dois contadores novos no padrão da U2 | NFR5.1 a NFR5.4 [Q3]. |
| Contrato | `openapi-guest.yaml` com `realDiscoveryAccepted` no rascunho e na seleção e com o código `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`; tipos do app web gerados do contrato | NFR9 do intent. |
| Frontend | Next.js no `apps/web`: a confirmação do assistente e a edição da seleção com Testing Library; o spec de ponta a ponta da descoberta REAL no Playwright, com prefixo `zz-` | Padrão do app e `project.md` (specs que mudam a conta rodam por último). |
| Carga | Cenário `real` existente (`scripts/load/real.mjs`, `real-stats.mjs`), com os grupos por tipo de seleção e o cronômetro `CycleStopwatch` com o tipo, mais testes `node:test` da parte pura | NFR4.1 e NFR4.2 [Q1]. |
| Testes | JUnit 5, Testcontainers, ArchUnit e JaCoCo com piso de 80% | `team.md`, Testing Posture. A seleção com a lista de bloqueio e as regras do aceite têm os testes escritos antes do código (NFR8 do intent). |

## Sources

- `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md`.
- `aidlc/spaces/default/memory/team.md`: Testing Posture e Code Style.
- `nfr-requirements-questions.md`, Q1, Q3 e Q4 [Q1] [Q3] [Q4].

## Assumptions & Open Questions

None.
