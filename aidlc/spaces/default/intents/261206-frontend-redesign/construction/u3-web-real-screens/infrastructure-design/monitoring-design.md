# Monitoramento — U3 `u3-web-real-screens`

Base: `construction/u3-web-real-screens/nfr-design/logical-components.md` e `security-design.md`, `infrastructure-specification.md` e as regras de alerta de hoje em `infra/observability/`.

A Unit só troca o visual das telas do REAL e tira o CSS antigo do `apps/web`. Ela roda só localmente e não cria serviço, métrica nem alerta novo. As regras de alerta de `infra/observability/` não mudam.

| O que observar | Como | Onde | Ação |
|---|---|---|---|
| Violação de CSP ou rolagem lateral nas telas do REAL e nas quatro telas tocadas pela camada base | spec `e2e/u3-real-csp` | `verify.sh` e os jobs `smoke` e `e2e` | a falha deixa o commit vermelho e é corrigida no commit seguinte (`team.md`) |
| Volta do CSS escrito à mão ou de uma classe antiga | teste de guarda do CSS | job `frontend` | idem |
| Saque indisponível com o kill switch | testes de hoje e o `real-ops` | jobs `frontend`, `smoke` e `e2e` | idem |
| Pacote fora da lista fechada | `real-lint.test.ts` | job `frontend` | idem |
| Tamanho do JavaScript e do CSS | `next build`, antes e depois, com a origem anotada | seção "Tamanho do JavaScript por rota" do `code-summary.md` da U3 | aumento acima de 20% explicado; sem alerta |

Não há painel nem alerta em produção nesta Unit: a publicação na AWS vem depois.
