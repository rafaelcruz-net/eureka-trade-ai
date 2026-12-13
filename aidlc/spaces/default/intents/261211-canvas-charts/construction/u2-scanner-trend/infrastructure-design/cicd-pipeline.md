# CI e entrega — U2 `u2-scanner-trend`

Base:
- `team.md` (Way of Working, Testing Posture e Deployment);
- `project.md` (Walking Skeleton: prova do ponto de controle pelo run do `ci`; Testing Posture: listas fechadas antes do push e GC e heap no relatório de carga; Corrections: erro 429 do Maven);
- `functional-design/functional-spec.md` e `rules.md` (BR5.2);
- `infrastructure-design-questions.md` (as decisões e a confirmação do resumo);
- `infrastructure-specification.md` e `monitoring-design.md` desta Unit;
- o trecho do cenário `charts` em `u1-pnl-chart/infrastructure-design/cicd-pipeline.md` e `u1-pnl-chart/code-generation/code-summary.md`.

Nenhum workflow muda nesta Unit. Só o fundador altera `.github/workflows/`. As linhas do `verify.sh` também não mudam: o spec que cobre a Unit é o `u1-walking-skeleton/smoke.spec.ts`, que já roda nele (NFR12.4).

## Do commit ao ponto de controle

1. **Antes do push:** rodar os testes antigos com lista fechada que a Unit alcança, porque a rota nova os deixa vermelhos (`project.md`): `RouteRegistryTest`, `U7ContractsTest`, os testes de contrato do OpenAPI e a regra ArchUnit da lista pública do `marketdata` (NFR12.5).
2. O commit vai direto em `main`, em inglês e com prefixo do tipo, citando a Unit, por exemplo `feat: canvas-charts u2-scanner-trend - ...`.
3. O workflow `ci` roda no push:
   - **`backend`:** `mvnw verify`, com Spotless, os testes de unidade e de integração (Testcontainers, inclusive o `EXPLAIN` sem `Seq Scan`, o estouro do tempo máximo em `503` e o número fixo de consultas da lista), JaCoCo com 80%, o enforcer e o ArchUnit (fronteira do `scanner` pelo `PriceHistoryQuery`, sem `double` nem `float`, sem `now()` no domínio);
   - **`frontend`:** lint (inclusive `react/forbid-dom-props`), formatação, tipos e Jest com 80% no `apps/web`, com os pares novos de contraste nos dois temas e os testes ajustados que contam colunas ou leem a ordem do Tab, listados no resumo da Unit;
   - **`contract`:** os testes de contrato do OpenAPI e o `check:api` do `apps/web`, que confere os tipos gerados da rota da tendência e do campo `change24h`;
   - **`smoke`:** `bash scripts/verify.sh`, com o `smoke.spec.ts` ampliado (cabeçalhos "24h" e "Tendência", variação `unknown` no selo neutro, célula da tendência nunca vazia);
   - **`admin`** e **`txsigner`:** sem mudança;
   - **`e2e`:** no push para `main`, depois dos demais jobs, roda o `verify.sh` de novo.
4. O workflow `security` roda Gitleaks, CodeQL, OWASP Dependency-Check e `pnpm audit`. Nenhuma dependência nova entra (NFR11.2).
5. **Ponto de controle:** o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto; o `scripts/verify-checkpoint.sh` não roda mais o `verify.sh` local (`project.md`, desde 2026-12-12).

## Etapa a etapa e o que barra

| Etapa | Barra quando |
|---|---|
| Antes do push | uma lista fechada alcançada pela Unit não foi atualizada |
| `backend` | um teste, o ArchUnit, a cobertura abaixo de 80% ou o Spotless falha |
| `frontend` | o lint, os tipos, o Jest, a cobertura, o contraste ou os termos proibidos falham |
| `contract` | o contrato muda sem os tipos gerados, ou uma mudança quebra o contrato |
| `smoke` e `e2e` | qualquer spec falha, inclusive as conferências novas do `smoke.spec.ts` e a largura de 360 px |
| `security` | aparece um achado Crítico ou Alto |
| Ponto de controle | a CI não está verde no commit, a árvore tem mudança fora dos registros do AI-DLC ou o commit não está no remoto |

