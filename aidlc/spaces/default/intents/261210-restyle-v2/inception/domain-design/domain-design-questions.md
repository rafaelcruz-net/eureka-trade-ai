# Desenho do domínio — Perguntas

Base: `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md`, `inception/refined-mockups/interaction-spec.md` e `design-system-mapping.md`, `inception/practices-discovery/team-practices.md` e a base de conhecimento do código (`architecture.md`, `component-inventory.md`).

A mudança fica toda nos dois apps Next.js; a API, o worker, o TxSigner e o banco não mudam. As práticas já fixam que o kit e o tema são copiados iguais nos dois apps, sem pacote compartilhado, e que a lógica do tema fica na moldura ou em `lib/theme`. Estas perguntas tratam só das fronteiras que ainda têm mais de uma opção.

## Q1. [Fronteira] Os gráficos do canvas (B5) ficam num bloco próprio ou dentro das telas do painel e do scanner?

A. Num bloco próprio (`CanvasCharts`), que as telas usam só onde a API de hoje entrega a série; se um gráfico não entra, o bloco simplesmente não é usado naquela tela (Recomendada: o B5 é condicional e pode sair inteiro sem mexer nas telas; isola o cuidado com `unknown` e com o estilo sem `style=`)
B. Dentro dos componentes das telas do painel e do scanner
X. Other (please specify)

[Answer]: A

## Q2. [Fronteira] Como agrupar as telas?

A. Por app e por área: telas do PAPER e telas do REAL no `apps/web`, e telas do `apps/admin`, cada grupo usando a moldura e o kit do próprio app (Recomendada: casa com as partes B2, B3 e B4 do backlog e com a fronteira do ESLint nas pastas do REAL)
B. Um bloco só por app
X. Other (please specify)

[Answer]: A

## Q3. [Dono] Quem é dono da escolha do tema guardada no navegador?

A. Um bloco de tema (`ThemeRuntime`, em `lib/theme`) é o único que lê e grava a escolha; o botão "Tema escuro" da moldura e o script do `<head>` só chamam esse bloco (Recomendada: um só lugar conhece a chave e os valores aceitos; o ESLint já proíbe `localStorage` nas pastas do REAL)
B. O botão grava e o script lê, cada um com o próprio código
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: os gráficos do canvas ficam num bloco próprio (`CanvasCharts`), usado só onde a API de hoje entrega a série.
- Q2: as telas se agrupam por app e por área: PAPER e REAL no `apps/web`, e as telas do `apps/admin`.
- Q3: um bloco de tema (`ThemeRuntime`, em `lib/theme`) é o único dono da escolha guardada; o botão e o script só o chamam.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
