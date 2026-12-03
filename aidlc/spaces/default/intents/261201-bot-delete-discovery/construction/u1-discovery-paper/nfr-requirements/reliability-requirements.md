# Requisitos de confiabilidade e de entrega — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Revisado depois da revisão 1 (R-02, R-09, R-10).

A seleção da descoberta decide sozinha o que um bot compra (risco R1 do intent). Por isso a U1 falha de forma segura: sem dado confiável, nenhuma compra nova, e as posições abertas continuam podendo sair [Q3, Q6].

Origem dos IDs NFR5.6 a NFR5.10: são requisitos novos de confiabilidade, derivados das respostas Q3 e Q6 e das regras BR2.5, BR2.7 e BR4.3 do Functional Design; ficam numerados sob o NFR5 do intent porque cada um publica a métrica que o observa (`observability-requirements.md`), e não porque sejam requisitos de observabilidade.

## Falhas no ciclo

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR5.6 | O filtro do banco só reduz o volume lido; a conferência no `decision` (BR2.1, BR2.3) decide, usando o mesmo instante (`snapshotAt`) da consulta, para que o frescor seja julgado igual nos dois lados. Um token devolvido pelo banco e recusado pelo domínio fica de fora e conta em `discovery_filter_mismatch_total`; o ciclo registra no máximo uma linha `WARN` com a quantidade e os mints recusados [Q6]. | Teste de unidade com uma seleção falsa que devolve um token com campo `unknown` e outro abaixo do limite: os dois ficam de fora, o contador sobe 2, uma única linha `WARN`, e o ciclo segue com os demais. |
| NFR5.7 | A leitura do filtro padrão vigente e da seleção do scanner acontece **antes e fora da transação de escrita do ciclo**, numa transação própria só de leitura (`readOnly`) com `SET LOCAL statement_timeout = 1s` (dez vezes o p95 de NFR4.3 e bem abaixo dos 5 s do `statement-timeout` do bot), no padrão da leitura prévia do RealBotHoldings da U4 do intent `261121-paper-real-unico`. Se essa leitura falha (exceção ou tempo esgotado), a transação de escrita do ciclo abre normalmente, sem compra nova: avalia as posições abertas como `EXIT_ONLY` (BR2.7), grava o registro do ciclo com lista vazia e o motivo `FILTER_UNAVAILABLE` ou `LISTING_UNAVAILABLE`, conta em `discovery_cycle_unavailable_total{mode,reason}` e tenta de novo no ciclo seguinte. Não há cache do filtro nem da seleção entre ciclos [Q3]. | Testes de unidade, um por motivo: 0 ordens de compra, as posições abertas recebem decisão de venda ou manter, o registro tem o motivo, o contador sobe 1. Teste de integração com `pg_sleep` forçado na consulta da seleção: a leitura termina em ≤ 1,1 s com `LISTING_UNAVAILABLE`, e a transação do ciclo grava o registro e as decisões de saída (a transação de escrita nunca fica abortada pela falha da leitura). |
| NFR5.8 | Uma decisão de compra para mint `EXIT_ONLY` nunca vira ordem (BR2.7). | Teste de unidade: o motor devolve compra para um mint `EXIT_ONLY`, a decisão é descartada, registrada como erro e conta em `discovery_exit_only_buy_discarded_total`; 0 ordens. |
| NFR5.9 | O registro do ciclo é gravado na mesma transação de escrita da decisão (BR2.5): se essa transação inteira falha (por exemplo, o `statement-timeout` de 5 s do bot), nada do ciclo fica gravado, nem registro nem ordem, a falha segue o tratamento atual de ciclo com erro e o ciclo seguinte refaz a leitura e a seleção. | Teste de integração com falha forçada depois da decisão: nenhuma linha de registro e nenhuma ordem; o ciclo seguinte grava normalmente. |
| NFR5.10 | A gravação da seleção usa atualização condicional na versão do bot; corrida com o ciclo ou com outra gravação devolve `409 BOT_CONFLICT`, sem gravação parcial (BR4.3). | Teste de integração com duas gravações concorrentes da mesma versão: uma 200, outra 409; o estado final é o da que venceu. |

