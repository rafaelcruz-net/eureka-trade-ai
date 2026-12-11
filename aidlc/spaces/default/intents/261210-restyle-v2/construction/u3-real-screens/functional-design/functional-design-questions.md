# Desenho funcional — U3 `u3-real-screens` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U3) e `unit-of-work-story-map.md` (US3.1), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md` (WebRealScreens), `inception/contract-design/contract-summary.md`, `inception/refined-mockups/mockups.md` (seções 3 e 5), as pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens`, as respostas da U1 (Q2: o sentido de cada variante do selo) e da U2 (Q1: estado em andamento é atenção), o resumo da U1 (W2, "variação com seta e sinal") e o código de hoje (`features/real`, `app/real`).

Já decidido e não perguntado de novo:
- o sentido das variantes do selo, da U1 (Q2), e o selo REAL no par violeta, da U1;
- o `unknown` como selo Neutro, nunca zero (`mockups.md`, seção 5);
- os valores do REAL só pelo `money.ts`, em SOL, nunca somados com o PAPER (AC3.1.3);
- o saque disponível com o kill switch acionado ou o REAL desligado (AC3.1.4);
- os símbolos que testes Jest leem hoje (`◆ REAL` no `RealBadge`, `✔ Confirmada`, `⟳ Em conferência` e `✖ Falhou` no `OrderStateBadge`) ficam, com o visual novo, e o caso vai para a lista do fundador (`team.md`, "Selo de seis variantes");
- as abas Ordens e Condicionais de W20, que já existem (`OrdersTabs`, com `role="tablist"`);
- W17 (`/real/carteira`) continua só redirecionando para `/real` (AC3.1.2).

## Q1. [Produto] Qual variante do selo cada estado de uma ordem REAL usa?

Hoje o `OrderStateBadge` usa a variante `state` (sinônimo que sai nesta Unit) para todos os estados. A prancheta `WebRealOrdens` mostra quatro: Confirmada em verde, Em conferência em amarelo, Falhou em vermelho e Cancelada em cinza. Faltam os estados do caminho de envio: Proposta, Cotada, Assinada e Enviada.

A. Confirmada → `success`; Falhou → `error`; Em conferência → `warning`; Proposta, Cotada, Assinada e Enviada → `warning`; Cancelada e um estado fora do mapa → `neutral`. O selo mantém o símbolo, o texto, o valor reservado da ordem em conferência e o `data-testid` de hoje (Recomendada: segue a prancheta nos quatro estados que ela mostra e, nos demais, o sentido da U2, em que estado em andamento é atenção)
B. Proposta, Cotada, Assinada e Enviada → `neutral`, o resto como em A
X. Other (please specify)

[Answer]: A

## Q2. [Design] As setas ▲ e ▼ da prancheta entram nos valores do P&L REAL?

A prancheta `WebReal` mostra "Realizado ▼ −0,031200 SOL" e "Não realizado ▲ +0,012400 SOL". Hoje o `RealPnlCard` mostra o sinal e o valor do `money.ts`, sem seta, e os testes leem esse texto. A U1 não aplicou a mesma seta no painel (W2) pelo mesmo motivo e passou o caso adiante; o W2 fica em `features/pnl`, fora das pastas desta Unit.

A. Sem seta: os valores continuam com o sinal e o texto de hoje, só com a cor de alta e baixa do tema e a JetBrains Mono; a seta do REAL e a do W2 vão para a lista do fundador como um caso só (Recomendada: uma seta no texto muda o que testes e specs leem, e o W2 está fora das pastas da U3)
B. Pôr a seta como glifo escondido (`aria-hidden`) ao lado do valor e ajustar os testes que leem o texto
X. Other (please specify)

[Answer]: A

## Q3. [Design] Como fica o indicador de etapas da ativação (W16)?

A prancheta `WebRealAtivacao` mostra um trilho com "Termos do REAL", "2 · Consentimento" e "3 · Pronto". Hoje a tela mostra "Passo N de 3" e o título de cada etapa no h2 da própria etapa.

A. Fica o texto "Passo N de 3" de hoje, no estilo do canvas, e cada etapa vira um cartão com o h2 de hoje; o trilho com os nomes das etapas não entra, porque repetiria os títulos que os testes procuram por texto (Recomendada: não muda texto nem estrutura lidos pelos testes)
B. Pôr o trilho da prancheta acima do cartão, com os nomes das etapas
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: o estado da ordem REAL vira selo pela prancheta: Confirmada → `success`, Falhou → `error`, Em conferência → `warning`; Proposta, Cotada, Assinada e Enviada → `warning` (em andamento); Cancelada e estado desconhecido → `neutral`; símbolo, texto, valor reservado e `data-testid` de hoje ficam.
- Q2: sem seta nos valores do P&L REAL; sinal e texto de hoje, com a cor de alta e baixa do tema e a JetBrains Mono; a seta do REAL e a do W2 vão juntas para a lista do fundador.
- Q3: na ativação fica "Passo N de 3" de hoje, cada etapa num cartão com o h2 de hoje, sem o trilho com os nomes das etapas.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
