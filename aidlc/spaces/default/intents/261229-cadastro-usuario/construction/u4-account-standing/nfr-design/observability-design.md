# Desenho de observabilidade: U4 `u4-account-standing`

Fontes: `observability-requirements.md`, `functional-spec.md` F1, F2 e F3, `contract-summary.md` C11 e C13, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## OD-1. Métricas

| Métrica | Quando muda | Processo |
|---|---|---|
| `memetrade_registrations_completed_total{path="existing"}` | depois de confirmar | API |
| `memetrade_registrations_refused_total{reason}` | depois de confirmar a recusa; campo errado conta `validation` | API |
| `memetrade_accounts{state="pending"}` e `{state="refused"}` | `AccountCountsRefresher`, ao subir e a cada minuto, no modelo dos pedidos de titular | API |
| `memetrade_account_standing_failures_total` | cada leitura que falha | API e worker |

Todas existem com zero desde a subida. A contagem olha só contas de convidado em uso. Desligado, publica zero sem consultar.

## OD-2. Log

- Uma linha por envio do cadastro: modelo da rota, resultado e duração.
- Uma linha por falha ao ler a situação: classe do erro e lugar, sem conta.
- A trava não escreve uma linha por recusa; o registro de acesso já tem a rota e o código.

## OD-3. Auditoria

`REGISTRATION_COMPLETED` e `REGISTRATION_REFUSED`, na transação que grava o fato. A pessoa é quem age, e o alvo é a conta.

## OD-4. Alertas

`AccountStandingUnreadable`, local, e `account-standing-unreadable`, na AWS: 3 falhas ou mais em 15 minutos, somadas na API e no worker. Dado ausente não dispara, porque há alertas próprios para API e worker fora do ar. O runbook do cadastro diz o que olhar: banco, contas travadas por muito tempo e o log da classe do erro.
