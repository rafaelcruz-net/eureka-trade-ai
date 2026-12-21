# Especificação funcional da U2 (u2-painel-scanner)

Entradas: `inception/units-generation/unit-of-work.md` e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US2.1 a US2.4), `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md` (WebDashboard, WebScanner, BotsModule, LedgerModule, RealExecutionModule, PnlModule), `inception/contract-design/contract-summary.md` (C1 e C3), as pranchetas `Main`, `PainelEscuro`, `Scanner` e `ScannerEscuro`, mais `rules.md`, `frontend-components.md` e `functional-design-questions.md` desta pasta.

As pranchetas escuras só importam a clara com a paleta escura: estrutura, tamanhos e espaçamentos são os mesmos nos dois temas.

## Fluxos

### F1 Última ordem na lista de bots (US2.2; BR2.1 a BR2.4)

1. O app pede `GET /api/v1/bots` como hoje.
2. O módulo `bots` monta a página e separa os bots por modo.
3. Para os bots PAPER, pede ao `ledger.api` uma leitura em lote nova, filtrada pelo tenant e pela pessoa, que devolve `Map<botId, Instant>` com a última execução PAPER de cada bot (consulta lateral sobre `fill`, usando o índice `fill_bot_filled_idx`).
4. Para os bots REAL, pede ao `realexecution.api` uma leitura em lote nova, filtrada pelo tenant e pela pessoa, que devolve `Map<botId, Instant>` com a hora da última ordem `CONFIRMED` de cada bot (a hora de atualização da ordem confirmada, porque não há coluna própria da confirmação). `CONFIRMED` é estado final; um teste confere que nenhuma escrita muda `updated_at` de uma ordem confirmada, e se alguma mudar, o código registra o desvio e usa a hora da transição para `CONFIRMED`. A leitura por bot que já existe (`LedgerReadModel.lastFilledAt`) não serve à lista porque é uma consulta por bot e sem tenant. Um índice parcial novo `(bot_id, updated_at DESC) WHERE state = 'CONFIRMED'` entra por migração aditiva.
5. Cada item recebe `lastOrder`: `AT` com o instante, `NONE` quando o bot não está no mapa, `UNKNOWN` para todos os bots do modo cuja leitura falhou (o erro vai para o log com o `correlationId`; a lista responde 200).
6. Os nomes das duas leituras (C1, pergunta aberta do contrato) são `LedgerReadModel.lastPaperExecutionByBot` e `RealExecutionPort.lastConfirmedRealOrderByBot`, como no contrato, ou o nome mais próximo do padrão de cada interface, registrado no resumo do código.
7. O `openapi-guest.yaml` ganha `lastOrder` opcional em `BotSummary` e os três esquemas da união; os tipos do app são gerados de novo e o `check:api` passa.

### F2 Patrimônio PAPER (US2.1; BR2.5, BR2.6)

1. O painel pede uma leitura nova do módulo `pnl`, só PAPER, com o tenant e a pessoa do contexto de autenticação: `GET /api/v1/pnl/paper-equity` (nome de trabalho; o nome final segue o padrão das rotas de P&L e entra no `route-registry.yml` com o seu teste negativo).
2. A resposta é a união `AT` (valor em US$, decimal exato em texto, e `asOf`) ou `UNKNOWN` (com o motivo), nunca zero no lugar de um valor ausente.
3. O cálculo lê o último patrimônio que o `EquityMarkingJob` já marca por conta PAPER (`equity_peak.last_equity` e `last_equity_at`, tabela do próprio módulo `pnl`), pelas contas abertas que o `ledger.api` informa, somando as contas PAPER dela abertas ou em fechamento, inclusive as de bots excluídos que ainda não fecharam; contas encerradas ficam fora. Sem recálculo por bot.
4. `UNKNOWN` quando alguma conta tem `last_equity` vazio (sem preço confiável), ainda não foi marcada ou foi marcada há mais de 5 minutos; `asOf` é a marcação mais antiga (BR2.5).
5. Os testes de resultado conhecido (uma conta, várias contas, conta de bot excluído ainda aberta na soma, conta encerrada fora da soma, `last_equity` vazio, conta sem marcação, marcação vencida, pessoa sem conta, outra conta nunca entra) são escritos antes do código (núcleo financeiro).
6. Os tipos novos entram nas listas `PAPER_DOMAIN` e `PAPER_DTOS` do `NeverSumModesArchitectureTest`, com a decisão registrada no resumo do código.
7. A rota nova e a lista de bots com `lastOrder` entram no cenário de carga `u5` (painel) antes da publicação, com o limite de consultas por página da lista; a mudança toca leituras pesadas do servidor e aciona o portão do `load-test`.

### F2a P&L do período nos cartões (US2.1; BR2.14)

1. Ao abrir, o painel pede a rota de P&L por modo que já existe com o período RANGE dos últimos 7 dias, além da leitura ALL que já faz.
2. A troca de 1D/7D/30D no gráfico também troca o período dessa leitura; só a linha "P&L do período" de cada cartão recarrega.
3. Bloco do modo indisponível ou leitura com falha: "desconhecido" na linha, sem apagar o saldo.

### F3 Painel (US2.1; BR2.6 a BR2.9, BR2.13)

