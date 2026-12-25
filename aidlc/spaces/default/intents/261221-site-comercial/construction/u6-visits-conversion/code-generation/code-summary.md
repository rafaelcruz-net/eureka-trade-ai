# Resumo da geração de código: U6 `u6-visits-conversion`

A contagem de visitas do site e o resumo de conversão do admin estão prontos e testados na máquina local. Nada foi aplicado na AWS.

- **Commit de partida:** `8c66868`.
- **Falta provar:** os três casos novos de ponta a ponta, que só rodam na CI, e o tempo de resposta sob carga.
- **Com você:** aplicar `textos-prontos/ci.yml.md`, que põe os alertas novos na conferência do job `backend`.

## O que mudou

| Onde | O quê |
|---|---|
| `apps/api`, módulo `sitevisits` | rota pública `POST /api/v1/site/visits`: limite de 60 por minuto por IP, recusa de corpo e de modo, robô declarado fora da conta, no máximo 5 gravações ao mesmo tempo |
| `apps/api`, `shared/web/OriginWindows.java` | regra do limite por IP, que saiu do pedido de convite e agora serve às duas rotas, com janelas separadas |
| Migração `0039-site-visits.sql` | tabela `site_visit_day`, só com o dia e o total |
| `apps/api`, módulo `administration` | `GET /api/v1/admin/waitlist/summary`: visitas, pedidos e conversão de hoje, 7 e 28 dias |
| `apps/admin` | bloco "Resumo do site" no topo da "Lista de espera" |
| `apps/site` | uma chamada por abertura da página, sem efeito na página quando falha |
| `infra/` | dois alertas, dois alarmes no Terraform e a métrica na lista permitida |
| `scripts/load/` | o cenário `waitlist` mede as duas rotas públicas |
| `apps/web` | três casos de ponta a ponta, a captura A18 com o resumo e os tipos gerados do contrato |
| `docs/runbooks/site-publication.md` | seção 9 (ordem, volta, restauração e meta) e os dois alarmes na seção 7 |

Não mudaram: o kit e o tema dos apps, a CSP do site, `.github/workflows/` e o `verify.sh`.

## Decisões

- **A chave da chamada é conferida e esquecida.** Quem repete a mesma chamada conta duas vezes.
- **O modo inválido é recusado antes da guarda comum,** com a mesma resposta e sem linha de auditoria, porque a rota não tem login.
- **A vaga de gravação vem antes da conexão do banco.** Quem espera mais de 2 segundos recebe `503`, e a visita se perde.
- **A conversão vai sempre na resposta,** nula quando não há visitas; a tela mostra "sem dados".

## Resultados

| Suíte | Resultado | Cobertura de linhas |
|---|---|---|
| API, `mvnw verify` completo | 3.255 de unidade e 2.228 de integração, 0 falhas | 92,8% (98,8% nas classes da Unit) |
| `apps/site`, Jest | 371 verdes | 94,32% |
| `apps/admin`, Jest | 905 verdes | 93,7% |
| `apps/web`, Jest | 2.103 verdes | 94,9% |
| `scripts/load` e `scripts/site`, `node:test` | 195 verdes | não se aplica |
| Terraform 1.9.8 | formato e validação verdes; 50 testes, 0 falhas | não se aplica |
| `promtool` | regras e testes verdes | não se aplica |

- **Lint, formatação, tipos e `check:api`:** verdes.
- **Casos do `verify.sh`:** 128 na partida e 131 agora, em 34 arquivos; nenhum sumiu.
- **Peso do site:** 75.846 bytes de JavaScript, 216 a mais; o limite é 100.000.
- **CSP:** o `csp.json` é idêntico ao da partida.

## Escritos e não executados

