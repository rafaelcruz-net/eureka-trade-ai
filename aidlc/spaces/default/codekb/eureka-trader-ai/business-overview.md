# Visão de negócio — eureka-trader-ai

## Propósito

**MemeTrade Analytics** é um SaaS de análise e operação automatizada de tokens de memes na rede Solana, hoje em
**beta PAPER por convite**: toda operação é simulada com saldo virtual, nenhuma ordem vai para a rede e nenhum dinheiro
real é usado. A fonte do produto é o PRD v1.3 (`PRD_MemeTrade_Analytics_v1.3_SaaS.md`); o código implementa o núcleo
"descoberta → avaliação → PAPER → P&L reconciliável", mais isolamento entre contas, auditoria, administração e
privacidade (LGPD).

**Atualização de 2026-11-21 (varredura focada do intent `261121-paper-real-unico`)**: o intent
`261113-trading-real-bot` construiu o modo REAL depois da varredura anterior. Hoje um bot nasce PAPER ou REAL (campo
`market`, fixo desde a criação). O bot REAL opera com a carteira do bot da pessoa (chave no KMS, assinatura só no
TxSigner), executa pela Jupiter e registra tudo num ledger REAL próprio (`real_ledger_entry`), separado do ledger
PAPER. O REAL continua desligado por padrão (`memetrade.real.enabled`) e depende da liberação aprovada pelo fundador.
O parágrafo abaixo descreve o estado de 2026-11-13 e vale hoje só para as partes fora da área analisada (por exemplo
`ModeGuardFilter` e os termos, não relidos nesta execução). O estado atual do REAL nas áreas analisadas está em
[architecture.md](architecture.md#estado-atual-do-modo-real).

> Estado de 2026-11-13: o modo REAL existia só como valor proibido; o banco, a API, a interface e os termos de uso
> diziam que ele estava indisponível.

## Atores

| Ator | Como entra | O que faz |
|---|---|---|
| Convidado (`BETA_USER`) | Convite emitido pelo administrador + assinatura de mensagem pela carteira (Phantom ou Solflare) | Vê o scanner, cria e opera bots PAPER, acompanha P&L, ledger e reconciliação, envia feedback, exerce direitos de titular |
| Administrador (`ADMIN`) | Carteira listada em `ADMIN_WALLET_ADDRESSES` + assinatura, por um app separado | Emite e revoga convites, liga e desliga o kill switch, vê o estado do sistema, lê feedback e a trilha de auditoria, atende pedidos de titular e anonimiza contas |
| Sistema (`system`) | Jobs agendados (processos `api` e `worker`) | Coleta mercado, recalcula risco, roda o ciclo dos bots, marca patrimônio, reconcilia, expurga dados com prazo |

Não existe papel de cliente pagante, cobrança nem assinatura: o PRD prevê isso para G4.

## Funcionalidades de negócio

| Área | O que o código entrega | Módulos |
|---|---|---|
| Entrada e conta | Login por mensagem assinada (nonce de uso único, 5 min), sessão de 15 min com renovação por cookie, conta criada só por convite com aceite dos termos e do aviso de risco, tela Conta | `identity`, `web-app` |
| Termos e privacidade | Termos e política versionados, publicação da versão vigente sem login, reaceite obrigatório quando a versão muda, tabela de retenção, pedidos de titular (acesso, correção, exclusão, portabilidade), anonimização | `identity`, `privacy`, `web-app`, `admin-app` |
| Descoberta | Scanner com filtros, ordenação e páginas por cursor sobre duas fontes simuladas, com fonte, horário, frescor, divergência e `unknown` explícito | `marketdata`, `scanner` |
| Avaliação de risco | Indicador de 0 a 100 por pesos versionados, faixa e dica `NO_TRADE` quando indisponível; nunca chamado de "seguro" | `riskassessment` |
| Bots PAPER | Assistente de criação a partir de dois modelos (momentum + volume, rompimento de faixa), limites versionados, ativar, pausar, retomar, parar; até 3 bots ativos por pessoa; saldo virtual de 100 a 10.000 USDC | `bots`, `decision` |
| Barreira de risco | Toda ordem passa por limites por ordem, exposição por token e total, slippage, liquidez mínima, frescor, intervalo, duplicidade, saldo, perda diária e drawdown; perda diária e drawdown pausam o bot | `riskcontrol` |
| Execução e contabilidade | Preenchimento simulado com spread, impacto, taxa e teto de consumo de liquidez; ledger append-only com compensação; posições, P&L realizado e não realizado, resumo diário, pico de patrimônio, reconciliação a cada 5 min e sob demanda | `ledger`, `pnl` |
| Bots REAL (2026-11-21) | O mesmo assistente e os mesmos modelos; `market = REAL` escolhido na criação só pela API (a tela de criação não envia `market`), exige carteira do bot ATIVA; o ciclo decide sobre o saldo e as posições da carteira do bot (compartilhada por todos os bots REAL da pessoa) e grava a decisão na fila REAL; não financia nem escreve o ledger PAPER; parar o bot não vende as posições | `bots`, `web-bots` |
| Execução REAL (2026-11-21) | Ordem por decisão aprovada pela barreira REAL, cotação e swap pela Jupiter, três modos da pessoa (`SIGNED`, `AUTO_EXITS`, `AUTO_FULL`), sessão de assinatura no navegador no modo Assinada, envio e confirmação, ordem ambígua, "vender tudo e sacar" (liquidação) | `realexecution`, `web-real` |
| Saídas condicionais e fiscal (2026-11-21) | Stop, alvo ou OCO da API Trigger da Jupiter por posição da carteira do bot (não por bot), cancelamento antes de qualquer venda a mercado (`PositionExitGuard`), exportação fiscal CSV do ledger REAL | `realexits`, `web-real` |
| P&L REAL (2026-11-21) | Realizado, não realizado e taxas em lamports, por custo médio por mint, da PESSOA inteira (todos os bots REAL e a liquidação juntos), sem período e sem filtro por bot; cartão próprio no painel e na área REAL, nunca somado ao PAPER | `pnl`, `web-real`, `web-dashboard` |
| Painel | Canal ao vivo dos bots, P&L e avisos de dados | `bots` (canal), `web-app` |
| Administração | Kill switch com histórico e reconciliação, estado do sistema só com contagens, convites, feedback, trilha | `administration`, `audit`, `feedback`, `admin-app` |
| Auditoria | Evento na mesma transação da ação (outbox), trilha append-only por 12 meses, carteira só como HMAC | `audit` |

## Regras de negócio que o código impõe

As regras abaixo estão no código, nos testes ou no banco, não só em documentos:

- **REAL e PAPER separados**: cada linha de negócio PAPER carrega `mode`, e as tabelas PAPER só aceitam `PAPER`. Desde
  o intent `261113-trading-real-bot` o REAL tem tabelas próprias (`real_ledger_entry` com `CHECK (mode = 'REAL')`,
  `real_order`, `real_conditional_order`), nunca linhas REAL nas tabelas PAPER; o bot guarda o modo em `bot.market`
  (`PAPER` ou `REAL`), enquanto `bot.mode` continua fixo em `PAPER`. `decision.mode` aceita `REAL` (0021).
- **P&L por bot só no PAPER**: cada bot PAPER tem a sua conta, as suas posições e o seu custo médio; o P&L REAL é da
  carteira do bot da pessoa, por mint, sem divisão por bot (detalhe em
  [architecture.md](architecture.md#como-o-pl-é-calculado-hoje)).
- **`unknown` nunca é zero**: `MarketValue` é um tipo selado (`Known` ou `Unknown`); um indicador indisponível vira
  `NO_TRADE`; regras ArchUnit proíbem `BigDecimal.ZERO` em `bots` e `riskcontrol` e ponto flutuante nos valores de
  mercado, ledger e risco.
- **Idempotência comum**: toda operação que muda estado passa pelo `IdempotencyGuard` do módulo `identity`; a ordem
  PAPER é única por `(tenant, mode, chave)`.
- **Ledger append-only**: gatilhos recusam UPDATE, DELETE e TRUNCATE em `ledger_entry` e `fill` para todo login;
  correção só por lançamento `COMPENSATION`.
- **Tenant do servidor**: tenant e pessoa vêm do token (ou, no worker, da linha do bot); toda rota de dados de cliente
  tem teste negativo nomeado em `tenancy/route-registry.yml`, senão o build falha.
- **Instantes em UTC e relógio injetável**: ArchUnit proíbe `Instant.now()` e similares fora de `ClockConfig`.
- **Nada de chave privada**: o produto nunca recebe seed phrase nem chave; a assinatura de login é conferida com
  Ed25519 nativo do Java; geração e importação de chave são proibidas em produção.

## Glossário

| Termo | Significado no código |
|---|---|
| PAPER | Modo simulado; único valor de `mode` aceito nas tabelas PAPER; valor padrão de `bot.market` |
| REAL | Modo com fundos reais; desde 2026-11 um valor de `bot.market`, com tabelas, módulos e telas próprias, desligado por padrão (`memetrade.real.enabled`) |
| `market` (do bot) | Campo do bot (`PAPER` ou `REAL`) escolhido na criação e nunca alterado; é ele, não `mode`, que diz se o bot é REAL |
| Carteira do bot | Uma carteira Solana por pessoa, gerada no KMS, que todos os bots REAL da pessoa usam; o ledger REAL é por carteira (`bot_wallet_id`), sem `bot_id` |
| Lamport | Menor unidade do SOL (10^-9); valores REAL são `long` em lamports, quantidades de token em unidades base |
| Liquidação ("vender tudo e sacar") | Pedido da pessoa que cancela as ordens não enviadas, vende cada posição da carteira do bot (`real_order` com `origin = 'USER_LIQUIDATION'` e sem bot) e saca tudo para a carteira principal |
| Saída condicional | Stop, alvo ou OCO da API Trigger da Jupiter sobre a posição inteira de um mint da carteira do bot; a venda entra no ledger REAL com a referência `conditional:<id>`, sem `real_order` |
| Slot | Janela UTC de 5 minutos; o ciclo de cada bot roda uma vez por slot, 60 s após o início |
| Barreira (`OrderGate`) | Contrato C14: avaliação obrigatória antes de qualquer execução |
| Kill switch | Estado global ON/OFF que pausa todos os bots com o motivo `SYSTEM` |
| Política de simulação | Parâmetros versionados do preenchimento PAPER (v1: spread 0,5%, impacto 1 ponto por ponto consumido, taxa 0,3%, teto de 10% da liquidez) |
| Reconciliação | Comparação interna de ordens, lançamentos, posições e resumo diário de uma pessoa |
| Gates G0 a G4 | Portões do PRD; G2 (arquitetura de delegação e threat model) e G3 (auditoria, testes e rollout real restrito) liberam o REAL |
| C-xx | Restrições do intent original (por exemplo C-06: nenhuma fonte de mercado real antes do G0) |
| Shell (2026-12-06) | Moldura comum das telas logadas: `AppShell` no app do convidado e `AdminShell`/`AdminLayout` no app do administrador (cabeçalho, navegação, avisos, rodapé legal) |
| Selo SIMULADO / REAL (2026-12-06) | `SimulatedBadge` (◇ SIMULADO) e `RealBadge` (◆ REAL, âmbar): texto + ícone, nunca só a cor |

## Contexto do intent `261113-trading-real-bot`

O intent pede trading REAL com modos "Assinada", "Automática nas saídas" (ordens condicionais da Jupiter) e
"Automática total" (carteira do bot gerada pelo sistema, chave no KMS, depósito até um teto, saque só para a carteira
principal), execução pela Jupiter, ledger REAL separado e reconciliado com a blockchain, limites por ordem e por dia,
kill switch e rollout em devnet antes da mainnet. As peças existentes que ele pode reaproveitar e os bloqueios que
precisa remover ou rediscutir estão em [architecture.md](architecture.md#pontos-de-extensão-e-bloqueios-para-o-trading-real)
e em [code-quality-assessment.md](code-quality-assessment.md#riscos-para-o-trading-real).

## Contexto do intent `261121-paper-real-unico`

O intent pede um único ambiente, na mainnet, onde a pessoa cria bots simulados (PAPER) e reais (REAL) lado a lado, com
P&L por bot nos dois modos e um total separado por modo, nunca somado (dólar no PAPER, SOL no REAL). O P&L REAL por bot
é calculado na leitura, por custo médio por bot; as vendas sem bot ("vender tudo e sacar" e saídas condicionais) são
rateadas entre os bots donos das quantidades vendidas; depois, o ciclo do bot REAL passa a vender só a própria
quantidade.

O que o código oferece e o que falta, nas áreas analisadas nesta execução:

| Pedido do intent | Hoje no código |
|---|---|
| Lista única de bots com o modo em texto | A API já devolve PAPER e REAL juntos em `GET /api/v1/bots`, com `market`; a interface se chama "Bots PAPER" e não mostra nem escolhe `market` |
| P&L PAPER por bot | Existe: `GET /api/v1/pnl?botId=&from=&to=` |
| P&L REAL por bot | Não existe: `GET /api/v1/real/pnl` é da pessoa inteira; a origem por bot está em `real_order.bot_id` |
| Total por modo | Existe em cartões separados no painel (`PnlCard` PAPER do dia em USDC, `RealPnlCard` REAL acumulado em SOL), sem período comum |
| Rateio das vendas sem bot | Não existe: a venda da liquidação não tem `bot_id`; a venda condicional nem entra no P&L REAL |
| Bot REAL vende só a própria quantidade | Não: o ciclo vende a posição inteira do mint na carteira do bot |

Os detalhes estão em [architecture.md](architecture.md#como-o-pl-é-calculado-hoje) e em
[code-quality-assessment.md](code-quality-assessment.md#riscos-para-o-intent-261121-paper-real-unico).

> Nota de 2026-12-01: a tabela acima registra o estado de 2026-11-21. O intent `261121-paper-real-unico` foi construído
> depois: hoje existem o P&L REAL por bot, o rateio, o total por modo (`GET /api/v1/pnl/by-mode`), a comparação
> (`GET /api/v1/pnl/compare`), as linhas por bot (`GET /api/v1/bots/{botId}/pnl/lines`) e a venda só da quantidade
> própria atrás da flag `memetrade.real.own-quantity-sell` (desligada por padrão). O estado atual está em
> [architecture.md](architecture.md#bots-exclusão-e-descoberta-2026-12-01).

## Contexto do intent `261201-bot-delete-discovery`

Atualização da varredura focada de 2026-12-01. O intent pede duas coisas:

1. **Excluir o próprio bot**: exclusão lógica com alguns segundos para desfazer; um rascunho que nunca operou é
   apagado de verdade; um bot REAL só quando estiver STOPPED e sem posição aberta; a ação é auditada; o id de um bot de
   outra conta responde 404; o ledger continua append-only e o P&L continua reconciliável.
2. **Descoberta automática**: criar um bot sem mint e sem regra; a seleção vazia passa a usar um filtro padrão do
   scanner ajustável pelo administrador, em PAPER e REAL, com uma tela nova no app do administrador.

O que o código oferece hoje, nas áreas analisadas:

| Pedido do intent | Hoje no código |
|---|---|
| Excluir um bot | Não existe: nenhuma rota, comando, estado, coluna ou evento de auditoria de exclusão; o fim de vida é `stop` (estado `STOPPED`, terminal) |
| Bot excluído some da lista | A lista (`GET /api/v1/bots`) devolve todos os bots da pessoa, rascunhos e STOPPED incluídos, com contagem total |
| Bot excluído mantém o P&L | O diretório do P&L (C8) já mostra STOPPED como `REMOVED` e mantém o resultado; rascunhos nunca entram no P&L |
| Rascunho apagado de verdade | Um DRAFT não tem linhas fora de `bot`; um VALIDATED PAPER já tem `bot_limits_version`, que recusa DELETE por gatilho |
| REAL só STOPPED e sem posição | `stop` de um bot REAL não vende: as posições ficam na carteira do bot (compartilhada); a quantidade própria de cada bot é lida pelo `pnl` (`RealBotHoldings`) |
| 404 para bot de outra conta | Todas as rotas de bots respondem 404; só as leituras de P&L auditam `TENANT_MISMATCH` |
| Bot sem token nem regra | Recusado: BR1.3 exige pelo menos um token ou uma regra, no servidor (duas vezes) e na tela |
| Filtro padrão do scanner | Não existe configuração ajustável; as regras da seleção (até 5) já filtram o scanner com limites inclusivos, até 10 tokens, por liquidez, `unknown` fora |
| Tela de administração do filtro | Não existe; o app do administrador tem telas de estado, convites, kill switch, REAL (usuários, tokens bloqueados, kill switch REAL, divergências, restauração), feedback e pedidos |

Detalhes em [architecture.md](architecture.md#bots-exclusão-e-descoberta-2026-12-01) e em
[code-quality-assessment.md](code-quality-assessment.md#riscos-para-o-intent-261201-bot-delete-discovery).

> Nota de 2026-12-06: o intent `261201-bot-delete-discovery` foi construído depois da tabela acima. Nos apps relidos em
> 2026-12-06 já existem a exclusão com desfazer (`features/bots/DeleteBotDialog`, `UndoToast`, `deletion-state.ts`), o
> fechamento de bot REAL antes de excluir (`RealCloseDialog`), a descoberta automática no assistente (`SelectionStep`,
> `useDefaultFilter`, `LastCycleTokens`) e, no admin, as telas `/filtro-padrao` (`features/default-filter`) e `/metas`
> (`features/beta-goals`). O backend dessas funções não foi relido nesta execução.

## Contexto do intent `261206-frontend-redesign`

Atualização da varredura focada de 2026-12-06 (`apps/web/` e `apps/admin/`, commit `182af9b`). O intent pede um visual
de produto final nos dois apps, com Tailwind CSS v4 e shadcn/ui, antes da publicação na AWS, sem mudar regra de
negócio, contrato da API, rota, texto legal nem `data-testid`.

### Telas que o código tem hoje

| App | Telas (rotas `page.tsx`) | Moldura |
|---|---|---|
| `apps/web` (20) | `/` (painel), `/entrar`, `/convite`, `/convite/[codigo]`, `/conta`, `/scanner`, `/bots`, `/bots/new`, `/bots/new/[botId]`, `/bots/[botId]`, `/pnl`, `/termos`, `/privacidade`, `/novo-aceite`, `/real`, `/real/ativacao`, `/real/carteira` (só redireciona para `/real`), `/real/deposito-saque`, `/real/modo`, `/real/ordens` | `AppShell` nas telas logadas (painel, scanner, bots, P&L, conta, REAL); entrada, convite, novo aceite, termos e privacidade têm leiaute próprio |
| `apps/admin` (17) | `/` (estado), `/convites`, `/feedback`, `/filtro-padrao`, `/kill-switch`, `/metas`, `/pedidos`, `/pedidos/[id]`, `/pedidos/novo`, `/privacidade`, `/termos`, `/real`, `/real/usuarios/[id]`, `/real/tokens`, `/real/kill-switch`, `/real/divergencias`, `/real/restauracao` | Página fina dentro de `AdminShell` (entrada, "Acesso restrito" ou `AdminLayout`), menos `/termos` e `/privacidade`, que são públicas |

### O que o código já garante e o redesenho precisa manter

| Regra de produto | Onde está no código hoje |
|---|---|
| Tema escuro com contraste mínimo de 4,5:1 | `src/lib/theme/tokens.ts` (`colors`, `textPairs`, `contrastRatio`) e o bloco `:root` de `src/app/globals.css` nos dois apps; testes `apps/web/src/lib/shell.test.tsx`, `apps/web/src/features/real/components/base.test.tsx`, `apps/admin/src/lib/theme/tokens.test.ts` |
| Cor nunca é o único sinal | `SimulatedBadge` (◇ SIMULADO), `RealBadge` (◆ REAL), marcas "⚠ Desatualizado", "≠ Fontes divergem", "? unknown" no scanner |
| Aviso de dinheiro simulado | Etiqueta "MODO PAPER (simulado)" no cabeçalho do `AppShell`; `SimulatedBadge` nos blocos de P&L |
| `unknown` visível, nunca zero | `features/scanner/MarketValueCell.tsx`, `RiskCell.tsx`, `pnl/SignedValue.tsx`, `pnl/PnlModeBlock.tsx` (atributo `data-status`) |
| PAPER e REAL nunca somados | Blocos e cartões separados (`DashboardModeCards`, `PnlModeBlock`), testes de cada cartão |
| Sem promessa de lucro | `src/content/prohibited-terms.json` e `prohibited-terms.test.ts` sobre o catálogo de textos |
| Teclado e foco visível | `:focus-visible` com contorno de 3 px, link "Pular para o conteúdo", diálogos com trava de foco e retorno do foco |
| 360 px sem rolagem lateral | `TableScroll` (`role="region"`, `aria-label`, `tabIndex=0`) em 27 lugares no web e 8 no admin; specs medem `scrollWidth - clientWidth` |
| Segurança do navegador | CSP com nonce no `middleware.ts` de cada app; nenhum `NEXT_PUBLIC_*`; lista fechada de dependências de produção testada |

Os limites técnicos do redesenho estão em [architecture.md](architecture.md#frontends-moldura-visual-e-travas-do-redesenho-2026-12-06)
e os riscos em [code-quality-assessment.md](code-quality-assessment.md#riscos-para-o-intent-261206-frontend-redesign).

## Contexto do intent `261210-restyle-v2`

Atualização da varredura focada de 2026-12-10 (`apps/web/` e `apps/admin/`, commit `6dab7e7`). O intent
`261206-frontend-redesign` foi construído depois da varredura anterior: os dois apps já usam Tailwind CSS v4 e o kit
shadcn/ui, com um tema escuro único. A reestilização v2 leva os dois apps ao canvas aprovado
(`docs/design/reestilizacao-v2/`): tema claro por padrão com tema escuro opcional, Plus Jakarta Sans nos textos e
JetBrains Mono nos números, selos com seis variantes sem ícone e os componentes do canvas, sem mudar regra de negócio,
rota, contrato da API, os textos e `data-testid` que os specs leem nem a CSP estrita.

As telas são as mesmas da tabela "Telas que o código tem hoje" acima (20 no `apps/web`, 17 no `apps/admin`); nenhuma
rota entrou ou saiu desde 2026-12-06.

### O que o código garante hoje e a reestilização precisa manter

| Regra de produto | Onde está no código hoje (2026-12-10) |
|---|---|
| Tema num lugar só | `src/app/theme.css` em cada app, igual nos dois (paridade conferida por `apps/web/src/app/theme.test.ts`); cores, raio e fontes ligados ao Tailwind por `@theme inline` |
| Contraste mínimo | 4,5:1 para texto e 3:1 para a borda de campo e o anel de foco, sobre `background`, `card` e `popover` (`lib/theme/contrast.ts`: `TEXT_PAIRS`, `UI_PAIRS`); testes `app/theme.test.ts` dos dois apps, `lib/shell.test.tsx`, `features/real/components/base.test.tsx` e `apps/admin/src/features/real/real-admin.test.tsx` |
| Cor nunca é o único sinal | Selos com texto e símbolo (`◇ SIMULADO`, `◆ REAL`, estados das ordens REAL de `○` a `⊘`); `unknown` em itálico e com a palavra; valores com sinal e palavra, não só verde ou vermelho |
| Aviso de dinheiro simulado | Selo "MODO PAPER (simulado)" no topo (`components/shell/TopBar.tsx`) e `SimulatedBadge` nos blocos de P&L |
| PAPER e REAL nunca somados | Blocos e cartões separados por modo (`DashboardModeCards`, `PnlModeBlock`) |
| Movimento contido | Animações de 150 a 200 ms (`app/durations.test.ts`) e nenhuma com `prefers-reduced-motion` (`theme.css`) |
| 360 px sem rolagem lateral | `TableScroll` e as classes de quebra de texto; specs `zz-u2-screen-width`, `u4-admin-width` e os de cada área |
| CSP estrita no app do convidado | `style-src 'self' 'nonce-…'`; o `<style>` da trava de rolagem do Radix leva o nonce (`lib/csp/NonceProvider.tsx` com `get-nonce`); spec `csp-radix` |
| Sem promessa de lucro | `content/prohibited-terms.test.ts` sobre o catálogo `lib/i18n/messages.ts` |

### O que ainda não existe no código

- uma segunda paleta, um botão de tema, a escolha guardada no navegador e um script que aplique o tema antes da
  primeira pintura;
- Plus Jakarta Sans (os dois apps usam Inter e JetBrains Mono);
- um selo com seis variantes: o kit tem 4 (`simulated`, `real`, `unknown`, `state`), e o estado de um bot é texto puro
  (`stateText` de `features/bots/states.ts`), não selo;
- a marca grafite do admin: o admin mostra só o nome "MemeTrade Admin" em texto, sem marca nem ícone de aba;
- gráficos: nenhuma biblioteca de gráfico; P&L e scanner são tabelas e números.

As travas técnicas estão em
[architecture.md](architecture.md#frontends-tema-e-travas-da-reestilização-v2-2026-12-10) e os riscos em
[code-quality-assessment.md](code-quality-assessment.md#riscos-para-o-intent-261210-restyle-v2).

## Contexto do intent `261211-canvas-charts`

O intent quer gráficos que o canvas desenhou e que o código ainda não alimenta: a evolução do P&L PAPER no painel, a
tendência por token e a variação em 24 h no scanner e o gráfico de preço no detalhe de um token. A varredura de
2026-12-11 (commit `c4b3d80`) confirma o que a Unit `u5-canvas-charts` do intent `261210-restyle-v2` registrou: a API
do convidado não entrega nenhuma série.

### O que o código tem hoje para isso

- **Patrimônio PAPER**: cada bot PAPER tem a própria conta, e o código guarda só o último patrimônio e o maior já
  visto (`equity_peak`), atualizados a cada preenchimento e a cada minuto. Não há histórico.
- **Resultado PAPER**: o resultado realizado por dia existe (`pnl_daily`); o não realizado é calculado na hora com o
  preço atual. O painel mostra o resultado desde o início, em dois blocos (Simulado em US$ e Real em SOL), nunca
  somados.
- **Preço dos tokens**: o mercado guarda uma amostra a cada 5 minutos por fonte, mas só por 24 horas; depois a limpeza
  horária apaga. A lista do scanner mostra só os valores atuais.

### Regras de negócio que valem para as séries

- Dado ausente é `unknown`, nunca zero: uma hora sem preço confiável é uma lacuna na série, visível como tal.
- PAPER e REAL nunca são somados, nem num gráfico; a série do painel é só do PAPER.
- Cada leitura de dado de cliente filtra pelo tenant e pela pessoa; o preço dos tokens é dado global, sem tenant.
- Instantes em UTC, convertidos para o fuso da pessoa só na tela.
- Nenhum texto promete lucro; o gráfico mostra o que aconteceu, com fonte e horário.

## Contexto do intent `261213-canvas-fidelity` (2026-12-13)

O intent deixa o `apps/web` e o `apps/admin` iguais às pranchetas do canvas da reestilização v2
(`docs/design/reestilizacao-v2/canvas/*.dc.html`) nas fontes, nos textos, nos links e nos layouts. A diferença para os
intents de visual anteriores é que os textos que os specs e os testes Jest leem também mudam, e os testes mudam junto
(decisão do fundador de 2026-12-13, registrada em `docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md`).
Código lido no commit `200ed21`; o código dos apps é o mesmo do `b08d6de`.

### O que o código tem hoje para isso

- **Textos num catálogo por app, mas não num só arquivo.** O `apps/web` tem o catálogo `lib/i18n/messages.ts`, que
  junta por importação os textos de `features/bots/messages.ts`, `features/data-requests/messages.ts` e
  `features/dashboard/messages.ts` (este último guarda também o menu, `navMessages`). Outros catálogos ficam fora dele:
  `features/real/messages.ts`, `features/legal/messages.ts`, `features/reacceptance/messages.ts`,
  `features/bots/mode-messages.ts` (lista "Meus bots", etapa 1 "Modo e nome", "Criar rascunho simulado"),
  `features/bots/close-messages.ts`, `features/bots/deletion-messages.ts` e `features/pnl/mode-messages.ts` (o h1
  "Resultado" da tela de P&L). O `apps/admin` tem `lib/i18n/messages.ts` e os catálogos de `features/real` e
  `features/legal`. Mudar um texto da tela é mudar uma linha de um desses arquivos.
- **Dois textos fora de qualquer catálogo**: `aria-label="Paginação"` em `features/scanner/ScannerScreen.tsx` e
  `aria-label="Carteiras disponíveis"` em `features/auth/LoginScreen.tsx`.
- **Marca**: "MemeTrade Analytics" no web (`navMessages.appName` e `messages.app.name`, também o título da aba) e
  "MemeTrade Admin" no admin.
- **Busca de token**: não existe. A lista do scanner (`GET /api/v1/scanner/tokens`) só filtra por campos numéricos e por
  fonte. O universo é maior que uma página (o adaptador simulado gera 200 tokens por fonte, com duas fontes; a página
  tem no máximo 100 linhas), então uma busca só no navegador não acharia tokens das páginas seguintes.
- **"Criar bot PAPER com este token"**: o assistente já aceita um token vindo do endereço (`?chain=&mint=`, em
  `features/bots/BotWizard.tsx`, função `scannerToken`), e `BotCreate` repassa a query; nenhum lugar do scanner leva
  hoje a `/bots/new?…`. O botão é só do app.

### Regras de negócio que valem para a fidelidade ao canvas

- Os modos nunca são somados: os dois blocos (Simulado e Real) do painel e do P&L continuam separados, e o PAPER
  continua mostrado como simulado.
- Dado ausente continua visível como dado ausente, com fonte e horário; trocar a palavra "unknown" por
  "desconhecido" muda só o texto do catálogo (as chaves `unknown` de `messages.scanner`, `messages.pnl`,
  `dashboardMessages.chart` e `botMessages`), nunca o tipo `unknown` do código.
- A entrada por convite e o novo aceite registram hoje dois aceites explícitos (termos e aviso de risco); o canvas mostra
  uma caixa só no convite e duas caixas sem o aviso de risco no novo aceite. Mudar isso muda o que a pessoa declara
  (decisão jurídica, não de visual).
- A tela do REAL no menu ("Carteira do bot") só aparece com o REAL ligado no servidor; o rodapé legal aparece em toda
  tela logada nos dois apps; o admin mostra a nota fixa de que não vê ledger nem carteira completa dos convidados.
- O botão "Compensar" das divergências do REAL no admin é um lançamento compensatório (o ledger é só de inclusão); o
  canvas o chama de "Resolver".
- Nenhum texto promete lucro: o `prohibited-terms.test.ts` varre o catálogo principal do web, e os textos novos que
  entrarem nele passam pela varredura.

## Contexto do intent `261216-web-canvas-fidelity` (2026-12-16)

O intent faz cada tela do `apps/web` seguir a sua prancheta do canvas (`docs/design/reestilizacao-v2/canvas/*.dc.html`,
21 pranchetas do app), nos dois temas. Na revisão do fundador em 2026-12-16, o app continuava diferente do canvas
(links, fontes e quadros), embora o intent `261213-canvas-fidelity` tenha entregado a fidelidade no `apps/admin`. O
`apps/admin`, a API, o backend, o banco, os contratos e as regras de negócio ficam fora (C-01). A publicação na AWS e os
convites do beta esperam o fim desta reestilização.

### O que o código tem hoje para isso

- 20 rotas de página no `apps/web` (lista em [code-structure.md](code-structure.md)); as telas com sessão são
  montadas na moldura única (`AppShell`, `TopBar`, `PrimaryNav`), e as telas sem sessão (entrada, convite, novo
  aceite, termos e privacidade) montam o próprio cabeçalho com o botão "Tema escuro".
- O tema já tem as duas paletas do canvas, as seis variantes do selo e os papéis de cor das pranchetas (`--hero`,
  `--row-selected`, `--segment-active`, `--option-selected`, `--trend-flat`, `--link`); a escolha de tema fica no
  navegador e vale desde a primeira pintura.
- O que deixa o app diferente do canvas está no código de apresentação, não nos dados: as regras de base do
  `globals.css` (link sublinhado em toda âncora, inclusive as que parecem botões; margens de parágrafos, listas e
  tabelas; negrito em 700), os tamanhos e pesos do kit e das classes compartilhadas, a ausência de sombras no tema e
  do peso 500 da fonte dos textos. Os detalhes estão em [architecture.md](architecture.md) e
  [code-quality-assessment.md](code-quality-assessment.md).

### Regras de negócio que valem para a fidelidade ao canvas

- A troca é só de visual: os dados mostrados, os estados (carregando, erro, `unknown`), os modos e os comandos de cada
  tela continuam os mesmos. Dado de mercado ausente continua um tipo próprio, mostrado como "desconhecido" no selo
  neutro.
- PAPER e REAL continuam em blocos separados, cada um na sua unidade (US$ e SOL), sem total geral; o selo de cada modo
  tem uma cor com um único sentido em todo o site.
- Nenhum texto promete lucro; todo texto de interface vem do catálogo do app e passa pela varredura de termos
  proibidos.
- A acessibilidade básica do beta continua: teclado, foco visível, rótulos visíveis, contraste de 4,5:1 (texto) e 3:1
  (borda de campo e anel de foco) nos dois temas, um h1 por tela e cor nunca como único sinal; em 360 px a página nunca
  rola para o lado.
- A CSP estrita do app continua: sem estilo inline e sem `'unsafe-inline'`.

## Contexto do intent `261221-textos-legais` (2026-12-20)

O fundador pediu os textos reais dos Termos de uso e da Política de privacidade para aprovar antes do lançamento do
beta. Esta seção diz o que existe hoje e quais fatos do produto os textos precisam descrever com verdade. O detalhe da
mecânica está em [architecture.md](architecture.md#textos-legais-aceite-e-dados-pessoais-2026-12-20).

### O que existe hoje

- Os textos vivem na API, no catálogo `apps/api/src/main/resources/terms/vN/`, uma pasta imutável por versão. Os apps
  só mostram o que a API devolve.
- **v1**: legacy, só PAPER, começa com "Versão provisória, pendente de revisão jurídica"; tem só termos e aviso de
  risco.
- **v2**: rascunho nunca publicado, sem revisão registrada; fica só porque uma pasta nunca é apagada.
- **v3**: a versão marcada como vigente desde 2026-11-20. É um texto completo, escrito pelo projeto a partir do que o
  sistema faz e aprovado pelo responsável. A revisão está registrada de forma genérica ("Assessoria jurídica do
  projeto"). Ela traz termos (15 seções), aviso de risco (5), política de privacidade (10), um resumo de cada documento
  e a tabela de retenção de 22 linhas.
- O que a v3 não traz e um texto de lançamento costuma trazer: quem é o controlador (nome, CNPJ, endereço), lei
  aplicável e foro, idade mínima explícita (hoje só "idade e capacidade legal"), limitação de responsabilidade,
  suspensão e encerramento da conta pelo serviço, propriedade intelectual, a lista completa dos direitos do titular
  (portabilidade, informação sobre compartilhamento, revogação, reclamação à ANPD) e os operadores pelo nome.

### Dados pessoais que o produto trata (fatos do código)

| Dado | Onde | Prazo e fim (catálogo de retenção) |
|---|---|---|
| Endereço público e provedor da carteira (Phantom ou Solflare) | `wallet` | Enquanto a conta existir; apagados na anonimização |
| Versão e instante do aceite dos termos, convite usado, origem (`INVITE` ou `REACCEPTANCE`) | `terms_acceptance`, `invite` | Enquanto a conta existir; sem vínculo depois da anonimização |
| Desafios de login (carteira, domínio, mensagem) | `login_challenge` | 24 horas depois de expirar |
| Sessões (só o digest do token de renovação; nenhum IP nem agente do navegador) | `user_session` | 30 dias depois do fim ou da revogação |
| Bots, limites, decisões, ordens e P&L PAPER, inclusive os retratos horários | módulos `bots`, `decision`, `ledger`, `pnl` | Enquanto a conta existir; retratos em 31 dias; HOLD e NO_TRADE em 30 dias |
| Comentários do feedback (texto livre) | `feedback_entry` | 180 dias; apagados na hora na anonimização |
| Trilha de auditoria (carteira só mascarada, 4+4 caracteres, e HMAC) | `audit_event`, `audit_outbox` | 12 meses; saída 7 dias após a entrega |
| Pedidos de titular (texto, e-mail de contato quando vêm pelo e-mail do encarregado, resposta) | `data_subject_request` | 12 meses depois de concluídos |
| Carteira do bot, carteira principal, teto, modo, consentimentos assinados | `bot_wallet_account` e tabelas do REAL | Enquanto a conta existir; apagados na API na anonimização; o TxSigner guarda sem exclusão a política e cada assinatura |
| Ledger, depósitos e saques do REAL | `real_ledger_entry` | Nunca apagado nem editado; sem vínculo depois da anonimização |
| Ordens, saídas condicionais, liberações, divergências do REAL | tabelas do REAL | 5 anos; pedidos de decisão, conferências e comandos 13 meses |

| E-mail do pedido de convite do site | `waitlist_request` | 90 dias depois do pedido, ou quando ele vira convite, o que vier primeiro (desde a migração `0038` e a política v5, 2026-12-22) |

Nenhuma tabela guarda nome, e-mail da conta, documento ou dado de pagamento. Conferido de novo em 2026-12-29: o único
e-mail guardado fora dos pedidos de titular é o do pedido de convite, que não tem ligação com a conta.

### No navegador

- Um único cookie: `mt_refresh` (HttpOnly, Secure, SameSite=Strict, só no caminho `/api/v1/auth/refresh`), com
  renovação de 8 horas e sessão de no máximo 12 horas; o token de acesso fica só na memória da página (15 minutos).
- `localStorage` `memetrade.theme` (`light` ou `dark`), que nunca sai do aparelho.
- `sessionStorage` `memetrade.invite.acceptance` (versão dos termos e as duas marcas de aceite durante a entrada por
  convite; nunca o código do convite).
- Nenhuma ferramenta de análise, publicidade ou pixel. A v3 diz isso e cita só o cookie; o `localStorage` e o
  `sessionStorage` não aparecem no texto.

### Terceiros que recebem dados ou servem o produto

- **AWS** (conta `mainnet`, região `us-east-1`): hospedagem, banco, logs e o KMS da chave da carteira do bot. A
  transferência internacional e o local aparecem nos campos de implantação da página.
- **CoinGecko**: fonte de dados de mercado. Recebe só consultas de tokens, nenhum dado de pessoa.
- **Jupiter** e **provedores de RPC** (primário e secundário): recebem os dados da ordem e o endereço da carteira do
  bot, no REAL.
- **Rede Solana**: pública; as transações do REAL ficam visíveis para sempre.
- **Phantom e Solflare**: rodam no navegador da pessoa; o produto só recebe o endereço público e a assinatura.

### Direitos e pedidos

- Com login, o pedido é feito na Conta ("Fazer um pedido"), nos tipos acesso, correção, exclusão e outro; não há tipo
  próprio de portabilidade. Prazo de resposta: 15 dias; até 10 pedidos por hora.
- Sem login (conta anonimizada ou carteira perdida), pelo e-mail do encarregado de dados, que o administrador registra.
  Para acesso ou exclusão de uma conta ativa, a pessoa confirma a identidade assinando uma mensagem com a carteira
  (válida por 24 horas).
- A exclusão é uma anonimização feita pelo administrador. Ela é recusada enquanto a carteira do bot tiver saldo,
  posição, ordem ou saque em andamento ou houver ordem condicional aberta.

### Regras de negócio que os textos precisam respeitar

- Nunca prometer lucro nem garantia de detecção de fraude. Os testes da API passam a lista de termos proibidos em toda
  versão do catálogo.
- O saque para a carteira principal registrada continua disponível sem o novo aceite dos termos.
- REAL e PAPER nunca se somam; o REAL é liberado por pessoa, com quarentena de 24 horas, e começa fechado para
  convidados (a primeira leva do beta é só PAPER, até 20 pessoas).
- Uma versão nova dos termos exige novo aceite de todos os convidados.

## Contexto do intent `261221-site-comercial` (2026-12-21)

O intent constrói o site comercial público do MemeTrade a partir do canvas aprovado
(`docs/design/site-comercial/canvas`, temas claro e escuro): um site estático no domínio raiz, fora do `apps/web`, com
um formulário de pedido de convite que grava na API, contagem de visitas própria, uma tela nova "Lista de espera" no
`apps/admin` e a finalidade "pedido de convite" na política de privacidade. Esta seção registra o que o código tem
hoje para isso, lido no commit `cbb6f99`.

**Atualização de 2026-12-29**: o intent foi construído depois desta varredura. O site (`apps/site`), o pedido de
convite, a tela "Lista de espera" e a contagem de visitas existem no código; a política vigente é a v5. Os itens "Sem
lista de espera" e "Sem contagem de visitas" abaixo ficam como registro do estado de 2026-12-21.

### O que o código tem hoje para isso

- **Convite**: o beta é fechado por convite de uso único. O administrador emite o convite na tela "Convites" do
  `apps/admin`, escolhendo um tenant ativo e a validade (1 hora a 30 dias, padrão 7 dias). O código completo aparece uma
  única vez, com o botão "Copiar link" (`<app>/convite/<código>`); depois só os 4 últimos caracteres existem. O convite
  não guarda e-mail nem nome de ninguém.
- **Sem envio de e-mail**: o projeto não tem serviço de e-mail. O link do convite é copiado e enviado pelo fundador
  por fora do produto, como já acontece com as respostas dos pedidos de titular registrados a partir do e-mail do
  encarregado de dados.
- **Sem lista de espera**: não existe pedido de convite, lista de espera nem tela para ela. A rota `/pedidos` do admin
  já é dos pedidos de titular (LGPD).
- **Sem contagem de visitas**: nenhuma ferramenta de análise, pixel ou beacon existe nos apps nem na API. A política
  v4 diz, na seção "Não usamos rastreamento", que não há cookies de publicidade, pixels nem ferramentas de análise de
  terceiros e que o único cookie é o `mt_refresh`.
- **Páginas públicas de hoje**: `/termos` e `/privacidade` do `apps/web` leem os documentos legais da API sem login; a
  entrada do app (`/entrar`) e a aceitação do convite (`/convite/<código>`) também são públicas.

### O que o canvas do site mostra (resumo)

- Topo com navegação por âncoras (funcionalidades, como funciona, segurança, perguntas), botão "Tema escuro" e
  "Entrar"; abertura com o título, o formulário "Pedir convite" (um único campo "Seu e-mail" e o botão) e o aviso
  "Para maiores de 18 anos. Criptoativos têm alto risco: não há promessa de lucro."; uma prévia do scanner com dados
  fictícios e um token `desconhecido`.
- Seções: resumo em quatro pontos, funcionalidades (seis cartões), como funciona (quatro passos), PAPER e REAL lado a
  lado, segurança (quatro cartões), facilidades, perguntas frequentes (seis, em acordeão), chamada final e rodapé com
  "Termos de uso", "Política de privacidade" e o e-mail administrativo.
- O destino do formulário e os links "Entrar" e legais estão em aberto no canvas (`href="#"`).

### Regras de negócio que o site precisa respeitar

- Nunca prometer lucro nem garantia de detecção de fraude (termos proibidos; hoje varridos nos catálogos dos dois apps).
- REAL e PAPER sempre separados e nunca somados, inclusive em texto de marketing.
- Dado ausente aparece como "desconhecido", nunca zero.
- A primeira leva de convites vai a no máximo 20 pessoas e só para o PAPER; nenhum convite sai antes da fatia verde na
  mainnet e das pendências SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas.
- Todo dado pessoal novo (o e-mail do pedido de convite) precisa de finalidade, base legal e prazo na política e de uma
  linha no catálogo de retenção que o código aplica.

## Contexto do intent `261229-cadastro-usuario` (2026-12-29)

O intent acrescenta um cadastro mínimo à entrada por convite: nome completo, e-mail (igual ao do convite), país, data
de nascimento e CPF, gravados junto com a conta depois da assinatura da carteira. Quem já tem conta preenche no próximo
login, junto com o aceite de uma política nova. O administrador passa a ver os dados e a poder bloquear a conta. Esta
seção registra o que o código tem hoje, lido no commit `c468efa`.

### Como uma pessoa entra hoje

1. Pede um convite no site; o e-mail entra na "Lista de espera" do admin.
2. O administrador emite o convite, pela lista de espera ou pela tela "Convites", e manda o link à mão. O convite é de
   uso único, com validade de 1 hora a 30 dias (padrão 7 dias).
3. A pessoa abre `/convite/<código>`, lê os textos vigentes e marca o aceite dos termos e do risco.
4. Conecta a Phantom ou a Solflare e assina a mensagem de login.
5. A conta nasce nessa hora, com a carteira e o aceite, e a pessoa cai no painel.

Nenhum passo pergunta quem a pessoa é. A conta é só a carteira, o tenant, o papel, o estado e as datas.

### O que falta para o cadastro

- **Nenhum dado de cadastro existe**: nem nome, e-mail, país, data de nascimento ou CPF, em tabela, rota ou tela.
- **O convite não sabe o e-mail**: a emissão direta não o pergunta. Pela lista de espera, o pedido é apagado, com o
  e-mail, na mesma transação que cria o convite. A regra "o mesmo e-mail do convite" não tem com o que comparar.
- **Não há tela de usuários no admin**: a tela "REAL" lista só quem tem carteira do bot; a de "Convites" não diz quem
  usou cada convite.
- **Não há bloqueio de conta**: o estado `DISABLED` existe no banco e o login o respeita, mas nada o grava.

### Regras de negócio que o cadastro precisa respeitar

- O saque para a carteira principal registrada fica disponível a qualquer momento. Hoje ele passa sem o novo aceite;
  uma trava de "cadastro pendente" e o bloqueio da conta precisam manter essa saída.
- O pedido de convite é apagado quando vira convite. Guardar o e-mail no convite é um dado novo, com finalidade e
  prazo próprios na política.
- Uma versão nova dos textos exige novo aceite de todos os convidados e aprovação do advogado registrada.
- A política v5 e os termos já dizem que o produto é para maiores de 18 anos; hoje nada confere a idade.
- Exclusão, cópia dos dados e catálogo de retenção valem para todo dado pessoal novo.
