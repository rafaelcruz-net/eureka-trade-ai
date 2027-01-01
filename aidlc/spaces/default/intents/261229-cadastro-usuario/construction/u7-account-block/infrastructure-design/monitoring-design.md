# Monitoramento: U7 `u7-account-block`

Fontes: `observability-design.md`, `reliability-design.md` RD-5, `security-design.md`, `performance-design.md`, `scalability-design.md`, `logical-components.md`, `components.md`, `functional-spec.md` F1 e F2 e `contract-summary.md` C11.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `memetrade_accounts{state=blocked}` | API, a cada minuto | nenhum | quantas contas estão bloqueadas |
| `memetrade_accounts`, `pending` e `refused` | API, já existem | nenhum | deixam de contar as bloqueadas |
| contador de situação ilegível da U4 | API e worker, já existe | 3 falhas em 15 minutos | passa a contar também com o cadastro desligado |

O contador da U4 mantém o nome e o alarme de hoje.

## Alerts

Nenhum novo. O runbook `cadastro-publicacao.md` ganha:

1. na seção do alarme de situação ilegível, que desligar o cadastro **não** o resolve mais: as rotas fechadas e as compras continuam dependendo dessa leitura;
2. uma seção sobre bloqueio: conferir se vale, o que a pessoa ainda pode fazer, não bloquear durante uma implantação e o que fazer antes de voltar a imagem;
3. a consulta das exclusões a repetir, agora também com o bloqueio;
4. na seção de ligar e desligar, que com o cadastro desligado só uma conta bloqueada é barrada;
5. na seção de volta, a consulta das contas bloqueadas, os dois kill switches e o aviso de que a imagem antiga não vê bloqueio.

O `cadastro-local.md` ganha uma linha: o bloqueio vale no ambiente local mesmo com o cadastro desligado.

## SLIs / SLOs

Nenhum novo. As rotas entram no indicador de disponibilidade de hoje.

## Logs & Tracing

Uma linha por chamada, com o modelo da rota, o resultado, a duração, quem agiu e o id interno da conta. O identificador de correlação liga a chamada aos eventos da conta e dos bots. Nunca o motivo.
