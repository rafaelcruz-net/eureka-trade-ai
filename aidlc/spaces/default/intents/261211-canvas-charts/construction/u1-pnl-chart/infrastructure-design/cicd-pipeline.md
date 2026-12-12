# CI e entrega — U1 `u1-pnl-chart`

Base:
- `team.md` (Way of Working, Walking Skeleton, Testing Posture e Deployment);
- `project.md` (Mandated: CI verde no ponto de controle; Corrections: erro 429 do Maven);
- `inception/delivery-planning/bolt-plan.md` (B1);
- `infrastructure-specification.md` e `monitoring-design.md` desta Unit.

Nenhum workflow muda nesta Unit. Só o fundador altera `.github/workflows/` e as linhas de spec do `verify.sh`.

## Do commit ao ponto de controle

1. O commit vai direto em `main`, em inglês e com prefixo do tipo, citando a Unit, por exemplo `feat: canvas-charts u1-pnl-chart - ...`.
2. O workflow `ci` roda no push:
   - **`backend`:** `mvnw verify`, com Spotless, os testes de unidade e de integração (Testcontainers), JaCoCo com 80%, o enforcer e o ArchUnit, que inclui as regras novas: `shared.scheduling`, `accountsWithPaperBots`, `PaperTotalAt` e as listas fechadas;
   - **`frontend`:** lint, formatação, tipos e Jest com 80% no `apps/web`;
   - **`contract`:** os testes de contrato do OpenAPI e o `check:api` do `apps/web`, que confere os tipos gerados da rota nova;
   - **`smoke`:** `bash scripts/verify.sh`;
   - **`txsigner`:** sem mudança;
   - **`e2e`:** no push para `main`, depois dos demais jobs, roda o `verify.sh` de novo.
3. O workflow `security` roda Gitleaks, CodeQL, OWASP Dependency-Check e `pnpm audit`. Nenhuma dependência nova entra.
4. **Ação do fundador:** acrescentar ao `verify.sh` a linha do spec novo da fatia (pasta `zz-`, depois do `zz-paper-real-unico`), com o texto pronto da geração de código. O ponto de controle do B1 só fecha com essa linha.
5. **Ponto de controle:** `bash scripts/verify-checkpoint.sh`. Se a máquina não aguentar o `verify.sh` local, vale o run verde do `ci` do mesmo commit, com a árvore limpa e o commit no remoto.

## Etapa a etapa e o que barra

| Etapa | Barra quando |
|---|---|
| `backend` | um teste, o ArchUnit, a cobertura abaixo de 80% ou o Spotless falha |
| `frontend` | o lint (inclusive `react/forbid-dom-props`), os tipos, o Jest, a cobertura, o contraste ou os termos proibidos falham |
| `contract` | o contrato muda sem os tipos gerados, ou uma mudança quebra o contrato |
| `smoke` e `e2e` | qualquer spec falha, inclusive o novo da fatia (lacuna, legenda, 360 px e CSP) |
| `security` | aparece um achado Crítico ou Alto |
| Ponto de controle | o `verify-checkpoint.sh` falha ou a CI não está verde no commit |

Um erro 429 do Maven Central é falha de infraestrutura: repete-se só o job que falhou e registra-se o defeito, sem mudar o código. Um teste instável é tratado como defeito.

## Carga

- O cenário novo em `scripts/load/` mede a rota da série com 20 pessoas (p95 até 1 s, contêiner abaixo de 900 MB) e a passada com 1 000 contas, e registra o GC e o heap.
- **Ação do fundador:** colar no `load-test.yml` o trecho pronto do cenário novo. O `load-test` é manual e não barra o ponto de controle. Ele barra a publicação, que fica fora deste intent.

## Publicação (fora deste intent, para registro)

- **Fluxo:** o `deploy.yml`, no Environment `mainnet`, com OIDC. O portão é `ci` e `security` verdes no SHA, mais a aprovação do fundador. Como a Unit acrescenta uma leitura pesada, o portão também pede um run verde do `load-test` do mesmo SHA.
- **Estratégia:** atualização rolling no ECS, com circuit breaker. A migração é aditiva e roda antes das tarefas novas, porque a tabela nova não é lida pela versão antiga.
- **Volta:** só as imagens voltam, sem reverter a migração. A tabela nova fica, sem uso, até a próxima publicação.
- **Segredos:** nenhum segredo novo. As variáveis de pool são valores comuns do Terraform.

## Assumptions & Open Questions

- [assumption] O `deploy.yml` ainda não existe e é pendência do fundador, antes da primeira publicação (`team.md`). Esta Unit não depende dele para fechar o B1.
