# Esteira de CI/CD — U4 `u4-real-close-delete`

Nenhum workflow muda. Só o responsável do projeto altera `.github/workflows/` e `scripts/verify.sh`.

## Estágios e portões

| Estágio | Onde roda | O que a U4 acrescenta | Portão |
|---|---|---|---|
| Hook de pré-commit | máquina do responsável | — | Gitleaks |
| `backend` (`ci`) | todo push e PR | Testes Java da U4 no `mvnw verify`, com JaCoCo no piso de 80%. Escritos antes do código:<br>• estados e idempotência das ordens `CLOSE_REQUEST`;<br>• quantidade limitada ao bot;<br>• fim de todo item;<br>• caminhos de cancelamento e o ramo do kill switch na barreira e no recheck;<br>• regras de exclusão REAL e disputas.<br>Também entram:<br>• `Migration0034IT` e as contagens dos testes de migração;<br>• ArchUnit, incluindo `realexecution` sem `pnl` e repositórios com tenant;<br>• o teste "REAL desligado por padrão" com as duas flags;<br>• `RuntimeSettingsGuardWorkerCountTest` (31);<br>• `ProcessRoleContextIT`;<br>• as medidas sem portão `RealCloseRequestTimingIT`, `RealCloseTenTokensIT` e `RealCloseRequestPlanIT`. | falha bloqueia; `main` vermelha é corrigida no commit seguinte |
| `frontend` (`ci`) | todo push e PR | Jest do diálogo M5 do bot REAL, com os motivos e "Encerrar posições", e da tela M6 REAL, com cada situação, "Tentar de novo" e `REAL_DISABLED`; lint, formatação e tipos | piso de 80% |
| `contract` e `check:api` (`ci`) | todo push e PR | `openapi-guest.yaml` com os códigos novos do pedido e da exclusão; tipos do app web regenerados | quebra de contrato falha |
| `smoke` e `e2e` (`ci`) | todo push; `e2e` só em `main` | O spec novo `e2e/zz-real-close-delete`, no validador local com a flag ligada pelo `docker-compose.real.yml`:<br>1. um bot REAL compra e é parado;<br>2. pede o encerramento e espera "Vendida";<br>3. exclui o bot;<br>4. confere o P&L REAL com a marca "Excluído", em SOL;<br>5. confere a largura de 360 px.<br>O responsável o acrescenta ao `verify.sh` depois de `zz-real-discovery` [Q2]. | `bash scripts/verify.sh` |
| `security` | todo push e PR | — | Crítico ou Alto bloqueia |
| Testes do Terraform (à mão) | máquina do responsável | `services_secrets.tftest.hcl` com o pool de 39 e o teste da flag desligada por padrão | rodam antes do próximo `apply` (`team.md`) |
| `load-test` (manual) | sob pedido | Cenário `real` com o bot 3 de cada carteira parado, encerrado e excluído. O relatório traz o tempo por pedido e a contagem por situação final. Portão: nenhum pedido preso, nenhuma segunda transação por chave e nenhuma diferença no ledger. | exigido verde no mesmo SHA para implantar, porque a mudança toca o REAL |

## Implantação

- **Caminho.** Só pelo `deploy.yml`, no Environment `mainnet`, com a aprovação do fundador. O `deploy.yml` ainda não existe: ele e o ajuste do `WorkflowsTest` são pré-requisitos da primeira implantação, já registrados na `team.md`.
- **Portões.** `ci` e `security` verdes no SHA, mais o `load-test` `real` verde do mesmo SHA.
- **Ordem.**
  1. A migração `0034` roda antes das imagens novas.
  2. Atualização rolling da API e do worker, com o `SCHEDULER_POOL_SIZE` 31 e o `DB_POOL_MAX_SIZE` 39 do Terraform na mesma implantação. A imagem anterior aceita os valores novos, porque a faixa dela vai até 32.
  3. Smoke e janela de observação de 10 minutos.
- **Flag.** A U4 entra com `real_close_requests_enabled = false`. A flag é ligada numa implantação separada e auditada, só no `tfvars` da `mainnet`, depois que a imagem da U4 está em serviço. O primeiro uso é na carteira do fundador.
- **Segredos.** Nenhum segredo novo.

## Rollback

Os passos estão em `infrastructure-specification.md`, na seção Rollback:
1. desligar a flag e o REAL;
2. voltar as imagens;
3. respeitar o piso da primeira imagem da U4 depois da primeira ordem `CLOSE_REQUEST`.

O runbook `docs/runbooks/real-close-request.md` traz a consulta e o roteiro do ensaio.

## Pendências do responsável

- Acrescentar `e2e/zz-real-close-delete` ao `verify.sh`, depois de `e2e/zz-real-discovery`.
- Antes da primeira implantação: o `deploy.yml` e o ajuste do `WorkflowsTest` (`team.md`). O `deploy.yml` também é pré-requisito de ligar a flag do encerramento.
- Antes da primeira implantação da U4: aplicar a troca do RDS `app` para `db.t4g.small`, numa implantação de infraestrutura separada, e conferir o `max_connections`.

## Sources

- `infrastructure-design-questions.md` (Q1 e Q2).
- `nfr-requirements-questions.md` (Q4) e `construction/u4-real-close-delete/nfr-design/`.
- `aidlc/spaces/default/memory/team.md` (Way of Working, Testing Posture, Deployment) e `project.md` (specs `zz-`, `TableScroll`).

## Assumptions & Open Questions

1. [assumption] O spec `zz-real-close-delete` roda no mesmo ambiente dos specs `real-*`, com o validador local, o KMS simulado e a Jupiter simulada que o `verify.sh` já sobe, e com a flag ligada pelo overlay do REAL.
