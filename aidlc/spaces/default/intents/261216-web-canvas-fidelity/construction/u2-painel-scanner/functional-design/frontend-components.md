# Componentes do app na U2 (u2-painel-scanner)

Valores das pranchetas `Main` e `Scanner` (as escuras só trocam a paleta). Cores e sombras vêm do tema; nada usa `style`; todo texto vem do catálogo; os componentes do kit do canvas (`src/components/ui/canvas/`) são reaproveitados e ganham o que faltar, sempre só no app.

## Kit do canvas: o que entra

| Componente | Valores | Onde |
|---|---|---|
| `CanvasNotice` variante `warning` | fundo `--warning-background`, borda 1 px `--warning-border`, texto `--warning`, raio 14, 12×16 px, 14 px, ícone de atenção 20 px `aria-hidden`, `role="status"` | aviso da fonte no painel e no scanner |
| `SegmentedControl` | grupo com nome acessível, fundo de chip, pílula, 4 px de respiro; botões 32 px, 0 14 px, pílula, 13/600; o escolhido com `--segment-active`, cor do texto e a sombra do tema; `aria-pressed` em todos os botões | 1D/7D/30D no painel; 1h/4h/1D no detalhe |
| `TokenAvatar` | círculo 32 px (lista e painel), 36 px (tabela) ou 40 px (detalhe), cores do PAPER, iniciais 12/700 ou 13/700 | painel e scanner |
| `StatusDot` | ponto 8 px, verde para ativo e `--trend-flat` para os demais, sempre com o texto do estado | tabela "Seus bots" |
| `RelativeTime` | `<time dateTime>` com o instante em UTC, texto relativo e o instante no fuso da pessoa no `title` e no nome acessível | coluna Última ordem |

## Moldura

- `TopBar` ganha uma área de metadados ao lado do h1 (`meta`): a hora de atualização, 13 px, cor discreta, `aria-live="polite"`. O painel e o scanner a usam (BR2.13); os `data-testid` `dashboard-updated-at` e `scanner-updated` passam para esse elemento.
- No painel, os selos PAPER e REAL ficam ao lado do h1, como irmãos dele, e não dentro dele; o texto do h1 continua começando por "Painel".
- `main` do painel e do scanner: 28×32×48 px de respiro; painel com no máximo 1180 px (`max-w-content`), alinhado à esquerda; scanner sem largura máxima.

## Painel (`features/dashboard`)

| Bloco | Componente | Valores e conteúdo |
|---|---|---|
| Aviso | `DataNoticesBanner` | `CanvasNotice` warning: "**Fonte simulada ativa.** Os dados de mercado não são reais."; os estados de fonte com atraso, carregando e erro usam o mesmo aviso |
| Cartões de saldo | `DashboardBalanceCards` (substitui `DashboardModeCards`) | grade `repeat(auto-fit,minmax(300px,1fr))`, 20 px; cada cartão é `section` com `aria-labelledby`, raio 20, 24 px, 16 px entre blocos; h2 15/600 discreto com selo US$ ou SOL à direita; valor 40/700, −0,03em, números tabulares; linha "P&L do período" (valor colorido com ▲/▼) e "N bots ativos"; rodapé 13 px com borda no topo |
| P&L PAPER | `PnlChartCard` | flex `999 1 480px`; h2 17/700 sem descrição; `SegmentedControl` à direita; gráfico 220 px a partir de 768 px e 160 px abaixo; rótulos do eixo 12 px |
| Do scanner | `ScannerTokensCard` | flex `1 1 300px`; h2 17/700; lista (`ul`/`li`) sem cabeçalho; linha ≥ 52 px com borda embaixo; `TokenAvatar` 32; símbolo 600 sobre a fonte 12 px; à direita, preço mono 13 ("US$ 0,004812") sobre a variação 12/600 ("▲ 12,4%"); "desconhecido" e "sem dado" em texto discreto |
| Seus bots | `BotsCard` e `BotRow` | h2 17/700 "Seus bots" e "Novo bot" (botão do canvas, pílula, 40 px); `TableScroll` (região "Tabela de bots") sem borda; tabela 14 px, largura mínima 640; cabeçalho 12 px, maiúsculas, 0,04em, 600; colunas Nome (link 600), Modo (selo), Estado (`StatusDot` e texto), P&L (mono 13, colorido, à direita), Última ordem (`RelativeTime`, discreto, à direita) |

Dados de "Seus bots": as linhas vêm das listas que o `dashboard-loader` já carrega (todos os estados em uso, os dois modos), com `lastOrder` da API; o P&L de cada bot vem da resposta do P&L por modo já carregada (`PnlModeBlock`), no próprio modo; sem o bot na resposta, "desconhecido". As leituras por bot de `listBotTrades` (`LAST_TRADE_CONCURRENCY`) saem, substituídas por `lastOrder`.

Dados dos cartões de saldo: PAPER pela leitura nova do patrimônio; REAL por `GET /api/v1/real/bot-wallet` (`balance.totalLamports`, formatado por `features/real/money.ts`), só quando o REAL está disponível para a pessoa. O "P&L do período" de cada cartão segue o período escolhido no seletor do gráfico (7D ao abrir), por uma leitura RANGE da rota de P&L por modo que já existe; "desconhecido" quando o bloco do modo vem indisponível (BR2.14). A coluna P&L de "Seus bots" é o P&L desde o início (leitura ALL).

