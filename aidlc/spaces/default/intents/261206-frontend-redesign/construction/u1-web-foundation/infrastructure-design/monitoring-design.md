# Monitoramento — U1 `u1-web-foundation`

Base: `construction/u1-web-foundation/nfr-design/logical-components.md` e `security-design.md`, `infrastructure-specification.md` e as regras de alerta de hoje em `infra/observability/`.

A Unit só troca a camada visual do `apps/web`, roda só localmente e não cria serviço, métrica nem alerta novo. As regras de alerta de `infra/observability/` não mudam.

| O que observar | Como | Onde | Ação |
|---|---|---|---|
| Violação da CSP no navegador | spec novo da CSP (evento `securitypolicyviolation`, erros de console e `style=` no HTML) | `verify.sh` e o job `e2e` da CI | a falha deixa o commit vermelho e é corrigida no commit seguinte (`team.md`) |
| Política da CSP afrouxada | teste Jest do `buildCsp` | job `frontend` da CI | a falha deixa o commit vermelho |
| Pacote fora da lista fechada | `real-lint.test.ts` | job `frontend` da CI | a falha deixa o commit vermelho |
| Saúde do contêiner `web` | healthcheck de hoje (`/api/health`) | Docker Compose | sem mudança |
| Tamanho do JavaScript por rota | `next build`, antes e depois | resumo da Unit | aumento acima de 20% explicado; sem alerta |

Não há painel nem alerta em produção nesta Unit: a publicação na AWS vem depois.
