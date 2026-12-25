# CI Pipeline: perguntas

Nenhuma pergunta nova. Os quatro temas da etapa já têm resposta nas práticas do time e neste intent.

## Sources

- [scope] Workflow-selected scope: `mvp`.
- `team.md` (Way of Working, Testing Posture, Deployment) e `project.md`.
- `construction/build-and-test/build-and-test-summary.md` e `test-results.md`.
- Os `code-summary.md` e os `textos-prontos/` das partes U1, U5 e U6.
- Os arquivos de `.github/workflows/` no commit `c21d49e`.

## Já decidido

| Tema | Resposta | Onde |
|---|---|---|
| Ferramenta de CI | GitHub Actions | `team.md`, Way of Working |
| Branches | tronco único, `main`, com commit direto; `main` vermelha se corrige no commit seguinte | `team.md`, Way of Working |
| Portões | `ci` e `security` verdes no commit; piso de 80% de linhas; carga verde no mesmo SHA antes de publicar as rotas novas | `team.md`, Testing Posture e Deployment |
| Artefatos | imagens marcadas com o SHA; o site publica a saída do build do SHA aprovado | `team.md`, Deployment; `docs/runbooks/site-publication.md` |
| Quem altera os workflows | só o fundador; o AI-DLC entrega o texto pronto | `team.md`, Way of Working |
| Testes do Terraform | rodam à mão; levá-los para a CI é pendência do fundador | `team.md`, Pendências da CI |

## Assumptions & Open Questions

None.
