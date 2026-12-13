# Comparação do `apps/web` com o canvas da reestilização v2 (2026-12-13)

Levantamento feito depois de o fundador testar o app local, com o código do `b08d6de`. A queixa dele: as telas estão diferentes do protótipo, principalmente nos links, nos textos e na tela de login. A comparação é das pranchetas de `canvas/*.dc.html` com o código atual do `apps/web`. O `apps/admin` ainda não foi comparado.

Legenda:
- **(a)** mantido de propósito: um spec ou teste lê o item, ou a decisão C-15/Q3 do `261210-restyle-v2` congelou todos os textos;
- **(b)** lacuna: nada impedia seguir o canvas;
- **(c)** conteúdo de exemplo do canvas, ou algo que o produto não tem.

## Decisões do fundador (2026-12-13)

- O app fica **exatamente** igual ao protótipo, nas fontes, nos textos, nos links e nos layouts. Isso vale também para os textos que os specs de ponta a ponta e os testes Jest leem: os testes mudam junto, e a regra do `team.md` que congelava os textos numa troca de visual deixa de valer para este trabalho.
- O trabalho é um intent novo, separado do `261211-canvas-charts`.
- O que o protótipo mostra e o produto não tem vira pergunta do plano desse intent: a busca de token, "Criar bot PAPER com este token", o intervalo de 5 min e a frase "Ao entrar, você aceita os Termos…".

## 1. Login: `Entrar.dc.html` × `features/auth/LoginScreen.tsx`

| Canvas | App hoje | Causa |
|---|---|---|
| Duas colunas. À esquerda, o painel "Sobre o MemeTrade" com a marca, "Memecoins analisadas com fonte, horário e cobertura.", "Teste estratégias no modo simulado…" e as pílulas "Beta por convite" e "Simulado em US$, real em SOL, nunca somados". | Uma coluna, só com o cartão central. | (b). O único limite é `LoginScreen.test.tsx:155-160`: do h1, um Tab vai ao botão de conectar. |
| Rodapé do cartão: "Ao entrar, você aceita os Termos de uso e a Política de privacidade", com dois links. | Sem links legais na tela de login. | Os links são (b). A frase precisa de decisão jurídica, porque o aceite hoje é explícito. |
| Um botão "Conectar Phantom", sempre visível. | Só as carteiras detectadas. Sem extensão: "Nenhuma carteira compatível encontrada." | (a)/(c). Testids `login-no-wallet` e `login-connect-phantom`. |

## 2. Navegação: `WebNav.dc.html` e `WebTop.dc.html` × `components/shell/`

| Canvas | App hoje | Causa |
|---|---|---|
| Ícone antes de cada item do menu. | Só texto. | (b) (`PrimaryNav.tsx:63-83`) |
| h1 da tela no topo, com o selo do modo ao lado. | O h1 fica dentro de cada tela. | (b). Contraria a BR5.1 da U1 do restyle-v2. |
| Marca "MemeTrade". | "MemeTrade Analytics". | (a) (`TopBar.test.tsx`). A prancheta do login também usa "MemeTrade Analytics". |
| "Carteira do bot" sempre no menu. | Só aparece com o REAL ligado no servidor. | (a). É regra do produto. |
| Selo "REAL" alinhado à direita do item. | "◆ REAL" logo depois do texto. | O símbolo é (a). A posição é (b). |
| Sem rodapé nas telas logadas. | Rodapé com Termos, Privacidade e a versão aceita. | (a) (`e2e/legal-documents`) |

## 3. Painel: `Main.dc.html` × `features/dashboard/`

| Canvas | App hoje | Causa |
|---|---|---|
| Aviso "Fonte simulada ativa. Os dados de mercado não são reais." | Só "✓ Dados: OK hh:mm". | (b). O texto já existe no catálogo. |
| Cartão "Do scanner" com 4 tokens. | Não existe. | (b) |
| Dois cartões, "Simulado · PAPER" e "Real · carteira do bot", com valor grande, P&L do período e bots ativos. | Um cartão "Resultados por modo · desde o início". | (a). "P&L do período" é (c). |
| "Seus bots": tabela e link "Novo bot". | Cartão "Bots PAPER" com contagem e links. | (a) (`u9-dashboard`) |
| Gráfico P&L PAPER aberto em 7D. | Abre em 1D. | (a). É a fatia do canvas-charts. |

## 4. Scanner: `Scanner.dc.html` × `features/scanner/`

| Canvas | App hoje | Causa |
|---|---|---|
| Colunas: Token / Preço / 24h / Tendência / Volume 24h / Liquidez / Cobertura. | Colunas: Token / Price / 24h / Liquidity / Volume 24h / Holders / Idade / Cobertura / Risco / Tendência. | (a) |
| "desconhecido". | "unknown". | (a) |
| Filtros: busca, liquidez mínima, ordenar e "Aplicar". | Oito campos e "Aplicar filtros". | A busca é (c). O resto é (a). |
| h2 "Tokens", região "Tabela de tokens" e nota de rodapé sobre "desconhecido". | Sem h2, região "Lista de tokens" e sem nota. | (a)/(b) |
| Detalhe fixo, com 5m/1h/4h/1D e "Criar bot PAPER com este token". | "Avaliação de X" abre ao clicar, com 1h/4h/1D. | O 5m é (a), uma decisão do canvas-charts. O botão é (c). |

## 5. Bots: `WebBots.dc.html` × `features/bots/BotList.tsx`

| Canvas | App hoje | Causa |
|---|---|---|
| Título "Bots PAPER". | h1 "Meus bots". | (a) |
| Colunas: Nome / Estado / Seleção / P&L / Ações. | Colunas: Nome / Modo / Estado / P&L / Ações, mais o filtro por modo. | (a). A coluna "Seleção" é (b). |

## Resumo

- Cerca de 17 diferenças (a), 9 (b) e 4 (c).
- As outras telas `Web*`, as do REAL e as do `apps/admin` ainda não foram comparadas; o intent novo cobre todas.
