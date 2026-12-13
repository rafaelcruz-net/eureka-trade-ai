# Componentes lógicos — U2 `u2-scanner-trend`

Base:
- `inception/domain-design/components.md` (`MarketObservations`, `MarketPriceHistory`, `ScannerApi`, `ScannerChartColumns`);
- `inception/contract-design/contract-summary.md` (C2, C3, C6, C7);
- `functional-design/frontend-components.md`;
- os demais arquivos de `nfr-design/` desta Unit.

| Componente lógico | Processo | Domínio de falha | Raio de impacto se falhar | Isolamento |
|---|---|---|---|---|
| `ScannerRateLimitFilter` (`scanner/web`, alterado) | API | por requisição | o pedido recebe `429` | só conta pedido autenticado; grupo `scanner` comum à lista e à tendência |
| Rota da tendência no `ScannerController` e a validação da query (`scanner/web`) | API | por requisição | só a coluna "Tendência" mostra "—" e o aviso | validação antes do banco; erro em `ProblemDetail` sem eco |
| `ScannerService` (`scanner/domain`, alterado) | API | por requisição da lista | a lista responde `503`, como hoje | um único `agora`; a referência da variação depois da lista, na mesma requisição |
| `PriceHistoryQuery` (`marketdata.api`, novo, C6) | API | — | — | interface pública; exceção técnica própria para a falha do banco |
| `MarketPriceHistory` (domínio do `marketdata`, novo) | API | cálculo em memória | a leitura que o chamou | funções puras: motivos de `unknown`, razão de 8 casas, direção de 1% sem divisão; sem `now()` |
| Leitor de histórico de preço (`marketdata.infra`, novo) | API | uma transação só de leitura | a tendência cai em `503`; a lista cai em `503` | `REQUIRES_NEW` só de leitura; `statement_timeout` de 2 s só na tendência |
| `RuntimeSettingsGuard` (`shared.config`, alterado) | API, na subida | subida | a API não sobe com valor inválido | intervalo de `1s` a `5s` para `memetrade.marketdata.trend-read-timeout` |
| Tabela `observation_sample` (já existe) | PostgreSQL (RDS de hoje) | o banco | a lista e a tendência caem junto com o resto da API | só leitura; índice `observation_sample_lookup_idx`; sem changeset novo |
| Hook da tendência, `Change24hCell`, `TrendCell` e `Sparkline` (`apps/web`, `features/scanner` e `ChartKit`) | navegador | a coluna "Tendência" | só a coluna; a lista e a coluna "24h" continuam | estado próprio do hook, descarte por identificador, sem repetição automática |
| Cenário de carga das séries (`scripts/load/`, ampliado) | CI manual (`load-test`) | o run | nenhum ambiente | `node:test` próprio; texto do `load-test.yml` colado pelo fundador |

## Recursos compartilhados

- **Pool de conexões da API (20):** não muda. A tendência segura uma conexão por no máximo 2 s; a lista usa a conexão para a lista e depois para a referência, uma de cada vez.
- **Limitador do scanner:** um único balde por pessoa para a lista e a tendência (60 por minuto), por instância, com a limpeza de hoje das chaves ociosas.
- **Banco:** a mesma instância RDS e a mesma tabela de amostras que a coleta de 5 min grava; a Unit só lê.
- **`worker`:** não muda (nenhum pool, passada ou thread nova).

## Acessibilidade e tela estreita nos componentes de tela (NFR9.1 a NFR9.4, NFR10.1)

- **`Sparkline`:** o SVG leva `aria-hidden="true"`, e a `TrendCell` põe a direção do catálogo num `span` `sr-only`; a célula nunca é lida como vazia, nem em `loading` nem em `error` (NFR9.1).
- **`Change24hCell`:** o sinal escrito ("▲ +" ou "▼ −") acompanha a cor, e o `unknown` vai no selo neutro com texto (NFR9.2).
- **Cores:** só classes do tema (`--gain`, `--loss`, `--muted-foreground`, `--text-secondary`); os testes de contraste dos dois temas ganham os pares do texto da "24h" (4,5:1) e da linha da tendência contra o fundo da tabela (3:1) (NFR9.3).
- **Foco:** as duas células não têm elemento focável, então a ordem do Tab da linha não muda; o teste do Tab de hoje continua igual (NFR9.4).
- **360 px:** as colunas novas ficam dentro do `TableScroll` de hoje, e a página não rola para o lado; o spec de largura de hoje confere (NFR10.1).

## Fronteiras verificadas

- **`scanner`:** lê o `marketdata` só por `PriceHistoryQuery` e pelas interfaces de hoje, nunca por `marketdata.infra` nem pela tabela (ArchUnit de hoje, com a interface nova na lista pública).
- **Domínio do `marketdata`:** sem infraestrutura, sem classes web, sem adaptador de fornecedor, sem `now()`, sem `double` nem `float`.
- **`apps/web`:** a `Sparkline` fica no `ChartKit` (fora de `src/components/ui`), sem texto próprio e sem `style`; nenhuma dependência nova na lista fechada do `real-lint.test.ts`.

## Assumptions & Open Questions

None.
