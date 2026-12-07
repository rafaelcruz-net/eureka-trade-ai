# Functional Design (U2 `u2-web-paper-screens`) — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U2), `unit-of-work-story-map.md` (US2.1 a US2.3, US5.1, US5.2), `inception/user-stories/stories.md`, `inception/refined-mockups/mockups.md` (W4 a W14), `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md`, o `team.md` ("Troca de visual nos apps web: o que não muda") e o código de hoje do `apps/web` (`features/bots`, `features/pnl`, `features/account`, `features/reacceptance`, `features/legal`).

A U2 é uma troca de visual: o comportamento, os textos e os `data-testid` das telas continuam os de hoje. Quase tudo já foi decidido na Inception e na U1. Estas perguntas fecham dois pontos que a leitura do código abriu.

## Q1. [Escopo] Como fica o detalhe do bot (W7), se as abas esconderiam o que os specs leem?

O AC2.1.3 e a maquete W7 pedem o detalhe do bot em abas (Resumo, Ordens, Posições, Filtros em uso) com o `Tabs` do Radix. Hoje o detalhe mostra tudo numa página só: cabeçalho e controles, filtros em uso (`BotFilterPanel`), tokens do último ciclo (`LastCycleTokens`), P&L do bot (`PnlModeBlock`, `BotPnlLines`), limites, uso do dia, operações, recusas e decisões. Os specs de hoje (`zz-discovery-paper`, `zz-bot-deletion`, `zz-paper-real-unico`, `zz-real-close-delete`, `u5-bots-decision`) abrem o detalhe e leem direto `bot-last-cycle*`, `bot-filter-default-*`, `bot-lines*`, `bot-state` e `bot-edit-selection`, sem clicar em aba nenhuma. Com abas, o conteúdo das abas fechadas fica escondido e esses specs falhariam, o que o `team.md` proíbe (os specs não mudam).

A. Sem abas que escondam conteúdo: o detalhe continua numa página só, com cada parte num `Card` e títulos h2, e, abaixo do cabeçalho, uma barra de atalhos com links para as partes (Resumo, Filtros e último ciclo, Resultado, Limites e uso, Atividade), que leva o foco ao título da parte. O AC2.1.3 fica registrado como ajustado por esta decisão (atalhos no lugar das abas), e o `@radix-ui/react-tabs` não entra na lista fechada de dependências (Recommended)
B. Abas do Radix, com a aba Resumo trazendo tudo o que os specs leem e as outras abas só com o resto; a divisão das abas não segue a maquete
C. Abas do Radix como na maquete, mudando os specs para clicar nas abas (exige uma decisão registrada do responsável, porque o `team.md` mantém os specs sem mudança)
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] O que acontece com o `legacy.css` nesta Unit?

As telas da U2 deixam de usar as classes antigas (`notice`, `secondary`, `bot-cards`, `table-scroll` e outras) e passam às classes do Tailwind e aos componentes de `src/components/ui`. As telas do REAL (U3) ainda usam parte dessas classes.

A. Ao fim da U2, saem do `legacy.css` só os blocos que nenhum arquivo de `src` usa mais, conferido por busca no código; o resto sai na U3, como já decidido. O resumo da Unit lista os blocos removidos (Recommended)
B. O `legacy.css` fica intacto até a U3
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
