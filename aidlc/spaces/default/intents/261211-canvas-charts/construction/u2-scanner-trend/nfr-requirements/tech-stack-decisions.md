# Decisões de tecnologia — U2 `u2-scanner-trend`

Base:
- a base de conhecimento do código (`codekb/eureka-trader-ai/technology-stack.md`);
- `team.md` (Code Style: gráficos sem pacote, séries no servidor, sem estilo inline; Testing Posture);
- `inception/contract-design/contract-summary.md` (C2, C3, C6, C7);
- `construction/u1-pnl-chart/nfr-requirements/tech-stack-decisions.md` e o `chart-geometry.ts` entregue pela U1;
- `construction/u2-scanner-trend/functional-design/frontend-components.md` (`Sparkline`);
- `nfr-requirements-questions.md` (Q1, Q2, Q3).

Nenhuma tecnologia nova entra e nenhuma dependência nova de produção é acrescentada, nem na API nem no `apps/web`. A U2 usa só o que o projeto já tem.

| Camada | Escolha | Por quê |
|---|---|---|
| Linguagem e framework do servidor | Java 21 e Spring Boot, que já existem | O `marketdata` e o `scanner` já rodam nele |
| Cálculo | `BigDecimal` com escala 8 e `RoundingMode.HALF_EVEN` na razão da variação; a direção por comparação sem divisão, numa só função do `marketdata` (`MarketPriceHistory`), reaproveitada pela U3 | Decimal exato, nunca ponto flutuante (NFR2.1, NFR2.2; BR1.5, BR2.2, BR2.3) |
| Interface entre módulos | `PriceHistoryQuery` no `marketdata.api` (C6), com mudança aditiva: `change24h` recebe, por token, o preço atual que a linha da lista mostra (valor, fonte e frescor), e o `marketdata` não o recalcula; `trends` como no C6 | O scanner só lê pela interface pública (NFR4.5; BR1.2, BR3.4) |
| Consulta | SQL no PostgreSQL pelo `JdbcClient`, como os leitores de hoje: uma consulta por pedido para a tendência e uma para a variação da página, no índice `observation_sample_lookup_idx`, com `set local statement_timeout` na tendência | NFR1.6, NFR1.8 e NFR1.12 [Q1, Q2] |
| Banco | PostgreSQL, sem changeset novo nesta Unit | Sem tabela, índice nem passada nova (NFR5.1); o índice parcial só entra pela ordem de correção de NFR1.7 |
| Configuração | uma propriedade nova do tempo máximo, validada pela `RuntimeSettingsGuard`, que já existe | Falha na subida com valor inválido, no padrão de hoje (NFR1.12) |
| Limite de leitura | o `ScannerRateLimitFilter`, que já existe, com o caminho da tendência no grupo `scanner` | Mesmo limite da lista (NFR4.3) |
| Métricas | Micrometer, que já existe | O padrão das métricas de hoje e da U1 (NFR8.1 a NFR8.3) |
| Contrato | OpenAPI do convidado (`openapi-guest.yaml`) com `change24h` em `ScannerRow` (C2) e a rota nova (C3); tipos gerados no `apps/web` | Os tipos nunca são escritos à mão (`team.md`) |
| Tela | Next.js, Tailwind CSS v4, o selo neutro do kit e a `Sparkline` em SVG desenhado no app, com a geometria (escala, caminho, lacunas, ponto isolado) vinda da função pura do `chart-geometry.ts` da U1, estendida para pontos com instante | Sem biblioteca de gráfico; a lista fechada do `real-lint.test.ts` e a CSP não mudam (NFR11.1, NFR11.2) |
| Testes | JUnit 5, Testcontainers, ArchUnit e JaCoCo no backend; Jest com Testing Library e Playwright no `apps/web`; `node:test` no cenário de carga em `scripts/load/` | As ferramentas de hoje (`team.md`) |

## Acessibilidade, tela estreita e testes (requisitos que as ferramentas acima conferem)

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | O SVG da `Sparkline` tem `aria-hidden="true"`, e a célula leva, só para leitor de tela, a direção do catálogo ("em alta", "em baixa", "estável" ou "sem dados suficientes"); a coluna nunca é lida como vazia (BR4.4) | Jest |
| NFR9.2 | A cor nunca é o único sinal: a variação mostra o sinal escrito ("▲ +" ou "▼ −") além da cor, e o `unknown` vai no selo neutro com texto (BR1.6, BR2.4) | Jest |
| NFR9.3 | Nos dois temas, o texto da célula "24h" tem contraste de pelo menos 4,5:1, e a linha da tendência em `--gain`, `--loss` e `--muted-foreground` tem pelo menos 3:1 contra o fundo da tabela | testes de contraste do tema |
| NFR9.4 | As colunas novas não recebem foco, então a ordem do Tab da linha não muda (BR4.1) | teste Jest e spec de hoje da ordem do Tab, ajustado ao mesmo comportamento |
| NFR10.1 | Em 360 px, as duas colunas novas rolam dentro do `TableScroll`, e a página não rola para o lado (BR4.6) | spec de largura de 360 px de hoje |
| NFR12.4 | O spec do scanner que já roda no `verify.sh` (`u1-walking-skeleton`) ganha as conferências dos cabeçalhos "24h" e "Tendência", da variação `unknown` no selo neutro e da célula da tendência nunca vazia; as linhas do `verify.sh` não mudam; os testes Jest, specs e fixtures de contrato ajustados às colunas novas e ao `change24h` obrigatório conferem o mesmo comportamento e são listados no resumo da Unit (BR5.1, BR5.3) | `verify.sh` na CI e o resumo da Unit |
| NFR12.5 | Os demais specs, os testes de segurança que leem o código e os testes antigos de lista fechada que a mudança alcança (`RouteRegistryTest`, `U7ContractsTest`, testes de contrato do OpenAPI) continuam verdes e rodam antes do push | CI e a regra do `project.md` (Testing Posture) |

## Rejeitadas

- **Índice novo já nesta Unit:** pesa na gravação da coleta de 5 min sem medida que o peça; fica como primeiro passo da ordem de correção (NFR1.7) [Q1].
- **Biblioteca de cache (por exemplo, Caffeine):** pacote novo de produção, que exige decisão do responsável; se a medida pedir cache, ele é escrito à mão, como segundo passo de NFR1.7 [Q1].
- **Cálculo da tendência no navegador a partir das amostras brutas:** mandaria até 57 600 amostras por página e espalharia a regra de direção, que tem de viver numa só função do `marketdata` (BR2.3).
- **Biblioteca de gráfico (por exemplo, Recharts):** exigiria decisão do fundador para entrar na lista fechada e costuma usar estilo inline (`team.md`, gráficos sem pacote).

## Assumptions & Open Questions

None.
