# Decisões de tecnologia — U2 `u2-scanner-painel`

Base: `nfr-requirements-questions.md` desta pasta (Q1, Q2 e Q4 com A) [Q1] [Q2] [Q4], `aidlc/spaces/default/codekb/eureka-trader-ai/technology-stack.md`, `inception/contract-design/contract-summary.md` (C1, C2, C6), `construction/u2-scanner-painel/functional-design/rules.md` e `team.md` (Code Style; Testing Posture: "Lista fechada de dependências", "Controles que os testes dirigem") [desc] [scope].

A U2 não traz tecnologia nova. Tudo abaixo já está no repositório. Qualquer pacote novo de produção, nos apps ou na API, só entra com decisão registrada do fundador.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1], [Q2] e [Q4]: as perguntas de `nfr-requirements-questions.md`, nesta pasta.

## Decisões

| Área | Escolha | Motivo | Alternativa rejeitada |
|---|---|---|---|
| Busca no banco | `starts_with(lower(symbol), lower(:prefix))` e `mint = :mint` no PostgreSQL 17, com parâmetros ligados do `JdbcClient` do Spring Boot 3.5.16, na CTE de candidatos do `JdbcMarketListingQuery` | trata os sinais como literais, sem escape; mesma pilha da consulta de hoje; sem ORM (C2) | `LIKE` com escape (curinga fácil de errar); `pg_trgm` ou busca de texto (extensão e índice, contra o NFR5.2); motor de busca externo |
| Índice | nenhum, nesta Unit | o universo esperado do beta é de cerca de 400 tokens, e a meta é medida no run sobre mais de 5 100 (a lista sem busca e o prefixo largo `PR`, revisão 1 do desenho NFR, R-01); uma meta não cumprida volta ao fundador (NFR5.2) | índice funcional em `lower(symbol)` (precisa de migração) |
| Validação do termo | no `ScannerQueryParser` de hoje, com a lista fechada `ACCEPTED` e o `FieldViolation` do `ProblemDetail` | um só lugar para todos os parâmetros da rota; o contrato não leva `pattern` porque a validação é depois de aparar (C1) | Bean Validation na anotação do parâmetro (validaria o valor cru) |
| Contrato | `openapi-guest.yaml` com springdoc 2.8.17; tipos do `apps/web` gerados pelo `openapi-typescript` 7.9.1 | tipos nunca escritos à mão (`team.md`, Code Style) | tipo escrito à mão |
| Formulário do scanner | `input type="search"`, `select` e botão nativos, com as classes do Tailwind CSS 4.3.5; "Mais filtros" como botão nativo com `aria-expanded` e `fieldset` | specs e testes Jest dirigem os campos (`team.md`, "Controles que os testes dirigem") | `Collapsible`, `Select` ou `Popover` do Radix |
| Detalhe fixo e cartão "Do scanner" | componentes do próprio app com os do kit de `src/components/ui` (`Card`, `Badge`) e o gráfico SVG de hoje | sem pacote novo; sem `style` | biblioteca de tabela ou de gráfico |
| Retorno depois do login | `safeOrigin` de hoje com `/bots/new` em `GUEST_ROUTES` (Q7 do desenho funcional, decisão do fundador) | nenhuma biblioteca de URL nova; `URLSearchParams` do navegador | biblioteca de roteamento ou de validação de URL |
| Carga | `scripts/load/charts.mjs` em Node 24 com o `fetch` nativo e o `node:test` [Q4] | cenário de hoje ampliado, sem ferramenta nova | k6, Gatling ou outro gerador de carga |
| Observabilidade | Micrometer com `http.server.requests` e os contadores de hoje [Q2] | nenhum rótulo com o termo; nada novo para operar | contador novo por tipo de busca |
| Testes | JUnit 5, Testcontainers e ArchUnit na API; Jest com Testing Library no `apps/web`; Playwright na fatia e nas capturas | ferramentas de hoje (`team.md`, Testing Posture) | — |
| Plataforma | Next.js 15.5.28, React 19.2.9, Java 21, Spring Boot 3.5.16, sem troca de versão | a U2 não precisa de versão nova [Q1] | — |

## Assumptions & Open Questions

None.
