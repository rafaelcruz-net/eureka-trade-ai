# Desenho funcional — U4 `u4-admin` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U4) e `unit-of-work-story-map.md` (US4.1 a US4.3), `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md` (ThemeTokens, ThemeRuntime, UiKit, AdminShell, AdminScreens), `inception/contract-design/contract-summary.md` (C1 a C3), `inception/refined-mockups/mockups.md` (seções 1, 2, 5 e 6), as pranchetas `Admin*` e `Estilo.dc.html`, as respostas da U1 (Q2: o sentido de cada variante do selo), da U2 (Q1: estado em andamento é atenção) e da U3, e o código de hoje do `apps/admin`.

Já decidido e não perguntado de novo:
- o sentido de cada variante do selo, da U1 (Q2): Modo PAPER só para o modo simulado, Modo REAL só para o REAL, e neutro também para o dado `unknown`; e, da U2 (Q1), estado em andamento é atenção;
- a cor grafite entra no `theme.css` do admin só nas linhas marcadas `admin_*` do contrato C1 (`--primary` e `--ring` em #0B0D12 no claro e #F2F3F5 no escuro; `--muted` em #24262C no escuro). O teste de paridade passa a aceitar só essas linhas como diferença (`team.md`, "Paridade do tema e do kit entre os apps");
- os símbolos que testes leem hoje ficam no texto, com `aria-hidden` e o visual novo, e o caso vai para a lista do fundador (`team.md`, "Selo de seis variantes"): "◆ REAL" no `RealLabel`, "🛑" no aviso do kill switch e "⊘" da conta anonimizada;
- o elemento com `data-state="known|unknown"` do estado do sistema continua um elemento próprio, sem componente do Radix (AC4.2.3);
- a sobreposição dos diálogos passa de `bg-black/60` para a cor do tema, como no web (FR1.3);
- o kill switch ganha o selo de destaque de 16 px (`mockups.md`, seção 3);
- os estados carregando, vazio, erro, não encontrado e `unknown` seguem o guia de estilo, com o texto e os `data-testid` de hoje (`mockups.md`, seção 5);
- A16 e A17 usam o leiaute de documento, sem o menu da moldura (AC4.3.2);
- os textos legais não mudam (AC4.3.2), e a CSP do admin não fica mais frouxa do que hoje (AC4.1.4).

## Q1. [Produto] Qual variante do selo cada estado do admin usa?

Hoje, no admin, só o "◆ REAL" é selo; os demais estados são texto. As pranchetas pintam alguns estados no par Modo PAPER (azul) fora do modo simulado: o convite pendente, o pedido LGPD em andamento e a divergência compensada. Isso contraria o sentido único de cada cor decidido na U1. As pranchetas também deixam de mostrar estados que a API devolve: o kill switch acionado, o pedido recusado, a liberação REAL bloqueada ou revogada, a fonte de dados pendente ou com falha, a meta sem limite definido ou ainda no prazo.

A. Pelo sentido da U1 e da U2, com a cor da prancheta onde ela não contraria esse sentido:
- Convite: Pendente → `warning`; Usado → `success`; Expirado → `neutral`; Revogado → `neutral`.
- Pedido LGPD: Recebido → `neutral`; Aguardando verificação → `warning`; Em andamento → `warning`; Concluído → `success`; Recusado → `error`.
- Prazo: Vencido → `error`; Vence em N dias → `warning`.
- Kill switch, PAPER e REAL, também no estado do sistema: Desligado → `success`; Acionado ou Ligado → `error`. Ambos no selo de destaque.
- Liberação REAL: Ativa → `success`; Em quarentena → `warning`; Sem liberação → `neutral`; Bloqueada ou Revogada → `error`.
- Divergência: Aberta → `error`; Compensada → `neutral`; Resolvida → `success`.
- Fonte de dados: OK → `success`; Degradada ou Pendente → `warning`; Com falha → `error`.
- Meta: Atingida → `success`; Não atingida → `error`; Sem dados, Sem limite definido ou Ainda no prazo → `neutral`.
- Estado fora do mapa → `neutral`.

O texto, o símbolo e os `data-testid` de hoje ficam (Recomendada: segue a prancheta onde ela não contraria o sentido de cada cor; fora disso, segue o sentido da U1 e da U2).

B. A cor das pranchetas ao pé da letra, inclusive o par Modo PAPER no convite pendente, no pedido em andamento e na divergência compensada; os estados que a prancheta não mostra, como em A.

X. Other (please specify)

[Answer]: A

## Q2. [Design] Onde fica o h1 de cada tela com o topo novo (`AdminTop`)?

A prancheta `AdminTop` põe o h1 da tela no topo, com o selo REAL, "Tema escuro", a identidade do administrador e "Sair". Ela tira do topo o "Administração" e o aviso de que o admin não mostra dados pessoais (`admin-no-personal-data`), que testes Jest e specs leem no `banner`. Hoje cada tela tem o próprio h1, ligado à seção por `aria-labelledby`. O h1 do detalhe do pedido recebe o foco, e o h1 do kill switch REAL contém o selo REAL. Specs leem esse h1.

A. O h1 fica em cada tela, como hoje. O topo ganha o visual da prancheta e o botão "Tema escuro", e mantém "Administração", o aviso de dados pessoais, o botão de menu abaixo de 1280 px, o aviso do kill switch e o rodapé. A diferença da prancheta vai para a lista do fundador (Recomendada: não muda texto nem estrutura que os testes leem, FR9 e NFR5)
B. Mover o h1 para o topo, como na prancheta, e ajustar os testes que leem o h1 dentro das telas
X. Other (please specify)

[Answer]: A

## Q3. [Design] O que fazer quando a prancheta muda texto ou estrutura que nenhum teste lê?

Além do visual, as pranchetas trazem mudanças de texto e de estrutura. Algumas delas os testes leem: "Vigente" no lugar de "Ativa", "Resolver" no lugar de "Compensar", "Compra" e "Confirmada" no lugar de `BUY` e `CONFIRMED`, e o motivo do `unknown` numa linha própria. Outras nenhum teste lê: a ordem das colunas das divergências, o feedback em cartões em vez de tabela, a seção "O que muda" do kill switch REAL e a nota de rodapé dos tokens.

A. Texto nunca muda, mesmo onde nenhum teste lê, porque a troca é só de visual (C-15). A estrutura segue a prancheta só onde nenhum teste nem spec a lê, sem tirar `data-testid`, papel ou rótulo. Tudo o que a prancheta muda e não entra vai para a lista do fundador (Recomendada: mantém NFR5 e FR9 e leva o máximo do visual da prancheta)
B. Manter a estrutura de hoje em todas as telas e aplicar só cores, fontes, raios e espaçamentos
X. Other (please specify)

[Answer]: A

## Q4. [Design] Onde fica o "Tema escuro" na tela de acesso restrito?

A entrada do admin (`AdminEntrar`) tem um cabeçalho com a marca "MemeTrade Admin" e o botão "Tema escuro" fora do cartão. O acesso restrito (403) não tem prancheta e hoje é só um cartão com "⛔ Acesso restrito", sem cabeçalho.

A. O mesmo cabeçalho da entrada (marca e "Tema escuro") acima do cartão central com o h1 de hoje (Recomendada: segue a seção 2 de `mockups.md` para as telas sem a moldura, e o botão fica em todas as telas do admin, FR2.1)
B. Sem botão na tela de acesso restrito; ela segue o tema guardado
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: os estados do admin viram selo pelo sentido da U1 e da U2, com a cor da prancheta onde ela não o contraria. O Modo PAPER sai do convite pendente (`warning`), do pedido em andamento (`warning`) e da divergência compensada (`neutral`). Os estados que a prancheta não mostra recebem a variante do mapa da Q1. Kill switch: Desligado `success` e Acionado ou Ligado `error`, no selo de destaque. Estado fora do mapa: `neutral`. Texto, símbolo e `data-testid` de hoje ficam.
- Q2: o h1 fica em cada tela. O topo ganha o visual de `AdminTop` e o "Tema escuro", e mantém "Administração", `admin-no-personal-data`, o menu abaixo de 1280 px, o aviso do kill switch e o rodapé. A diferença vai para a lista do fundador.
- Q3: nenhum texto muda. A estrutura segue a prancheta só onde nenhum teste nem spec a lê, sem tirar `data-testid`, papel ou rótulo. O que a prancheta muda e não entra vai para a lista do fundador.
- Q4: o acesso restrito ganha o cabeçalho da entrada (marca e "Tema escuro") acima do cartão central com o h1 de hoje.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
