# Decisões de tecnologia — U4 `u4-real-close-delete`

A U4 não muda a pilha. Tudo usa o que já existe no projeto.

| Área | Decisão | Motivo |
|---|---|---|
| Backend | Spring Boot, módulos `bots` e `realexecution`; leitura `pnl.api.RealBotHoldings` habilitada também na API | BR2.1, sem ciclo entre módulos |
| Banco | PostgreSQL com Liquibase, migração `0034` só de expansão | NFR10.1 |
| Job | método `@Scheduled` novo no worker, passagem de 5 s, trava de linha `SKIP LOCKED`, pool do agendador de 30 para 31 com o `RuntimeSettingsGuard` e o teste de contagem atualizados | NFR4.6, NFR4.14 |
| Flag | `memetrade.real.close-requests.enabled` na definição de tarefa, versionada no Terraform, desligada por padrão | NFR10.2, Flags do `team.md` |
| Testes | JUnit 5, Testcontainers, ArchUnit, Jest com Testing Library, Playwright e `node:test` | ferramentas do time |
| Ordem dos testes | antes do código: estados e idempotência das ordens `CLOSE_REQUEST`, a quantidade limitada ao bot, os caminhos de cancelamento, REAL desligado e as regras de exclusão do bot REAL | Testing Posture do `team.md` |
| Contrato | `openapi-guest.yaml` com os códigos novos, tipos do `apps/web` gerados | NFR9 |
| Tela | M5 e M6 REAL no `apps/web/src/features/bots/`, com `TableScroll` em 360 px e spec `zz-` novo | NFR6, `project.md` |
| Carga | cenário `real` com o bot 3 parado, encerrado e excluído | Q4 |

## Sources

- **Regras do time:** `team.md` (Testing Posture, Ferramentas, Flags) e `project.md` (specs `zz-`, `TableScroll`).
- **Perguntas:** `nfr-requirements-questions.md` (Q1 a Q4).
- **Pilha:** `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md`.

## Assumptions & Open Questions

1. [assumption] O número da migração é `0034`, porque a U3 usou a `0033`. A Code Generation confere o próximo número livre.