1. O topo segue Main: h1 "Painel", os selos PAPER e REAL ao lado do h1 e a hora de atualização ao lado (BR2.13).
2. O aviso da fonte simulada, no visual de aviso da prancheta (fundo, borda e ícone de atenção; primeira frase em negrito).
3. Dois cartões lado a lado: "Simulado · PAPER" (patrimônio PAPER, selo US$, "Simulado: não é dinheiro real.") e "Real · carteira do bot" (saldo total da carteira, selo SOL, "Os dois modos nunca são somados."); número de 40 px com peso 700; abaixo, "P&L do período" do modo e a contagem de bots ativos do modo.
4. Uma linha com o cartão "P&L PAPER" (seletor 1D/7D/30D no visual da prancheta, gráfico de 220 px a partir de 768 px e 160 px abaixo) e o cartão "Do scanner" (lista sem cabeçalho, com o avatar, o símbolo, a fonte, o preço e a variação).
5. O cartão "Seus bots": h2, "Novo bot" e a tabela dos dois modos (Nome, Modo, Estado com ponto, P&L, Última ordem), dentro de uma região com rolagem própria em 360 px.
6. Carregando, vazio e erro de cada cartão: o cartão da prancheta com um texto do catálogo e "Tentar de novo" no erro.

### F4 Scanner (US2.3; BR2.10 a BR2.13)

1. O topo segue Scanner: h1 "Scanner" e a hora de atualização ao lado; à direita só "Tema escuro" e a carteira (já feito na U1).
2. Coluna principal: o aviso único das fontes ("Fontes: … Dados de teste, não são de mercado real."), o cartão de filtros (Buscar token, Liquidez mínima, Ordenar por, Aplicar), o cartão "Tokens" com a tabela de 7 colunas e a nota de "desconhecido" fora do cartão.
3. Ao lado, o cartão de detalhe: avatar, h2, fonte e hora, preço grande com a variação, gráfico de 150 px, intervalo 1h/4h/1D abaixo do gráfico, quatro blocos (Liquidez, Volume 24h, Holders, Idade) e "Criar bot PAPER com este token".
4. Saem "Mais filtros", paginação, "Exibindo x–y de z", os avisos de fonte com falha e de tokens excluídos e o bloco de avaliação (BR2.10). A lista mostra a primeira página da API.
5. Busca, carregando, vazio, erro, "desconhecido" e a escolha de um token funcionam como hoje, no visual da prancheta.

### F5 Comparação da B2 (US2.4)

Por decisão do fundador em 2026-12-17, o run do `captures` e a comparação lado a lado ficam para o fim do intent, depois da U4. A U2 fecha com o run verde do `ci` do commit e a contagem de casos do `verify.sh` contra a referência, com a queda dos casos apagados por Q6 listada caso a caso.

## Transições de tela

| De | Evento | Para |
|---|---|---|
| Painel carregando | as leituras voltam | cartões com dados, vazio ou erro, cada um por conta própria |
| Cartão com erro | "Tentar de novo" | cartão carregando |
| Painel | "Novo bot" | `/bots/new` |
| Painel | nome de bot na tabela | detalhe do bot (link do nome, como hoje no app) |
| Scanner | linha escolhida | detalhe do token ao lado |
| Scanner | "Aplicar" ou busca | lista carregando e depois a primeira página |
| Detalhe | "Criar bot PAPER com este token" | `/bots/new?chain=…&mint=…` |

## Diagrama

```mermaid
flowchart LR
  Web[apps/web painel] -->|GET /api/v1/bots| Bots[bots]
  Bots -->|lastPaperExecutionByBot| Ledger[ledger.api]
  Bots -->|lastConfirmedRealOrderByBot| Real[realexecution.api]
  Web -->|GET patrimônio PAPER| Pnl[pnl]
  Pnl -->|LedgerReadModel| Ledger
  Web -->|GET /api/v1/real/bot-wallet| Wallet[botwallet]
```

Texto: o painel lê a lista de bots (que pede a última ordem ao ledger e à execução REAL), o patrimônio PAPER (módulo `pnl`, pelo ledger) e o saldo da carteira do bot (já existente). Nenhum módulo lê tabela de outro.

## Resumo das regras

Derivado de `rules.md`: última ordem por modo e em lote (BR2.1 a BR2.4); patrimônio PAPER e saldo REAL, nunca somados (BR2.5 a BR2.7); tabela "Seus bots" e tempo relativo (BR2.8, BR2.9); scanner só com o que a prancheta desenha, sem "5m" e sem "Variação 24h" (BR2.10, BR2.11); "desconhecido" e frescor visíveis (BR2.12, BR2.13).

## Desvios e exceções desta Unit

| # | Desvio ou exceção | Motivo |
|---|---|---|
| D2-1 | Casos de teste do scanner apagados ("Mais filtros", excluídos, score e fatores, paginação, fonte com falha) | decisão do fundador (Q6), exceção à prática "o ajuste nunca apaga caso" |
| D2-2 | Sem "5m" no intervalo e sem ordenação por "Variação 24h" | a API não os tem (Q3) |
| D2-3 | Hora de atualização no topo do painel, que a prancheta Main não desenha | regra de frescor (Mandated `unknown`) |
| D2-4 | Nome de bot como link na tabela | a prancheta mostra texto; o link mantém o acesso ao detalhe, onde fica a pausa (Q2) |
| D2-5 | Captures da parte adiados para o fim do intent | decisão do fundador em 2026-12-17, exceção à regra ALWAYS do `project.md` de fechar cada parte com o run do `captures`; a exceção é levada ao ritual de aprendizado do ponto de controle da U2 |

## Antes do push

Rodar os testes de lista fechada que a mudança alcança: `GuestOpenApiContractTest`, `RouteRegistryTest`, `U7ContractsTest`, `NeverSumModesArchitectureTest`, `BotsArchitectureTest`, as contagens de changesets dos `Migration00xxIT` (o índice novo) e a paridade entre `apps/web` e `apps/admin`. Ao apagar casos do `u4-discovery` (Q6), conferir que as regras obrigatórias da descoberta continuam cobertas (nunca escolher token `unknown`, nunca passar de 10 tokens por ciclo) e dizer onde no resumo da Unit.