Saem do painel: a seção única "Resultados por modo", o "Pausar", a contagem "Ativos: N de 3", a linha "Última operação", "rascunhos · encerrados — Ver todos os bots" e a linha de conciliação (que continua na tela de P&L).

## Scanner (`features/scanner`)

| Bloco | Componente | Valores e conteúdo |
|---|---|---|
| Disposição | `ScannerScreen` | flex com quebra, 20 px; coluna principal `999 1 600px` com 20 px entre blocos; detalhe `1 1 320px`, sem fixar na rolagem |
| Aviso | `DataSourceNotice` | um único `CanvasNotice` warning: "**Fontes: Fonte simulada A, Fonte simulada B.** Dados de teste, não são de mercado real."; o `scanner-source` passa para esse elemento |
| Filtros | `ScannerFiltersForm` | `form role="search"` com nome "Filtros", sem legenda visível; cartão raio 20, 16 px; flex com quebra, 12 px, alinhado embaixo; campos do canvas (`CanvasField`, 44 px, `--btn-border`, 15 px): "Buscar token" (`2 1 220px`, placeholder "Nome ou endereço"), "Liquidez mínima (US$)" (`1 1 160px`), "Ordenar por" (Volume 24h, Liquidez); "Aplicar" 44 px, 0 22 px, 700 |
| Tokens | `ScannerTable` | `section` cartão raio 20, 8×8×4 px; h2 "Tokens" 17/700 dentro do cartão; `TableScroll` sem borda e sem legenda visível; tabela 14 px, mínimo 780; cabeçalho 12/600 sem maiúsculas, 12×16 px; linhas com borda no topo, células 14×16 px; linha escolhida `--row-selected` |
| Células | `TokenCell`, `MarketValueCell`, `TrendCell`, `CoverageCell` | Token: `TokenAvatar` 36, símbolo 600 sobre "Fonte A · 21:12" (12 px); Preço, Volume e Liquidez mono 13 com "US$" e abreviação ("US$ 1,21 mi", "US$ 84,2 mil"); 24h mono 13/500 colorido ("▲ 12,4%"); Tendência SVG 96×28, traço 1,8, linha reta `--trend-flat` quando desconhecida; Cobertura selo "Completa" ou "Parcial", à esquerda |
| Nota | `scanner-unknown-note` | 13 px, discreto, fora do cartão |
| Detalhe | `AssessmentPanel` | `aside` cartão raio 20, 24 px, 16 px entre blocos; `TokenAvatar` 40, h2 17/700, fonte e hora 12 px; preço 30/700, −0,02em, com a variação mono 13/500 na mesma linha; gráfico 150 px; `SegmentedControl` "Intervalo" 1h/4h/1D abaixo do gráfico; `dl` em grade de 2 colunas com 4 blocos (Liquidez, Volume 24h, Holders, Idade), fundo de chip, raio 14, 12 px, `dt` 12 px e `dd` mono 14; "Criar bot PAPER com este token" 48 px, pílula, largura total, 700 |

Saem do scanner: "Mais filtros" e os seis campos escondidos, o seletor de ordem, a paginação, "Exibindo x–y de z", os avisos de fonte com falha, de tokens excluídos e de lista parcial, o bloco de avaliação (validação, score, escala, decisão, versão, cobertura, hora do cálculo, fatores) e o campo Risco. O endereço (mint) sai da linha da tabela e continua no detalhe.

## O que os testes continuam lendo

- Iguais: os `data-testid` e os `id` das telas que continuam (`dashboard-title`, `dashboard-pnl-chart`, `dashboard-scanner-card`, `dashboard-scanner-row-*`, `dashboard-scanner-price-*`, `dashboard-scanner-change-*`, `dashboard-bots-card`, `dashboard-bot-row-*`, `dashboard-bot-state-*`, `scanner-filters`, `scanner-filter-search`, `scanner-filter-minLiquidity`, `scanner-sort`, `scanner-filters-apply`, `scanner-table`, `scanner-table-scroll`, `scanner-row-*`, `scanner-row-select-*`, `scanner-price-*`, `scanner-change24h-*`, `scanner-trend-*`, `scanner-coverage-*`, `assessment-panel`, `assessment-create-bot`, `token-price-summary`, `token-price-chart`), os papéis, um h1 por tela, as tabelas com `tbody`, `tr` e `td`, os `columnheader` e a rolagem própria em 360 px.
- Mudam junto, conferindo o valor da prancheta: o h2 "Bots PAPER" vira "Seus bots"; "Estado: Pausado" vira "Pausado"; a variação "▲ +10,00%" vira "▲ 10,0%" no formato da prancheta; "5 de 5" vira "Completa"; os valores com "US$" e abreviação; o "Do scanner" passa de tabela a lista (o teste lê `listitem`); a altura do gráfico do painel em 360 px continua ≈ 160 px.
- Apagados por decisão do fundador (Q6): os casos de "Mais filtros", tokens excluídos, paginação, fonte com falha, score, fatores e Risco, nos testes Jest e no spec `u4-discovery`; e os casos do "Pausar", da contagem e da "Última operação" do painel, cuja função continua no detalhe do bot. Cada caso apagado é listado no resumo da Unit.
