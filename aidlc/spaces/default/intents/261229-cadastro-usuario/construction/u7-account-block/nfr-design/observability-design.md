# Desenho de observabilidade: U7 `u7-account-block`

Fontes: `observability-requirements.md`, `functional-spec.md` F1, F2 e F4, `contract-summary.md` C11 e C13, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## OD-1. Auditoria

| Evento | Quem | Alvo | Detalhe |
|---|---|---|---|
| `ACCOUNT_BLOCKED` | administrador | conta | nenhum |
| `ACCOUNT_UNBLOCKED` | administrador | conta | nenhum |
| `BOT_PAUSED`, um por bot mudado | sistema, como nas pausas de hoje | bot | `reason=ADMIN_RELEASED` |

Os dois primeiros entram na lista fechada do validador, que recusa qualquer detalhe neles. O identificador de correlação liga os três.

## OD-2. Log

Uma linha por chamada das duas rotas: modelo da rota, resultado, duração, id interno do administrador e da conta. O resultado diz se mudou ou se já estava assim. Nunca o motivo.

## OD-3. Métricas

- `memetrade_accounts` ganha `state=blocked`. A contagem passa a rodar também com o cadastro desligado; nesse caso só o bloqueio é contado, e as outras duas ficam em zero.
- Com o cadastro ligado, uma conta bloqueada sai de `pending` e `refused`.
- A falha ao ler a situação ou ao travar a conta usa o contador da U4, nos dois estados do cadastro.

## OD-4. Alertas

Nenhum novo. O alarme de situação ilegível passa a valer com o cadastro desligado, e o runbook diz isso.
