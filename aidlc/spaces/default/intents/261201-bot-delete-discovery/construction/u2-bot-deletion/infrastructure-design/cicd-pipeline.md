# Esteira de CI/CD — U2 `u2-bot-deletion`

Nenhum workflow muda [Q2]. Só o responsável do projeto altera `.github/workflows/`.

## Estágios e portões

| Estágio | Onde roda | O que a U2 acrescenta | Portão |
|---|---|---|---|
| Hook de pré-commit | máquina do responsável | — | Gitleaks |
| `backend` (`ci`) | todo push e PR | Testes Java da U2 no `mvnw verify`, com JaCoCo no piso de 80%:<br>• unidade das regras de exclusão (escritos antes do código);<br>• ITs de transação, disputa, idempotência, privacidade e ledger;<br>• `AuditLanesIT`;<br>• `Migration0032IT`;<br>• ArchUnit (`ONLY_THE_404_PATH_ASKS_OTHER_TENANTS` ampliada e `PNL_SEES_ONLY_BOT_OWNERSHIP`);<br>• as medidas sem portão (`BotDeletionTimingIT`, `BotDeletionNotFoundTimingIT`, `BotDeletionPlanIT`). | falha bloqueia; `main` vermelha é corrigida no commit seguinte |
| `frontend` (`ci`) | todo push e PR | Jest do diálogo de exclusão, do aviso "Desfazer", da linha "Excluído" e da tela "Bot não encontrado"; lint, formatação e tipos | piso de 80% |
| `contract` e `check:api` (`ci`) | todo push e PR | `openapi-guest.yaml` com as duas rotas e o campo `deletionKind`; tipos do app web regenerados | quebra de contrato falha |
| `smoke` e `e2e` (`ci`) | todo push; `e2e` só em `main` | O spec novo `zz-bot-deletion` muda a conta do smoke, por isso o prefixo `zz-` (`project.md`). O responsável o acrescenta ao `verify.sh` depois de `zz-discovery-paper` [Q2]. | `bash scripts/verify.sh` |
| `security` | todo push e PR | — | Crítico ou Alto bloqueia |
| `load-test` (manual) | sob pedido | `pnl-by-mode` e `u5` com 30% de bots excluídos | exigido verde no mesmo SHA para implantar, porque a mudança toca o P&L |

## Implantação

- **Caminho.** Só pelo `deploy.yml`, no Environment `mainnet`, com aprovação do fundador.
- **Portões.** `ci` e `security` verdes no SHA, mais o `load-test` verde do mesmo SHA.
- **Ordem.** A migração `0032` roda antes das imagens novas (expand-contract). Depois entra a atualização rolling da API e do worker, com o smoke e a janela de observação de 10 minutos.
- **Segredos.** Nenhum segredo novo. A janela do desfazer tem o padrão no `application.yml`.

## Rollback

- **Como.** Voltam só as imagens. A migração fica.
- **O que se vê.** Os bots excluídos reaparecem parados na versão anterior e voltam a ficar escondidos com a U2 (`infrastructure-specification.md`, Rollback) [Q3].
- **Ensaio.** O ensaio da seção 8 do runbook ganha o roteiro de excluir, voltar e reimplantar.

## Pendências do responsável

- Acrescentar `e2e/zz-bot-deletion` ao `verify.sh`, depois de `e2e/zz-discovery-paper`.

## Sources

- `infrastructure-design-questions.md`, Q2 e Q3 [Q2, Q3].
- `aidlc/spaces/default/memory/team.md` (Way of Working, Testing Posture, Deployment) e `project.md` (specs `zz-`).

## Assumptions & Open Questions

None.