## Qualidade de entrega (transversais)

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR6.1 | As telas novas (etapa "Descoberta automática" do assistente, filtros e tokens do último ciclo, "Editar seleção") seguem o padrão básico do beta: teclado, foco visível, rótulos visíveis, contraste legível no tema escuro, cor sempre com texto ou ícone (BR5.4). | Testes do Jest com Testing Library: todos os controles alcançáveis por Tab, com nome acessível; os critérios A1 a A14 do `accessibility-checklist.md` que tocam a U1 conferidos no spec de ponta a ponta. |
| NFR6.2 | Em 360 px, a página nunca rola para o lado; a tabela de tokens do último ciclo rola dentro de `TableScroll` (`project.md`, Code Style). | O spec de ponta a ponta confere a largura de 360 px de cada tela nova. |
| NFR7.1 | O horário do ciclo, o `cycleAt`, o `createdAt` do `BotCreationFact` e a janela de 24 horas do alerta usam o relógio injetável, nunca `now()` direto no domínio. | Regra ArchUnit atual de relógio continua verde e cobre as classes novas. |
| NFR7.2 | A seleção é testada com fixtures gravadas do scanner, sem rede real, com mints sintéticos. | Nenhum teste da U1 abre conexão de rede externa; fixtures sem mint real. |
| NFR8.1 | A seleção da descoberta (BR2.1, BR2.2, BR2.3, BR2.7, BR2.9) tem os testes escritos antes do código (`team.md`, Testing Posture). | Na Code Generation, os testes da seleção entram num passo anterior ao do código no plano, e o resumo do código registra a ordem. |
| NFR8.2 | Os testes obrigatórios por risco que esta Unit toca entram e ficam verdes: a descoberta nunca escolhe token com campo `unknown` e nunca passa de 10 por ciclo; isolamento entre contas; separação entre REAL e PAPER; REAL desligado por padrão. | Testes nomeados no `traceability.json` da Code Generation, todos verdes no `ci`. |
| NFR9.1 | As rotas novas e a mudança da seleção no `PUT /draft` entram no `openapi-guest.yaml`, com erros RFC 7807 (`BOT_SELECTION_INVALID`, `BOT_STATE_FORBIDS_EDIT`, `BOT_CONFLICT`) e o `kind` da seleção; os tipos do `apps/web` são gerados do contrato. | `check:api` do `apps/web` verde; teste de contrato das rotas novas. |
| NFR10.1 | As mudanças no banco (coluna `kind` da seleção com a migração dos bots existentes, filtro padrão v1, `BotCreationFact`, registro de ciclo, índices) seguem expand-contract, sem remover coluna na mesma implantação (BR4.4). | Teste de migração cobre os três casos de bots existentes (só mints, mints com regras, só regras com campo repetido) e confere que nenhuma regra é descartada. |

## Disponibilidade

A U1 não define meta de disponibilidade própria: o worker e a API seguem o desenho do intent `261201-mainnet-beta-launch`. A descoberta não pode derrubar o ciclo: toda falha da seleção cai em NFR5.7 e nunca em exceção não tratada.

## Sources

- `nfr-requirements-questions.md`: Q3 e Q6 e o resumo confirmado [Q3, Q6].
- `reviews/review-01.md`: R-02, R-09, R-10.
- Código lido: `bots/worker/CycleRunner.java` (ciclo numa única transação `REQUIRES_NEW` com trava do bot), `apps/api/src/main/resources/application.yml` (`statement-timeout: 5s`).
- `inception/requirements-analysis/requirements.md`: NFR5, NFR6, NFR7, NFR8, NFR9, NFR10.
- `construction/u1-discovery-paper/functional-design/rules.md`: BR2.1 a BR2.9, BR4.3, BR4.4, BR5.4; `functional-design/reviews/review-02.md` (precedência entre os dois filtros).
- `inception/refined-mockups/accessibility-checklist.md`.
- `aidlc/spaces/default/memory/team.md`: Testing Posture (Ordering, testes obrigatórios por risco, Determinismo); `project.md`: Code Style (360 px).

## Assumptions & Open Questions

None.
