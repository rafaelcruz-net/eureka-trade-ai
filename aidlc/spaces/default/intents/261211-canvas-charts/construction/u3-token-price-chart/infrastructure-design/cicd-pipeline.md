# CI e entrega — U3 `u3-token-price-chart`

Base:
- `team.md` (Way of Working, Testing Posture e Deployment);
- `project.md` (Walking Skeleton: prova do ponto de controle pelo run do `ci`; Testing Posture: listas fechadas antes do push e GC e heap no relatório de carga; Corrections: erro 429 do Maven);
- `functional-design/functional-spec.md` e `rules.md` (BR6.3);
- `nfr-design/performance-design.md` (cenário de carga, Q1 A de NFR Design), `reliability-design.md` e `security-design.md`;
- `infrastructure-design-questions.md` (as decisões e a confirmação do resumo);
- `infrastructure-specification.md` e `monitoring-design.md` desta Unit;
- o código de `scripts/load/charts.mjs` (sementes por SQL, `passBetween` só com `pass="pnl"`, `DURATION_S` de 600 s) e `.github/workflows/load-test.yml` (só leitura).

Nenhum workflow muda nesta Unit. Só o fundador altera `.github/workflows/`. As linhas do `verify.sh` também não mudam: o spec que cobre a Unit é o `e2e/u4-discovery` ampliado (o painel do token aberto com o gráfico, sem violação de CSP), que já roda nele (NFR12.4).

## Do commit ao ponto de controle

1. **Antes do push:** rodar os testes antigos com lista fechada que a rota, o changeset e a passada alcançam, porque são eles que deixam a CI vermelha quando entra algo novo (`project.md`, NFR12.5):
   - `RouteRegistryTest`, com a rota em `tenancy/route-registry.yml` como `scope: GLOBAL`, ao lado da avaliação e da tendência. O registro só exige `negativeTest` nas rotas `CLIENT` e `ADMIN`; no lugar dele, como na U2, um teste de integração confere que duas contas recebem a mesma resposta para o mesmo token, a mesma janela e o mesmo instante (relógio fixo) e que a resposta não tem campo de conta (NFR4.2);
   - `U7ContractsTest`, o catálogo de códigos de erro (com o `TOKEN_NOT_FOUND`) e os testes de contrato do OpenAPI;
   - as contagens de changesets dos `Migration00xxIT` que voltam o `0035` ou o changeset novo;
   - o `RetentionEnforcerDeclarationTest`, conferido mesmo com a tabela horária fora do catálogo de retenção (NFR13.1).
2. O commit vai direto em `main`, em inglês e com prefixo do tipo, citando a Unit, por exemplo `feat: canvas-charts u3-token-price-chart - ...`.
3. O workflow `ci` roda no push:
   - **`backend`:** `mvnw verify`, com Spotless, os testes de unidade e de integração (Testcontainers com as migrações da aplicação: hora inteira ou nada, `lock_timeout`, repetição sem duplicata, limpeza em lotes com orçamento, `EXPLAIN` sem `Seq Scan` nas instruções da hora e das três janelas, estouro do tempo máximo em `503` com o pool de volta, volume de 168 linhas por token), JaCoCo com 80%, o enforcer e o ArchUnit (fronteira do `scanner` pelo `PriceHistoryQuery.series`, a regra nova da passada sem adaptador de fonte nem cliente HTTP, sem `double` nem `float`, sem `now()` no domínio) e o `promtool check rules`, que não é afetado porque `infra/observability/` não muda;
   - **`frontend`:** lint (inclusive `react/forbid-dom-props` e `react/forbid-component-props`), formatação, tipos e Jest com 80% no `apps/web`, com a geometria dos 48 pontos abaixo de 16 ms, a ausência do atributo `style` e os pares novos de contraste nos dois temas;
   - **`contract`:** os testes de contrato do OpenAPI e o `check:api` do `apps/web`, que confere os tipos gerados da rota da série de preço;
   - **`smoke`:** `bash scripts/verify.sh`, com o `e2e/u4-discovery` ampliado;
   - **`admin`** e **`txsigner`:** sem mudança;
   - **`e2e`:** no push para `main`, depois dos demais jobs, roda o `verify.sh` de novo.
4. O workflow `security` roda Gitleaks, CodeQL, OWASP Dependency-Check e `pnpm audit`. Nenhuma dependência nova entra: a lista fechada do `real-lint.test.ts` e o `pom.xml` da API não mudam (NFR11.2).
5. **Ponto de controle:** o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto; o `scripts/verify-checkpoint.sh` não roda mais o `verify.sh` local (`project.md`, desde 2026-12-12).

## Etapa a etapa e o que barra

| Etapa | Barra quando |
|---|---|
| Antes do push | uma lista fechada alcançada pela rota, pelo changeset ou pela passada não foi atualizada |
| `backend` | um teste, um `EXPLAIN` com `Seq Scan`, o ArchUnit, a cobertura abaixo de 80% ou o Spotless falha |
| `frontend` | o lint, os tipos, o Jest, a cobertura, o contraste ou os termos proibidos falham |
| `contract` | o contrato muda sem os tipos gerados, ou uma mudança quebra o contrato |
| `smoke` e `e2e` | qualquer spec falha, inclusive o `u4-discovery` ampliado (gráfico no painel, lacuna, 360 px e CSP) |
| `security` | aparece um achado Crítico ou Alto |
| Ponto de controle | a CI não está verde no commit, a árvore tem mudança fora dos registros do AI-DLC ou o commit não está no remoto |

Um erro 429 do Maven Central é falha de infraestrutura: repete-se só o job que falhou e registra-se o defeito, sem mudar o código. Um teste instável é tratado como defeito.

