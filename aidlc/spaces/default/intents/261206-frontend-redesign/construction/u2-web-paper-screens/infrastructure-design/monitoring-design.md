# Monitoramento — U2 `u2-web-paper-screens`

Base: `construction/u2-web-paper-screens/nfr-design/logical-components.md` e `security-design.md`, `infrastructure-specification.md` e as regras de alerta de hoje em `infra/observability/`.

A Unit só troca o visual das telas PAPER do `apps/web`, roda só localmente e não cria serviço, métrica nem alerta novo. As regras de alerta de `infra/observability/` não mudam.

| O que observar | Como | Onde | Ação |
|---|---|---|---|
| Violação da CSP ou `style=` nas telas da U2 | spec `e2e/zz-u2-screen-width` | `verify.sh` e os jobs `smoke` e `e2e` | a falha deixa o commit vermelho e é corrigida no commit seguinte (`team.md`) |
| Rolagem lateral em 360 px | specs de hoje e o spec novo | `verify.sh` | idem |
| Pacote fora da lista fechada | `real-lint.test.ts` | job `frontend` | idem |
| Duração de transição acima de 200 ms | teste Jest de durações | job `frontend` | idem |
| Teste instável (como o D-U1-1) | nova execução do job e registro no resumo da Unit | CI | registrar como defeito, investigar e corrigir |
| Tamanho do JavaScript por rota | `next build` do estágio `build` do `Dockerfile`; "antes" = a tabela "depois" da U1 (commit `36c5bb6`, o último verde antes da U2); "depois" = o commit final da U2 | seção "Tamanho do JavaScript por rota" do `code-summary.md` da U2 | aumento acima de 20% explicado; sem alerta |

Não há painel nem alerta em produção nesta Unit: a publicação na AWS vem depois.
