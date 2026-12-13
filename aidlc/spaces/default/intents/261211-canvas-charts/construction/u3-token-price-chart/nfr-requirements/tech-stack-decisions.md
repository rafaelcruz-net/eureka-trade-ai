# Decisões de tecnologia — U3 `u3-token-price-chart`

Base:
- a base de conhecimento do código (`codekb/eureka-trader-ai/technology-stack.md`);
- `team.md` (Code Style: gráficos sem pacote, séries no servidor, sem estilo inline; Testing Posture) e `project.md` (Testing Posture: listas fechadas antes do push);
- `inception/contract-design/contract-summary.md` (C4, C5, C6, C7);
- `construction/u1-pnl-chart/nfr-requirements/tech-stack-decisions.md` e `construction/u2-scanner-trend/nfr-requirements/tech-stack-decisions.md`;
- `construction/u3-token-price-chart/functional-design/frontend-components.md` (`TokenDetailPriceChart`, `TokenPriceSummary`, props aditivas do `LineChart`);
- `nfr-requirements-questions.md` ("Já decidido", Q1, Q2).

Nenhuma tecnologia nova entra e nenhuma dependência nova de produção é acrescentada, nem na API nem no `apps/web`. A U3 usa só o que o projeto já tem.

| Camada | Escolha | Por quê |
|---|---|---|
| Linguagem e framework do servidor | Java 21 e Spring Boot, que já existem | O `marketdata`, o `scanner` e o worker já rodam nele |
| Agendamento | a segunda `SeriesPass` do `ChartSeriesScheduler` da U1 (`shared.scheduling`), com ShedLock próprio, que já existem | Sem mudar o agendador, sem thread nova e sem mexer nos pools (NFR7.1, NFR7.2; C5) |
| Gravação da hora | uma instrução `INSERT … SELECT` por hora pelo `JdbcClient`, com a escolha da última amostra válida feita no SQL e `ON CONFLICT DO NOTHING`, numa transação curta com `lock_timeout` de 1 s e o orçamento de tempo de 4 min na passada | Hora inteira numa transação curta, sem tabela nem estado novos (NFR1.5, NFR7.3, NFR7.4) [Q1] |
| Banco | PostgreSQL, com um changeset novo e aditivo do Liquibase (`db/changelog/changes/`) para a tabela horária: chave única (token e hora), um índice pela hora (para `L` e para a limpeza), checagem de status e preço (`KNOWN` com preço, `UNKNOWN` sem) e preço em `numeric` | Expand-contract; nenhuma tabela existente muda; nenhum índice novo em `observation_sample` (NFR1.5 a NFR1.7, NFR5.2) |
| Leitura da série | SQL pelo `JdbcClient`, como os leitores de hoje: uma consulta por janela, no índice `observation_sample_lookup_idx` (`1h`, `4h`) ou na chave única da tabela horária (`1D`), numa transação só de leitura com `set local statement_timeout` de `memetrade.marketdata.trend-read-timeout` | NFR1.6, NFR1.7, NFR1.11 |
| Cálculo | `BigDecimal` do banco ao contrato, sem arredondar; tipos selados `Known(price)` e `Unknown(reason)`; a direção pela `TrendDirections` da U2 | Decimal exato e uma só regra de direção (NFR2.1, NFR2.2; BR3.6, BR3.7) |
| Interface entre módulos | o método aditivo `PriceHistoryQuery.series` no `marketdata.api` (C6) | O scanner só lê pela interface pública (NFR4.5) |
| Configuração | nenhuma propriedade nova: o tempo máximo da leitura reaproveita a propriedade da U2, validada pela `RuntimeSettingsGuard`; o `lockAtMostFor`, o orçamento e o lote da limpeza ficam como constantes da passada, como na U1 | Nada novo a validar na subida (NFR1.11, NFR7.1, NFR7.4) |
| Limite de leitura | o `ScannerRateLimitFilter`, que já existe, com o caminho da série de preço no grupo `scanner` | Mesmo limite da lista e da tendência (NFR4.3) |
| Métricas | Micrometer, que já existe: as `charts_pass_*` do agendador com `pass="price"`, o medidor de idade da hora mais recente e o contador de leituras | O padrão das métricas da U1 e da U2 (NFR8.1 a NFR8.6) [Q2] |
| Alarmes | regras do Prometheus em `infra/observability/` e alarmes do CloudWatch, nos estágios de operação deste intent | O padrão dos alarmes de hoje, sem recurso AWS novo (NFR8.10) [Q2] |
| Contrato | OpenAPI do convidado (`openapi-guest.yaml`) com a rota nova (C4) e o código `TOKEN_NOT_FOUND` no catálogo de erros do convidado; tipos gerados no `apps/web` | Os tipos nunca são escritos à mão (`team.md`) |
| Tela | Next.js, Tailwind CSS v4, os selos do kit e o `LineChart` e o `PeriodToggle` da U1 em SVG desenhado no app, com props novas só aditivas e opcionais (`tickStep`, `narrowTicks`, `size`) (C7) | Sem biblioteca de gráfico; a lista fechada do `real-lint.test.ts` e a CSP não mudam (NFR11.1, NFR11.2) |
| Testes | JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend; Jest com Testing Library e Playwright no `apps/web`; `node:test` no cenário de carga em `scripts/load/` | As ferramentas de hoje (`team.md`) |