| O quê | Motivo |
|---|---|
| Três casos novos em `apps/web/e2e/site-waitlist` | o ambiente completo não roda na máquina local por falta de memória; a CI roda. Aqui foram só tipados e listados |
| Captura A18 com o resumo | saiu no run 51728153158 do `captures`, em `95a1da2`: dois temas, 1280 e 360 px, três navegadores. O caso do admin passou; aquele run ficou vermelho por telas do app. Saiu de novo no run verde 51814580048, em `c21d49e` |
| Cenário de carga `waitlist` contra a API | mesmo motivo. O run verde do `load-test` no mesmo SHA é condição da publicação. Rodou em 2026-12-25, no `95a1da2` (run 51728146051), e foi aprovado: p95 de 54 ms nas visitas, 3.000 contadas de 3.000 e nenhum erro |

## Desvios do plano

| Desvio | Motivo |
|---|---|
| Sem `WaitlistSummaryQueryTest` separado | as falhas do banco são conferidas no `AdminWaitlistSummaryIT` |
| `SiteVisitsPropertiesTest` a mais | confere os limites da configuração |
| Interface `SiteVisitDailyTotals`, e não `SiteVisitTotals` do contrato C10 | é o nome do plano aprovado |
| `observability_metrics.tftest.hcl` não mudou | o inventário dele vem dos arquivos e já cobre os alarmes novos |
| O caso de ponta a ponta da soma lê os 28 dias, não "Hoje" | assim a virada do dia não o quebra |

## Testes antigos ajustados

Nenhum caso foi apagado nem afrouxado.

| Teste | Ajuste |
|---|---|
| ITs de migração, da 0026 à 0038, e `AnonymizationMigrationIT` | contagem de mudanças do banco com a `0039` |
| `RouteRegistryTest`, `AdminGuestRoutesIT`, `TermsReacceptanceRoutesIT` e os contratos | listas fechadas com as rotas novas |
| `GuestCorsPolicyTest` | as rotas que aceitam a origem do site são agora duas; todas as outras continuam recusando |
| `U8ArchitectureTest` | mais restrito: proíbe também o interior de `sitevisits` e de `waitlist` |
| `AbstractPostgresIT` | limpa também o limite das visitas |
| `load-test-waitlist.test.mjs` e `site-waitlist.spec.ts` | separam as visitas dos pedidos; os casos antigos conferem o mesmo |

## Depois da revisão

A revisão terminou em READY, com um achado importante e três menores.

| Achado | O que foi feito |
|---|---|
| Um visitante conseguia disparar o alarme `site-visits-route-failing` com chamadas malformadas | a entrada recusa formulário em partes e corpo quebrado com `400`, na conta `body`. Dois casos novos: um no `VisitGateFilterTest` e um por conexão real no `SiteVisitsRouteIT` |
| Nenhum teste conferia o resumo em 360 px | o caso A18 do `u4-admin-width` espera a tabela do resumo e mede a página de novo; roda só na CI |
| A rastreabilidade marca a carga como `OK` sem medida | `OK` quer dizer que o cenário existe. AC8.3.2, NFR7.1, NFR7.2, NFR7.3 e NFR7.6 só ficam provados com o run do `load-test` |
| Os casos novos de ponta a ponta nunca rodaram | o `ci` verde do commit é a prova, no ponto de controle |

Depois da correção rodaram de novo só os testes que ela alcança. Os números da tabela "Resultados" são da suíte completa de antes dela.

## Correção no pedido de convite, da U1

O responsável pediu esta correção antes do commit (2026-12-25). O pedido de convite tinha o mesmo defeito: uma chamada malformada recebia `500` e contava como falha, e cinco em 1 hora disparavam `waitlist-route-failing`.

- **Mudança:** `WaitlistGateFilter` recusa com `400`, na conta `format`, o formulário em partes e o corpo cortado ou quebrado.
- **Testes novos:** um caso no `WaitlistGateFilterTest` e um por conexão real no `WaitlistRouteIT`, com três chamadas malformadas.
- **Repetidos depois dela:** 419 testes de unidade e 94 de integração das duas rotas, da infraestrutura, da arquitetura e do contrato, todos verdes.
- **Contrato:** não muda; o `400` já estava nele.
