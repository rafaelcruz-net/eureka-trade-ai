# Esteira de CI/CD — U3 `u3-real-discovery`

Nenhum workflow muda [Q2]. Só o responsável do projeto altera `.github/workflows/` e `scripts/verify.sh`.

## Estágios e portões

| Estágio | Onde roda | O que a U3 acrescenta | Portão |
|---|---|---|---|
| Hook de pré-commit | máquina do responsável | — | Gitleaks |
| `backend` (`ci`) | todo push e PR | Testes Java da U3 no `mvnw verify`, com JaCoCo no piso de 80%:<br>• unidade da `RealDiscoveryAcceptancePolicy` e da seleção com a lista (escritos antes do código);<br>• ITs do aceite (etapa 3, seleção, `start`, idempotência, disputa, append-only com o papel da aplicação);<br>• ITs das falhas da leitura e da saída de token bloqueado;<br>• `Migration0033IT`, `CycleSelectionRecordCompatibilityIT` (a imagem anterior lê o registro) e os testes de migração com os changesets novos;<br>• ArchUnit (`ONLY_SELECTION_READER_READS_BLOCKED_MINTS` e a regra de tenant cobrindo o repositório novo);<br>• o teste obrigatório "REAL desligado por padrão" com um bot REAL em descoberta;<br>• as medidas sem portão (`RealDiscoveryAcceptanceTimingIT`, `RealDiscoveryCandidatesPlanIT`, `RealDiscoveryAcceptancePlanIT`). | falha bloqueia; `main` vermelha é corrigida no commit seguinte |
| `frontend` (`ci`) | todo push e PR | Jest da confirmação do assistente (M3) e da edição da seleção (M10): aviso, caixa desmarcada, botão desativado, desmarcar ao mudar e mensagem do 422; lint, formatação e tipos | piso de 80% |
| `contract` e `check:api` (`ci`) | todo push e PR | `openapi-guest.yaml` com `realDiscoveryAccepted` no rascunho e na seleção e o código `REAL_DISCOVERY_ACCEPTANCE_REQUIRED`; tipos do app web regenerados | quebra de contrato falha |
| `smoke` e `e2e` (`ci`) | todo push; `e2e` só em `main` | O spec novo `e2e/zz-real-discovery` faz o seguinte no validador local:<br>• cria um bot REAL em descoberta pela M3, com o aceite;<br>• confere que sem a caixa o botão não envia;<br>• bloqueia um mint do filtro pela tela do administrador;<br>• confere que ele não aparece em "Tokens do último ciclo";<br>• confere 360 px.<br>Muda a conta do smoke, por isso o prefixo `zz-` (`project.md`). O responsável o acrescenta ao `verify.sh` depois de `zz-bot-deletion` [Q2]. | `bash scripts/verify.sh` |
| `security` | todo push e PR | — | Crítico ou Alto bloqueia |
| `load-test` (manual) | sob pedido | Cenário `real` com o bot 2 de cada carteira em descoberta, 50 mints bloqueados e os grupos com a razão 1,2 em `real-stats.mjs`; testes `node:test` em `load-test-real.test.mjs` | exigido verde no mesmo SHA para implantar, porque a mudança toca o REAL |

## Implantação

- **Caminho.** Só pelo `deploy.yml`, no Environment `mainnet`, com aprovação do fundador. O `deploy.yml` ainda não existe: ele e o ajuste do `WorkflowsTest` para `id-token: write` são pré-requisitos da primeira implantação, já registrados na `team.md`.
- **Rolling.** Durante a atualização, tarefas antigas e novas convivem. As antigas continuam lendo o registro do ciclo, porque a U3 não grava valor de estado novo (RD-4).
- **Portões.** `ci` e `security` verdes no SHA, mais o `load-test` `real` verde do mesmo SHA.
- **Ordem.**
  1. A migração `0033` roda antes das imagens novas (expand-contract).
  2. Atualização rolling da API e do worker.
  3. Smoke e janela de observação de 10 minutos.
- **Primeiro uso.** Na mainnet, a descoberta no REAL é usada primeiro só pela carteira do fundador, com teto baixo, antes de qualquer convidado no REAL (`project.md`, Mandated).
- **Segredos.** Nenhum segredo nem configuração nova.

## Rollback

- **Como.** Primeiro o REAL é desligado ou o kill switch é acionado. Depois voltam só as imagens, e a migração fica.
- **O que se vê.** A versão anterior não deixa validar bot REAL novo em descoberta. O runbook pede pausar os bots REAL em descoberta antes de religar o REAL numa versão anterior (`infrastructure-specification.md`, Rollback) [Q3].
- **Ensaio.** O ensaio do runbook ganha o roteiro do bot em descoberta na carteira do fundador.

## Pendências do responsável

- Acrescentar `e2e/zz-real-discovery` ao `verify.sh`, depois de `e2e/zz-bot-deletion`.
- Antes da primeira implantação: o `deploy.yml` e o ajuste do `WorkflowsTest` (`team.md`).

## Sources

- `infrastructure-design-questions.md`, Q2 e Q3 [Q2, Q3].
- `aidlc/spaces/default/memory/team.md` (Way of Working, Testing Posture, Deployment) e `project.md` (specs `zz-`, REAL primeiro na carteira do fundador).

## Assumptions & Open Questions

1. [assumption] O spec `zz-real-discovery` roda no mesmo ambiente dos specs `real-*`, com o validador local e o KMS simulado que o `verify.sh` já sobe. Ele não precisa de serviço novo na composição.
