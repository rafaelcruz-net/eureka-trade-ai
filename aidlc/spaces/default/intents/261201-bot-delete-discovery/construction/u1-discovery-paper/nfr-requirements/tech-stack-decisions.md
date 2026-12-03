# Decisões de pilha — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02.

A U1 não traz linguagem, framework nem banco novo. Segue a pilha do repositório: Java com Spring Boot (monólito modular verificado por ArchUnit), PostgreSQL com migrações da aplicação, Next.js com TypeScript `strict` no `apps/web`, JUnit 5, Testcontainers, Jest com Testing Library e Playwright.

## Decisões

| ID | Decisão | Motivo | Alternativas rejeitadas |
|---|---|---|---|
| NFR11.1 | O `BotCreationFact` (módulo `bots`) grava `selectionKindAtCreation` com o instante do `POST /bots` (BR1.4); a consulta das metas para o administrador fica com a U5 (filtro padrão no admin e metas, ADR-007 do Domain Design). | NFR11 precisa do modo de seleção na criação; a leitura agregada é do `administration`. | Guardar o modo só no bot: ele muda com a edição e perde o valor da criação. |
| D-01 | `marketdata.api.MarketListingQuery` ganha um método novo `select(SelectionRequest)` para o ciclo, sem os contadores agregados da tela (NFR4.7), e `Filters` é estendido; as duas coisas são declaradas como mudança de contrato entre módulos (contrato de esquema compartilhado, `project.md`): idade **mínima** em minutos, operadores `GTE` e `LTE` nos cinco campos (liquidez, volume 24 h, holders, idade e risco), e a opção de excluir na consulta token com campo filtrado `unknown`, marcado velho ou sem avaliação de risco [Q6]. Os campos atuais e o `list` continuam com o mesmo significado, para o Scanner da tela não mudar. | BR2.9 pede o filtro no banco sobre todo o universo; o `Filters` de hoje só tem máximo de idade e mínimo dos demais. | Ler mais páginas de 100 e filtrar em memória: lê o universo inteiro no pior caso e não cumpre NFR4.7. Tabela de seleção própria no `discovery`: duplicaria dados do `marketdata`. |
| D-02 | A conferência no `decision` (BR2.1, BR2.3) continua sendo a autoridade; o filtro do banco é só redução de volume (NFR5.6). | Defesa em profundidade numa regra que decide compras sozinha (risco R1). | Confiar só no banco: um erro na consulta viraria compra sem conferência. |
| D-03 | Leitura do filtro padrão por `discovery.api.DefaultFilterQuery.current()`, sem cache entre ciclos (NFR5.7). | A versão muda raramente, mas a regra é "versão vigente no início do ciclo" (BR3.2); uma leitura por chave primária é barata (NFR4.5). | Cache com expiração: abriria uma janela com a versão antiga depois de uma troca no admin (U5). |
| D-04 | Métricas com Micrometer, no padrão de `OwnQuantityMetrics`; regras de alerta Prometheus em `infra/observability/` e o alarme equivalente no CloudWatch pela IaC. | Mesmo caminho das métricas atuais. | Série por bot: cardinalidade alta e custo de ingestão no CloudWatch. |
| D-05 | Medida do ciclo no cenário de carga `u5` existente (`CycleStopwatch`, `scripts/load/load-test.mjs`): a interface `CycleTimings` (código de produção) ganha o tipo de seleção do bot no registro do ciclo, e a linha `Loadtest cycle timing` passa a levar `selection=<kind>`; a semente do `u5` ganha 1 bot em descoberta por pessoa e tokens que passam no filtro padrão (NFR4.1). Medida da consulta num IT de Failsafe, sem portão de tempo na CI. | Reusa o cronômetro e o relatório de hoje; portão de tempo num runner compartilhado seria instável. | Cenário de carga novo só para a descoberta: duplicaria o `u5`. Comparar só com bots `TOKENS` sem regras: eles nem chamam a seleção (revisão 1, R-03). |
| D-06 | A leitura do filtro e da seleção sai da transação de escrita do ciclo para uma transação prévia só de leitura com tempo esgotado de 1 s (NFR5.7). | Uma exceção SQL dentro da transação do ciclo a deixaria abortada, e o ciclo não conseguiria gravar o registro nem as decisões de saída (revisão 1, R-02). | Savepoint dentro da transação do ciclo: mantém a consulta pesada sob a trava do bot e mistura o tempo esgotado da leitura com o do ciclo. |

## Sources

- `nfr-requirements-questions.md`: Q1, Q2, Q4, Q6 e o resumo confirmado.
- `inception/domain-design/decisions.md`: ADR-001, ADR-003, ADR-005, ADR-007.
- `inception/requirements-analysis/requirements.md`: NFR11.
- `construction/u1-discovery-paper/functional-design/reviews/review-02.md` (pontos abertos: extensão do `Filters` e precedência).
- `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md`.

## Assumptions & Open Questions

None.
