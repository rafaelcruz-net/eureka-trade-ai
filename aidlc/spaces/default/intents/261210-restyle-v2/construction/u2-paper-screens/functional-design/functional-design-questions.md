# Desenho funcional — U2 `u2-paper-screens` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U2) e `unit-of-work-story-map.md` (US2.1 a US2.3), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md` (WebPaperScreens), `inception/contract-design/contract-summary.md` (C1 a C3), `inception/refined-mockups/mockups.md` (seções 3, 5 e 6), as pranchetas `WebBots`, `WebBot`, `WebBotNovo`, `WebPnl`, `WebConta`, `WebConvite`, `WebNovoAceite` e `WebTermos`, as respostas da U1 (`construction/u1-theme-base/functional-design/functional-design-questions.md`, Q2: o sentido de cada variante do selo) e o código de hoje (`features/bots`, `features/pnl`, `features/account`, `features/legal`, `features/reacceptance`).

Já decidido e não perguntado de novo:
- o sentido das variantes do selo, da U1 (Q2);
- o `unknown` como selo Neutro, nunca zero (`mockups.md`, seção 5);
- o assistente W6 pela base de `WebBotNovo` e W11 e W14 no leiaute da tela irmã (seção 6);
- o índice "Nesta página" dos termos, que já existe.

## Q1. [Produto] Qual variante do selo cada estado do bot usa, e onde fica o selo?

Hoje a lista (W4) e o detalhe (W7) mostram o estado do bot como texto simples (`bots-state-<id>`, por exemplo "Ativo"). O critério dos estados do bot (AC2.1.3) pede o selo com o texto de hoje. A U1 deu o sentido geral; faltam três estados que ela não nomeou: "Pronto para iniciar", "Encerramento pendente" e "Encerrado".

A. Rascunho e Pronto para iniciar → `neutral`; Ativo → `success`; Pausado e Encerramento pendente → `warning`; Encerrado e Excluído → `neutral`. O selo envolve o texto de hoje e leva o mesmo `data-testid`, sem mudar `data-status` nem `data-deleted` (Recomendada: segue o sentido da U1, em que estado em andamento é atenção e estado parado sem urgência é neutro, e os specs continuam lendo o mesmo texto pelo mesmo `data-testid`)
B. Encerramento pendente e Encerrado → `error`, o resto como em A
C. Manter o estado como texto simples, sem selo
X. Other (please specify)

[Answer]: A

## Q2. [Produto] O que fazer com o que a prancheta mostra e a tela de hoje não tem?

A prancheta `WebPnl` traz a caixa "Comparar com o período anterior", o cartão "Ordens PAPER" com a contagem de ordens e o período "Tudo"; a tela de hoje não tem a caixa, a API de hoje não entrega a contagem e o período se chama "Desde o início". Esta reestilização não cria rota, contrato nem regra nova (C-15).

A. Fica de fora o que pede dado ou função que a tela de hoje não tem (a caixa de comparação e o cartão "Ordens PAPER"), e esses itens vão para a lista de um intent futuro no resumo da Unit; textos e rótulos que os specs leem continuam os de hoje ("Desde o início", não "Tudo"); os cartões de resumo da prancheta entram só com os valores que a tela já mostra (Recomendada: segue a regra de não mudar comportamento nem texto lido pelos specs)
B. Criar a caixa de comparação e a contagem de ordens neste intent
X. Other (please specify)

[Answer]: A

## Q3. [Design] Como fica o resultado (W8), se a prancheta `WebPnl` mostra só o simulado?

Hoje a tela de resultado mostra o bloco Simulado (US$) e o bloco Real (SOL). A prancheta tem só o P&L PAPER. Os blocos continuam separados, sem total geral (AC2.2.2).

A. Cada bloco vira o próprio cartão no estilo da prancheta: o Simulado segue `WebPnl`, com o selo `paper` e o aviso "Simulado: não é dinheiro real."; o Real usa o mesmo cartão com o selo REAL e os valores em SOL pelo `money.ts`; os dois ficam um abaixo do outro, sem nenhuma soma (Recomendada: mesma estrutura e ordem de hoje, só o visual muda)
B. Separar o resultado em duas abas, Simulado e Real
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: o estado do bot vira selo com o texto de hoje e o mesmo `data-testid`: Rascunho e Pronto para iniciar → `neutral`; Ativo → `success`; Pausado e Encerramento pendente → `warning`; Encerrado e Excluído → `neutral`; `data-status` e `data-deleted` não mudam.
- Q2: fica de fora o que pede dado ou função nova (a caixa "Comparar com o período anterior" e o cartão "Ordens PAPER"), listado para um intent futuro; os rótulos lidos pelos specs ficam os de hoje ("Desde o início"); os cartões de resumo só com os valores que a tela já mostra.
- Q3: no resultado, o Simulado e o Real viram cartões separados, um abaixo do outro, no estilo de `WebPnl`, cada um com o próprio selo e a própria unidade (US$ e SOL pelo `money.ts`), sem nenhuma soma.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