## Acessibilidade, tela estreita e testes (requisitos que as ferramentas acima conferem)

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | O gráfico tem `role="img"` e um nome acessível com o token, a janela e a direção vinda da resposta ("em alta", "em baixa", "estável" ou "sem dados suficientes"), com o acréscimo de lacuna no estado `gap`; nada dentro do SVG é focável (BR5.5, BR5.8) | Jest |
| NFR9.2 | Os botões 1h, 4h e 1D ficam no `PeriodToggle` com `role="group"` e o rótulo "Intervalo", com `aria-pressed`, alcançáveis por Tab e acionáveis por Enter e Espaço, com área de toque de pelo menos 44×44 px; o grupo entra na ordem do Tab depois do "Fechar", e o Esc fecha o painel mesmo com o foco num botão de intervalo (BR5.1, BR5.8) | Jest e o spec `u4-discovery` ampliado |
| NFR9.3 | Nos dois temas, o texto do topo, da legenda e dos estados tem contraste de pelo menos 4,5:1, e a linha `--primary`, a lacuna `--unknown` e o anel de foco têm pelo menos 3:1 contra o fundo do painel | testes de contraste do tema |
| NFR9.4 | A cor nunca é o único sinal: o `unknown` do topo e da legenda vai no selo neutro com texto, a lacuna tem legenda escrita e "histórico desde HH:mm" é texto fora do SVG; o erro do gráfico usa `role="alert"`, e o gráfico fica fora da região `aria-live` da avaliação, para a releitura de 5 min não ser anunciada | Jest |
| NFR10.1 | Em 360 px, o gráfico ocupa a largura do painel, com a altura do detalhe (`h-36`) e 3 rótulos no eixo, e a página não rola para o lado (BR5.6, BR5.8) | spec de largura de 360 px de hoje e o run do `captures` da parte |
| NFR12.4 | O spec `u4-discovery`, que já roda no `verify.sh`, ganha as conferências do grupo "Intervalo" com 1h, 4h e 1D e o `aria-pressed`, do topo antes do gráfico, do gráfico no 1h e no 1D nunca em erro (linha ou "Ainda não há histórico"), do nome acessível com o token e a janela e de nenhuma violação de CSP com o painel aberto; sem spec novo, sem seeder e sem linha nova no `verify.sh`; o `fakeApi` e os testes do `AssessmentPanel` ajustados conferem o mesmo comportamento e são listados no resumo da Unit (BR6.2) | `verify.sh` na CI e o resumo da Unit |
| NFR12.5 | Os testes antigos de lista fechada que a mudança alcança rodam e são ajustados antes do push e listados no resumo da Unit: `U7ContractsTest` e `RouteRegistryTest` (rota nova), o catálogo de códigos de erro do convidado (`TOKEN_NOT_FOUND`), as contagens de changesets dos `Migration00xxIT` (changeset novo), os testes de contrato do OpenAPI e o `check:api` do `apps/web`; o `RetentionEnforcerDeclarationTest` continua sem entrada nova (NFR13.1); os demais specs e os testes de segurança que leem o código continuam verdes (BR6.4) | CI e a regra do `project.md` (Testing Posture) |

## Rejeitadas

- **A hora em lotes de 500 tokens dentro da mesma transação, sem orçamento de tempo:** a transação fica mais longa (várias instruções na mesma transação) e uma recuperação de 23 horas pode passar da trava sem nada que a limite [Q1, opção B].
- **Várias transações por hora com uma tabela de controle de horas completas:** exige tabela e estado novos e uma leitura do `1D` que filtra horas marcadas, sem ganho sobre uma instrução única por hora [Q1, opção C].
- **Uma instrução por token (5 000 por hora):** deixaria a transação longa e a recuperação perto do limite de 5 min do C5.
- **Índice novo em `observation_sample` já nesta Unit:** pesa na gravação da coleta de 5 min sem medida que o peça; fica como gatilho de revisão em `scalability-requirements.md`.
- **Biblioteca de cache (por exemplo, Caffeine):** pacote novo de produção, que exige decisão do responsável; se a medida pedir cache, ele é escrito à mão.
- **Visão materializada ou série montada no navegador a partir das amostras brutas:** a primeira duplica a regra do ponto horário fora da passada; a segunda espalha a regra de direção, que vive numa só função do `marketdata` (BR3.6).
- **Biblioteca de gráfico (por exemplo, Recharts):** exigiria decisão do fundador para entrar na lista fechada e costuma usar estilo inline (`team.md`, gráficos sem pacote).
- **Só um dos alarmes (falha repetida ou atraso do `1D`):** cada um sozinho deixa um dos jeitos de o `1D` ficar velho sem aviso [Q2, opções B e C].

## Assumptions & Open Questions

None.