## Carga

O cenário `charts` (`scripts/load/charts.mjs`) é ampliado pela geração de código desta Unit [Q1 A de NFR Design]:

1. **Semeadura por SQL, no padrão de hoje:** 5 000 tokens com mints sintéticos válidos em Base58 gerados no código do cenário; cerca de 2,9 milhões de amostras de 5 min nas duas fontes simuladas (5 000 × 288 × 2); a observação atual que põe os tokens na lista do scanner; e cerca de 20 000 pontos horários com mais de 7 dias, para a limpeza ter mais de um lote. O volume, estimado em menos de 1 GB com os índices, cabe no disco do runner, e o tempo da semeadura entra no relatório.
2. **Recuperação dentro da janela de medida:** o cenário esvazia os pontos horários recentes no fim do aquecimento, não antes, para a primeira passada do preço depois disso (no máximo 5 min, mais a passada do P&L que roda antes dela) fazer a recuperação de 23 horas dentro dos 600 s de `DURATION_S`. O `passBetween` passa a ler também `pass="price"`. Se nenhuma passada do preço com mais de uma hora gravada terminar dentro da janela, o run reprova como "medida inválida"; a correção é medir de novo, nunca alongar a janela sem decisão do fundador, porque os minutos do Actions são dele (D-20).
3. **Mesmas pessoas, mesma janela:** as 20 pessoas leem a série do P&L, a lista, a tendência e a série de preço (abre o detalhe, lê o `1h`, troca para o `4h` e o `1D` e relê a cada 5 min) enquanto a recuperação roda, dentro do limite comum de 60 leituras por minuto por pessoa (NFR5.6).
4. **Asserções:** p95 ≤ 1 s em cada rota e, na série de preço, em cada janela (cada pedido é marcado com a janela); API e `worker` abaixo de 900 MB com a passada rodando (NFR1.1, NFR1.2).
5. **Relatório, sem portão:** as pausas do GC e o heap usado (`project.md`, NFR1.3); a duração da passada; as horas gravadas até o orçamento e as que ficaram para a seguinte; a hora e o lote de limpeza mais lentos, contra o gatilho de 20 s; o `pg_total_relation_size` da tabela horária; e a nota de que a lista e a tendência rodam com 5 000 tokens, sem comparação direta com o relatório da U2 (NFR1.4, NFR5.2).
6. **Teste do cenário:** o `load-test-charts.test.mjs` (`node:test`) confere as contagens da semeadura, a marcação por janela e a reprovação da medida inválida.
7. **Ação do fundador:** a geração de código da U3 entrega um único trecho do `load-test.yml` que substitui os da U1 e da U2: a opção `charts` com a descrição do cenário atualizada e `timeout-minutes` de 150 para `charts`, porque a janela de medida não cresce (BR6.3). Hoje o `load-test.yml` ainda não tem a opção `charts`, e a expressão de `timeout-minutes` só distingue `real` (75) e `pnl-by-mode` (90), com 360 para qualquer outro cenário; os 150 min só valem depois que o fundador colar o trecho. Se o run passar perto do limite por causa da semeadura, o ajuste é do fundador, com o número medido. O `load-test` é manual e não barra o ponto de controle; ele barra a publicação.

## Publicação (fora deste intent, para registro)

- **Fluxo:** o `deploy.yml`, no Environment `mainnet`, com OIDC. O portão é `ci` e `security` verdes no SHA e a aprovação do fundador; como a série de preço e a passada são código do servidor com leitura pesada, também um run verde do `load-test` (`charts`) do mesmo SHA (`team.md`, Deployment).
- **Estratégia:** atualização rolling no ECS, com circuit breaker, smoke e janela de observação de 10 minutos. O changeset é aditivo (expand-contract) e roda antes das tarefas novas, porque a versão antiga não lê a tabela horária.
- **Primeiras horas:** a tabela começa vazia, então o `1D` mostra só `BEFORE_HISTORY` até as primeiras horas serem gravadas; a passada recupera até 23 horas a partir das amostras de 5 min ainda guardadas. O alarme do `1D` atrasado só passa a valer depois do primeiro `L` (`monitoring-design.md`).
- **Volta:** só a imagem volta, sem reverter a migração. A tabela horária fica, sem uso, até a próxima publicação; se a ordem de correção trouxer o índice parcial, ele entra por migração aditiva e também fica.
- **Segredos:** nenhum segredo nem variável nova; as constantes da passada ficam no código e o tempo máximo da rota já está no `application.yml`.

## Assumptions & Open Questions

- [assumption] O `deploy.yml` ainda não existe e é pendência do fundador antes da primeira publicação (`team.md`). Esta Unit não depende dele para fechar.
- [assumption] A semeadura de cerca de 2,9 milhões de amostras cabe no tempo do run sem alongar a janela de medida; o tempo medido vai ao relatório, e um ajuste do `timeout-minutes` é decisão do fundador com esse número.
- [assumption] O trecho do `load-test.yml` com a opção `charts` e o `timeout-minutes` de 150 é pré-requisito da publicação, com dono: o fundador o cola, como o `deploy.yml`, antes de qualquer implantação com as rotas de série. Até lá, o cenário `charts` não pode ser escolhido no workflow, e o portão de carga da publicação fica sem run verde.
- [assumption] Se o run sair como "medida inválida" duas vezes seguidas (nenhuma passada do preço com mais de uma hora gravada dentro dos 600 s), o fundador reduz a recuperação semeada (por exemplo, de 23 para 12 horas esvaziadas) e roda de novo, sem alongar a janela; o relatório registra a recuperação usada, e uma recuperação menor que 23 horas fica anotada como desvio da medida de NFR1.4.
