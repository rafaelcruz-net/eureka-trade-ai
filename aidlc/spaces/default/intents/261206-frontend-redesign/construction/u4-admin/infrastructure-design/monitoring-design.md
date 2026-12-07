# Monitoramento — U4 `u4-admin`

Base: `construction/u4-admin/nfr-design/logical-components.md` e `security-design.md`, `infrastructure-specification.md` e as regras de alerta de hoje em `infra/observability/`.

A Unit só troca o visual do `apps/admin`, roda só localmente e não cria serviço, métrica nem alerta novo. As regras de alerta de `infra/observability/` não mudam.

| O que observar | Como | Onde | Ação |
|---|---|---|---|
| Rolagem lateral em 360 px ou violação de CSP no admin | spec `e2e/u4-admin-width` | `verify.sh` e os jobs `smoke` e `e2e` | a falha deixa o commit vermelho e é corrigida no commit seguinte (`team.md`) |
| Pacote fora da lista fechada do admin | `real-lint.test.ts` do admin | job `admin` | idem |
| Tema do admin diferente do web | teste de paridade nos dois apps | jobs `admin` e `frontend` | idem |
| Duração de transição acima de 200 ms | teste Jest das durações do admin | job `admin` | idem |
| Saúde do contêiner `admin` | healthcheck de hoje | Docker Compose | sem mudança |
| Tamanho do JavaScript por rota | `next build` do estágio `build` do `apps/admin/Dockerfile`, antes (último commit verde antes da U4) e depois | seção "Tamanho do JavaScript por rota" do `code-summary.md` da U4 | aumento acima de 20% explicado; sem alerta |

Não há painel nem alerta em produção nesta Unit: a publicação na AWS vem depois.