Um erro 429 do Maven Central é falha de infraestrutura: repete-se só o job que falhou e registra-se o defeito, sem mudar o código. Um teste instável é tratado como defeito.

## Carga

O cenário `charts` da U1 (`scripts/load/charts.mjs`) é ampliado pela geração de código desta Unit:

1. **Semeadura por SQL, antes da medida:** 24 h de amostras de preço de 5 min para os 100 tokens da página, com mints sintéticos válidos em Base58 e as duas fontes simuladas (cerca de 57 600 linhas, o volume local de NFR5.2), no mesmo padrão dos retratos semeados pela U1. Sem isso, a tendência e a referência de 24 h leriam uma tabela quase vazia e o p95 não mediria nada.
2. **Mesmas pessoas, mesma janela:** as 20 pessoas leem a série do P&L, a lista com `change24h` (a cada 15 s) e a tendência com 100 tokens (a cada 5 min e na troca de página) na mesma janela de medida. O grupo `scanner` (60 por minuto, cerca de 4 listas por minuto mais a tendência por pessoa) e o limite da rota da série (30 por minuto) são contados à parte, e o ritmo fica abaixo de cada limite (NFR5.4).
3. **Asserções:** p95 ≤ 1 s por rota; API e `worker` abaixo de 900 MB; 100 itens em todo pedido de tendência com 100 tokens, pelo proxy do Next.js e pelo servidor da API (NFR1.1 a NFR1.3, NFR1.5). Se a URL for cortada, a tela passa a pedir dois lotes de 50, sem mudar o contrato (BR4.2).
4. **Relatório:** as pausas do GC e o heap usado, sem portão (NFR1.4), e quantos tokens tinham amostras.
5. **Teste do cenário:** o `load-test-charts.test.mjs` (`node:test`) confere a montagem da URL de 100 tokens e as asserções novas.
6. **Ação do fundador:** como o cenário `charts` da U1 ainda não está no `load-test.yml`, a geração de código entrega um único trecho que substitui o da U1 (a descrição do cenário e a mesma opção `charts`), mantendo `timeout-minutes` de 150 para `charts`, porque a janela de medida não cresce. Se o run passar perto do limite, o ajuste é do fundador, com o número medido (BR5.2). O `load-test` é manual e não barra o ponto de controle; ele barra a publicação.

## Publicação (fora deste intent, para registro)

- **Fluxo:** o `deploy.yml`, no Environment `mainnet`, com OIDC. O portão é `ci` e `security` verdes no SHA e a aprovação do fundador; como a lista com `change24h` e a tendência são leituras pesadas, também um run verde do `load-test` (`charts`) do mesmo SHA (`team.md`, Deployment).
- **Estratégia:** atualização rolling no ECS, com circuit breaker, smoke e janela de observação de 10 minutos. A Unit não tem migração.
- **Volta:** só a imagem volta. Se a ordem de correção de NFR1.7 trouxer o índice parcial, ele entra por migração aditiva, e a volta continua sendo só da imagem; o índice fica.
- **Segredos:** nenhum segredo nem variável nova; o tempo máximo da tendência fica no `application.yml`.
- **Alarme:** o alarme da razão `NO_REFERENCE` só é avaliado 24 h depois da implantação (`monitoring-design.md`).

## Assumptions & Open Questions

- [assumption] O `deploy.yml` ainda não existe e é pendência do fundador antes da primeira publicação (`team.md`). Esta Unit não depende dele para fechar.
- [assumption] O `load-test.yml` de hoje ainda não tem o cenário `charts` da U1. O trecho que a geração de código da U2 entrega vale sozinho: ele traz a opção `charts` inteira (série do P&L, lista e tendência), sem depender do trecho da U1. A publicação na AWS espera o fundador colar esse trecho e um run verde do `load-test` (`charts`) do mesmo SHA.
