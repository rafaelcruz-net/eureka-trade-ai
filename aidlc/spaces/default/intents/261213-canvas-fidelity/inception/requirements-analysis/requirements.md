# Requisitos — Fidelidade ao canvas

Base:
- a descrição inicial do intent [desc] e o escopo `mvp` [scope];
- as respostas Q1 a Q5 desta pasta, todas com A, e o resumo confirmado em 2026-12-13, com os achados da revisão 1 aplicados [Q1] [Q5];
- as etapas anteriores deste intent: `ideation/intent-capture/intent-statement.md` (citada como "Qn da captura"), `ideation/feasibility/feasibility-assessment.md` (com a lista fechada de 20 desvios do fundador), `constraint-register.md` (C-01 a C-24), `raid-log.md` (R, I e D) e `investigation-notes.md` ("Qn da viabilidade"), `ideation/scope-definition/scope-document.md` e `intent-backlog.md` (B1 a B5; "Qn do escopo"), `ideation/rough-mockups/wireframes.md` e `user-flow.md` ("Qn dos esboços"), `inception/practices-discovery/team-practices.md` ("Qn das práticas") e `inception/reverse-engineering/developer-scan.md`;
- as respostas Q1 a Q5 de `requirements-analysis-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado [Q1] [Q2] [Q3] [Q4] [Q5];
- a base de conhecimento do código (`aidlc/spaces/default/codekb/eureka-trader-ai/`, seções de 2026-12-13) e o canvas em `docs/design/reestilizacao-v2/canvas/*.dc.html`, no commit de partida `0367a99`.

Os IDs `FR` e `NFR` abaixo são chaves permanentes de rastreabilidade.

## Análise do objetivo

O fundador quer que os dois apps fiquem exatamente iguais ao protótipo do canvas da reestilização v2 antes da publicação na AWS e dos convites: fontes, textos, links, layouts e a tela de login com o painel de apresentação, inclusive nos textos que os specs e os testes Jest leem, que mudam junto com os testes [desc]. Das funções que o protótipo mostra e o produto não tem, entram a busca de token e o botão "Criar bot PAPER com este token"; o intervalo de 5 min e a frase "Ao entrar, você aceita…" ficam fora (Q3 e Q7 da captura) [desc].

| Aspecto | Avaliação |
|---|---|
| Tipo | melhoria de interface em código existente (brownfield), com uma mudança pequena no servidor: a busca de token na lista do scanner (Q1 da viabilidade) |
| Alcance | `apps/web` (21 pranchetas) e `apps/admin` (20 pranchetas); no servidor, só a rota `GET /api/v1/scanner/tokens` ganha um parâmetro; sem tabela, migração, worker, TxSigner nem AWS (C-08 a C-10, C-20) |
| Clareza | alta: canvas, comparação de 2026-12-13, lista fechada de desvios e as respostas desta pasta |
| Complexidade | padrão: risco de volume (41 pranchetas, 9 a 11 specs e 25 a 35 arquivos Jest com ajuste; R-04) e um risco de servidor concentrado na busca (R-01, R-06) |
| Profundidade | Standard [scope] |

Quem usa: os convidados do beta, no `apps/web`, e o fundador, no `apps/admin` (`intent-statement.md`).

## Requisitos funcionais

### Régua comum a todas as partes

- **FR1** — Cada tela dos dois apps fica igual à sua prancheta do canvas; uma diferença só fica se estiver na lista fechada de 20 desvios do fundador (`feasibility-assessment.md`, "Lista de desvios do fundador"; C-14, C-15; Q2 e Q8 da captura) [desc].
  - **FR1.1** — A comparação lado a lado de cada prancheta usa a captura de 1280 px de cada tema e confere cinco itens: (1) textos, rótulos, links e títulos iguais letra por letra; (2) os mesmos elementos, na mesma ordem e hierarquia (h1, h2, regiões, colunas e botões); (3) cada cor vindo do mesmo papel do tema que a prancheta usa, sem cor solta; (4) a mesma família, peso e tamanho de fonte; (5) espaçamentos, larguras e alturas dentro de ±4 px do canvas [Q1].
  - **FR1.2** — Os dados de exemplo e os marcadores entre colchetes do canvas não contam no item (1) e nunca entram como texto real (C-12) [Q1].
  - **FR1.3** — Em 360 px, que não tem prancheta, conferem-se só os itens (1), (2) e (3) e a ausência de rolagem lateral [Q1].
  - **FR1.4** — Cada item reprovado vira uma linha da lista de diferenças da parte. *Dado* uma parte pronta para fechar, *quando* a comparação das suas pranchetas termina, *então* a lista está vazia ou só tem desvios da lista do fundador; senão a parte não fecha [Q1] (Q2 e Q4 do escopo).
  - **FR1.5** — Uma diferença nova, fora da lista, volta ao fundador como pergunta antes do código e só fica com a decisão dele, que entra na lista (R-05; Q3 e Q4 do escopo).
  - **FR1.6** — Os desvios conferidos por parte são os do `scope-document.md`: B1 nº 1, 2, 7 e 8; B2 nº 3, 6, 9 e 10; B3 nº 4, 5, 7, 11, 12, 13, 14, 19 e 20; B4 nenhum; B5 nº 15, 16, 17 e 18 (Q3 do escopo).

- **FR2** — As telas e os estados que o canvas não desenha (carregando, vazio, erro, não encontrado, aviso e, em 360 px, o menu em painel e o aviso "feita para computador") mantêm os textos e a estrutura de hoje com os cartões, as tabelas e os avisos do guia de estilo `Estilo.dc.html`, nos dois temas; nenhum estado novo é inventado, exceto os dois estados da busca do FR8 (Q3 dos esboços; `wireframes.md`, "Estados sem esboço").

### B1 — Base comum (o esqueleto)

- **FR3** — Tipografia do canvas nos dois apps (C-05; Q6 da viabilidade).
  - **FR3.1** — Todo h1 usa peso 700 e espaçamento −0,02em, e o texto-base é de 15 px, no `apps/web` e no `apps/admin`.
  - **FR3.2** — A JetBrains Mono 500 entra como arquivo WOFF2 em `src/app/fonts/` de cada app, carregado por `next/font/local`, com a licença `OFL.txt`; não é pacote. A lista fechada do `font-guard.test.ts` e os pesos esperados pelo `layout.test.tsx` mudam junto (`team-practices.md`, "Fontes nos testes").

- **FR4** — Moldura das telas com sessão do `apps/web` como em `WebNav.dc.html` e `WebTop.dc.html` (Q5 da captura; `wireframes.md`).
  - **FR4.1** — *Dado* uma tela com sessão, *quando* ela abre, *então* o h1 da tela aparece no topo (`header`), com o selo do modo ao lado, e não mais dentro do conteúdo; cada tela tem um único h1.
  - **FR4.2** — Cada item do menu leva um ícone do `lucide-react` antes do texto, com `aria-hidden`.
  - **FR4.3** — A marca do menu é "MemeTrade".
  - **FR4.4** — *Dado* o REAL ligado no servidor, *quando* o menu aparece, *então* ele mostra "Carteira do bot" com o selo "REAL" alinhado à direita do item. *Dado* o REAL desligado (o padrão), *quando* o menu aparece, *então* nem o item "Carteira do bot" nem o selo "REAL" aparecem, como hoje em `PrimaryNav.tsx` (desvio nº 1).
  - **FR4.5** — O rodapé legal (Termos de uso, Política de privacidade e a versão aceita, com a marca "MemeTrade Analytics" da prancheta `WebTermos.dc.html`) fica no fim do conteúdo das telas logadas, dentro de `<footer>` (desvio nº 2; Q4 dos esboços).
  - **FR4.6** — O selo do modo ao lado do h1 segue a regra de hoje (`TopBar.tsx`), com o visual do canvas: sem carteira do bot ativa (e sempre com o REAL desligado), mostra o modo PAPER com o texto de hoje ("MODO PAPER (simulado)"); com uma carteira do bot ativa, mostra "PAPER" ao lado do selo "REAL".

- **FR5** — O texto da tela para o dado de mercado ausente é "desconhecido", no selo neutro, nos dois apps. O código mantém o tipo `unknown` explícito, e o dado ausente nunca vira zero (C-04; Q5 da captura) [desc].

- **FR6** — Login do `apps/web` como em `Entrar.dc.html` (Q7 da captura; C-23) [desc].
  - **FR6.1** — A tela mostra o painel de apresentação "Sobre o MemeTrade", com as frases e as pílulas da prancheta, e a marca "MemeTrade" (desvio nº 7).
  - **FR6.2** — *Dado* a tela de entrada, *quando* a pessoa ativa o link "Termos de uso" ou "Política de privacidade", *então* abre a página pública correspondente, sem sessão.
  - **FR6.3** — A frase "Ao entrar, você aceita…" não aparece; o aceite explícito continua no convite e no novo aceite (desvio nº 8).
  - **FR6.4** — "Conectar Phantom" fica sempre visível, como na prancheta.

### B2 — Scanner e painel, com a busca e o botão

- **FR7** — Busca de token no servidor, como parâmetro novo da rota existente `GET /api/v1/scanner/tokens` (C-08; Q1 da viabilidade).
  - **FR7.1** — O parâmetro se chama `search`. Ele entra na lista fechada de parâmetros aceitos, no `openapi-guest.yaml` e nos tipos do `apps/web` gerados de novo (`check:api`); a rota não é nova e o tenant vem do contexto de autenticação.
  - **FR7.2** — Quando `search` está presente, o termo é aparado nas pontas e, depois disso, tem de 1 a 44 caracteres, só letras e dígitos ASCII e os sinais `$`, `.`, `_` e `-` [Q2].
  - **FR7.3** — O termo casa com o começo do símbolo sem diferenciar maiúsculas e minúsculas. *Dado* um token com símbolo `BONK`, *quando* a busca é `bo`, *então* o token aparece; *quando* a busca é `onk`, *então* ele não aparece [Q2].
  - **FR7.4** — Quando o termo tem de 32 a 44 caracteres e todos são Base58, ele casa também com o mint exato, diferenciando maiúsculas. *Dado* um mint conhecido, *quando* a busca é o mint inteiro, *então* o token aparece; *quando* a busca é o mesmo mint com uma letra trocada de caixa, *então* ele não aparece pelo mint [Q2].
  - **FR7.5** — A busca se soma aos demais filtros (todos valem juntos), fica no endereço da página como os filtros e entra na chave do cursor (`filtersDigest`), para a página seguinte não misturar buscas [Q2].
  - **FR7.6** — Um token com símbolo `unknown` nunca casa pelo símbolo, e casar com a busca não faz de nenhum token com campo `unknown` um achado (R-06) [Q2].
  - **FR7.7** — No app, o campo "Buscar token" vazio ou só com espaços significa "sem busca": *dado* esse campo, *quando* a pessoa aplica, *então* o app não envia o parâmetro `search` e mostra a lista sem busca. *Dado* um termo que, aparado, passa de 44 caracteres ou tem caractere fora do formato do FR7.2, *quando* a pessoa aplica, *então* o app mostra o erro junto do campo, com texto do catálogo, e não envia o pedido; se a API receber esse termo, vale o FR7.8 [Q2].
  - **FR7.8** — Sem o parâmetro `search`, a API responde a lista sem busca, como hoje. *Dado* `search` presente mas vazio depois de aparar (por exemplo, `search=` ou só espaços), longo demais ou com caractere fora do formato do FR7.2, *quando* a API recebe o pedido, *então* responde 400 no formato `ProblemDetail` de hoje [Q2].
  - **FR7.9** — Os sinais `$`, `.`, `_` e `-` casam como caracteres literais, nunca como curinga nem como expressão regular; a consulta escapa o termo, e um `$` no começo do termo só casa com um símbolo que comece por `$`. *Dado* os símbolos `A_B` e `AXB`, *quando* a busca é `a_`, *então* só `A_B` aparece; *dado* os símbolos `W.IF` e `WXIF`, *quando* a busca é `w.`, *então* só `W.IF` aparece [Q2].

- **FR8** — A busca na tela do scanner (Q3 dos esboços; `user-flow.md`).
  - **FR8.1** — A busca roda ao clicar em "Aplicar" ou ao apertar Enter, nunca enquanto a pessoa digita; cada envio faz uma só leitura da lista.
  - **FR8.2** — Durante a carga, a tabela fica no lugar com "Carregando a lista…", anunciado por `aria-live="polite"`, e o detalhe mostra o último token escolhido.
  - **FR8.3** — *Dado* uma busca sem resultado, *quando* a resposta chega, *então* a região da tabela mostra "Nenhum token encontrado para "<termo>"." e o botão "Limpar busca", e o detalhe mostra "Escolha um token na lista."; *quando* a pessoa ativa "Limpar busca", *então* o campo fica vazio, a lista volta sem busca (sem o parâmetro `search`, pelo FR7.7) e o foco volta ao campo "Buscar token".

- **FR9** — Botão "Criar bot PAPER com este token" no detalhe do token, só no app, sem mudar o servidor (C-09; Q3 da captura) [desc].
  - **FR9.1** — O botão é um link para o assistente com `?chain=&mint=`; o assistente abre na etapa 1 com Simulado e "Escolher tokens" marcados e, com o REAL desligado, o modo Real indisponível, como hoje (decisão do fundador de 2026-12-13; Q5 dos esboços).
  - **FR9.2** — *Dado* uma pessoa com um rascunho por terminar ou com o assistente aberto em outra aba, *quando* ela ativa o botão, *então* abre um assistente novo, e os rascunhos que já existem não mudam [Q3].
  - **FR9.3** — *Dado* o assistente aberto pelo botão, *quando* a pessoa sai da etapa 1 sem clicar em "Criar rascunho", *então* nenhum bot é criado [Q3].
  - **FR9.4** — Depois de "Criar rascunho", a etapa 2 traz o token escolhido uma vez só na seleção, sem repetir um mint que já esteja nela [Q3].
  - **FR9.5** — O botão aparece para qualquer token mostrado no detalhe, inclusive com campos "desconhecido"; ele não classifica o token, e a etapa 2 mostra "desconhecido" onde faltar dado [Q3].

- **FR10** — Scanner no layout de `Scanner.dc.html` e `ScannerEscuro.dc.html` (Q5 da captura; Q2 dos esboços).
  - **FR10.1** — A tabela, na região "Tabela de tokens" sob o h2 "Tokens", tem as 7 colunas Token, Preço, 24h, Tendência, Volume 24h, Liquidez e Cobertura, e a nota sobre "desconhecido".
  - **FR10.2** — À vista ficam "Buscar token", "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" e "Aplicar". "Mais filtros" é um botão nativo com `aria-expanded` que abre, no mesmo formulário, Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte e Ordem; o bloco começa fechado e abre sozinho quando um desses campos já tem valor (desvio nº 9).
  - **FR10.3** — "Ordenar por" mostra só as ordens que a API já tem: os cinco valores do parâmetro `sort` (`AGE`, `LIQUIDITY`, `VOLUME_24H`, `HOLDERS` e `RISK_SCORE`, do enum `MarketListingQuery.SortField`, lido pelo `ScannerQueryParser` e publicado no `openapi-guest.yaml`), com os rótulos do catálogo; "Variação 24h" não entra (desvio nº 10; C-10).
  - **FR10.4** — O detalhe fixo (`aside`) mostra Liquidez, Volume 24h, Holders, Idade e Risco e o seletor do gráfico com 1h, 4h e 1D, sem 5 min (desvios nº 6 e nº 9).

- **FR11** — Painel no layout de `Main.dc.html` e `PainelEscuro.dc.html` (Q4 da captura).
  - **FR11.1** — Com a fonte simulada, aparece o aviso "Fonte simulada ativa. Os dados de mercado não são reais.".
  - **FR11.2** — Os cartões "Simulado · PAPER" e "Real · carteira do bot" mostram o resultado "desde o início", cada um só com o próprio modo, sem soma (desvio nº 3; C-11).
  - **FR11.3** — O painel tem o cartão "Do scanner", "Seus bots" com o link "Novo bot" e o gráfico do P&L PAPER, que abre em 7D.

### B3 — O resto do PAPER

- **FR12** — Lista de bots no layout de `WebBots.dc.html`, com o título "Bots PAPER", "Filtrar por estado" e "Criar bot", mantendo PAPER e REAL, o filtro e a coluna Modo, e com a coluna nova "Seleção" (desvio nº 4; Q4 da captura).
- **FR13** — Assistente de bot com as etapas 1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites e 5 Revisão e os textos de `WebBotNovo.dc.html` ("Meus filtros", "Criar rascunho") (Q5 da viabilidade; C-09).
  - **FR13.1** — A etapa 1 mantém a escolha entre Simulado e Real e a estratégia modelo, com o visual do canvas (desvios nº 19 e nº 20).
  - **FR13.2** — "Como o bot escolhe os tokens" fica na etapa 1, sem mudar o servidor. Até o rascunho existir, a escolha fica só no estado em memória da tela da etapa 1, como o modo, a estratégia e o nome ficam hoje em `BotCreate.tsx`, sem armazenamento no navegador. *Dado* a etapa 1 sem "Criar rascunho", *quando* a pessoa recarrega a página ou sai dela, *então* nenhum rascunho é criado e a escolha volta ao padrão de hoje: "Escolher tokens" quando o endereço traz o token do scanner (`?chain=&mint=`, que segue no endereço) e "Descoberta automática" nos demais casos. Depois de "Criar rascunho", a escolha chega ao assistente junto com o rascunho e é gravada no servidor com a seleção de tokens, como hoje. O "Nome do bot" aceita de 1 a 60 caracteres, como hoje.
- **FR14** — Detalhe do bot no layout de `WebBot.dc.html`, com "Tokens do último ciclo" sem a coluna "Decisão" (desvio nº 12).
- **FR15** — P&L no layout de `WebPnl.dc.html`, com o h1 "P&L PAPER" e os dois blocos PAPER e REAL, cada um com h2 e selo próprios, sem soma (desvio nº 5; C-11).
- **FR16** — Conta no layout de `WebConta.dc.html`, com "Seus dados" e "Pedidos sobre os seus dados (LGPD)", sem "Conta criada em" e sem "Modo REAL: indisponível no beta" (desvio nº 11; C-10).
- **FR17** — Convite e novo aceite nos layouts de `WebConvite.dc.html` e `WebNovoAceite.dc.html`, com as duas caixas de aceite de hoje e o aceite explícito do aviso de risco; a marca é "MemeTrade" no convite e "MemeTrade Analytics" no novo aceite (desvios nº 7, 13 e 14; C-16, C-23).
- **FR18** — Termos de uso e Política de privacidade do web no layout de `WebTermos.dc.html`, com o índice "Nesta página", a linha de versão e a marca "MemeTrade Analytics" (decisão do fundador de 2026-12-13; `wireframes.md`).

### B4 — As 5 telas do REAL do web

- **FR19** — A visão geral do REAL, a ativação, depósito e saque, modo e ordens seguem os layouts de `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens`; os textos são os do catálogo de hoje (`features/real/messages.ts`), o REAL continua desligado por padrão e os valores continuam formatados só por `features/real/money.ts` (Q6 da viabilidade; A-03) [desc].

### B5 — O `apps/admin`

- **FR20** — Moldura do admin como em `AdminNav.dc.html`, `AdminTop.dc.html` e `AdminRealTabs.dc.html` (Q2 da captura).
  - **FR20.1** — O h1 da tela fica no topo; nas telas do REAL, o selo "REAL" aparece sem símbolo e as abas Usuários, Tokens bloqueados, Kill switch REAL, Divergências e Restauração seguem a prancheta.
  - **FR20.2** — A nota fixa "Sem acesso a ledger, operações ou carteira completa dos convidados…" fica junto do h1, ligada a ele por `aria-describedby` (desvio nº 17).
  - **FR20.3** — O rodapé legal fica no fim do conteúdo das telas do admin (desvio nº 18; C-24).
- **FR21** — A entrada do admin segue `AdminEntrar.dc.html`, com "Conectar Phantom" e "Conectar Solflare" sempre à vista.
- **FR22** — As telas do admin seguem as pranchetas `Admin*`: Estado (4 cartões e depois os grupos), Feedback (cartões), Pedidos (cabeçalho "Ações" visível), Pedido, Tokens bloqueados (a frase do efeito na tela), Kill switch REAL (linha de estado, "O que muda" e o motivo na tela) e Divergências (ordem das colunas e o botão "Compensar", por lançamento compensatório) (desvio nº 16; Q4 da viabilidade).
  - **FR22.1** — A liberação do REAL mostra "Vigente" no lugar de "Ativa".
  - **FR22.2** — O elemento do `SystemStatusPage` com `data-state="known|unknown"` continua fora de componente do Radix (`team-practices.md`, "Controles que os testes dirigem").
  - **FR22.3** — As oito telas do admin que o FR22 não detalha seguem as suas pranchetas pela régua do FR1, com os textos, a ordem, a hierarquia e o layout da prancheta e o comportamento de hoje: A02 Convites (`AdminConvites`), A04 Filtro padrão (`AdminFiltro`), A05 Metas do beta (`AdminMetas`), A06 Kill switch (`AdminKillSwitch`, o geral, distinto do Kill switch REAL), A08 Registrar pedido (`AdminPedidoNovo`), A10 REAL — Usuários (`AdminRealUsuarios`), A11 REAL — Detalhe do usuário (`AdminRealUsuario`) e A14 REAL — Restauração (`AdminRealRestauracao`). *Dado* o fim da B5, *quando* a comparação lado a lado de cada uma dessas oito pranchetas termina, *então* a lista de diferenças está vazia ou só tem desvios da lista do fundador (FR1.4) [Q1]. A mudança do filtro padrão continua auditada e só o papel ADMIN consegue fazê-la (`team.md`, testes obrigatórios por risco).
- **FR23** — Termos de uso e Política de privacidade do admin são páginas públicas, sem sessão, fora da moldura, com o cabeçalho "MemeTrade Admin" e as abas "Termos de uso" e "Política de privacidade" (desvio nº 15; C-24; decisão do fundador de 2026-12-13).

### Pranchetas e requisitos

As 41 pranchetas de `docs/design/reestilizacao-v2/canvas/canvas.json` (21 do `apps/web`, contando o guia de estilo, e 20 do `apps/admin`), cada uma com a sua parte e o FR que a cobre; todas passam pela régua do FR1 (`intent-backlog.md`) [Q1].

| Prancheta | Título no canvas | Parte | FR |
|---|---|---|---|
| `Estilo` | Guia de estilo | B1 (base; vale em todas) | FR1, FR2, FR3 |
| `WebNav` | Componente — menu do app | B1 | FR4.2 a FR4.4 |
| `WebTop` | Componente — topo do app | B1 | FR4.1, FR4.6 |
| `Entrar` | W01 Entrar | B1 | FR6 |
| `Main` | W02 Painel — tema claro | B2 | FR11 |
| `PainelEscuro` | W02 Painel — tema escuro | B2 | FR11 |
| `Scanner` | W03 Scanner — tema claro | B2 | FR7 a FR10 |
| `ScannerEscuro` | W03 Scanner — tema escuro | B2 | FR7 a FR10 |
| `WebBots` | W04 Bots PAPER | B3 | FR12 |
| `WebBotNovo` | W05 Novo bot | B3 | FR13 |
| `WebBot` | W07 Bot | B3 | FR14 |
| `WebPnl` | W08 P&L PAPER | B3 | FR15 |
| `WebConta` | W09 Conta | B3 | FR16 |
| `WebConvite` | W10–W11 Convite | B3 | FR17 |
| `WebNovoAceite` | W12 Novo aceite | B3 | FR17 |
| `WebTermos` | W13–W14 Termos e privacidade | B3 (o rodapé legal reaproveitado entra na B1) | FR18, FR4.5 |
| `WebReal` | W15 Carteira do bot (REAL) | B4 | FR19 |
| `WebRealAtivacao` | W16–W17 Ativação da carteira do bot | B4 | FR19 |
| `WebRealSaque` | W18 Depósito e saque | B4 | FR19 |
| `WebRealModo` | W19 Modo do REAL | B4 | FR19 |
| `WebRealOrdens` | W20 Ordens REAL | B4 | FR19 |
| `AdminNav` | Componente — menu do admin | B5 | FR20 |
| `AdminTop` | Componente — topo do admin | B5 | FR20.1, FR20.2 |
| `AdminRealTabs` | Componente — abas do REAL | B5 | FR20.1 |
| `AdminEntrar` | Entrada do administrador | B5 | FR21 |
| `AdminEstado` | A01 Estado do sistema | B5 | FR22, FR22.2 |
| `AdminConvites` | A02 Convites | B5 | FR22.3 |
| `AdminFeedback` | A03 Feedback | B5 | FR22 |
| `AdminFiltro` | A04 Filtro padrão | B5 | FR22.3 |
| `AdminMetas` | A05 Metas do beta | B5 | FR22.3 |
| `AdminKillSwitch` | A06 Kill switch | B5 | FR22.3 |
| `AdminPedidos` | A07 Pedidos LGPD | B5 | FR22 |
| `AdminPedidoNovo` | A08 Registrar pedido | B5 | FR22.3 |
| `AdminPedido` | A09 Pedido | B5 | FR22 |
| `AdminRealUsuarios` | A10 REAL — Usuários | B5 | FR22.3 |
| `AdminRealUsuario` | A11 REAL — Detalhe do usuário | B5 | FR22.3, FR22.1 |
| `AdminRealDivergencias` | A12 REAL — Divergências | B5 | FR22 |
| `AdminRealKillSwitch` | A13 Kill switch REAL | B5 | FR22 |
| `AdminRealRestauracao` | A14 REAL — Restauração | B5 | FR22.3 |
| `AdminRealTokens` | A15 REAL — Tokens bloqueados | B5 | FR22 |
| `AdminTermos` | A16–A17 Termos e privacidade | B5 | FR23 |

A W6 (`/bots/new/[botId]`, as etapas 2 a 5 do assistente) usa a lista de etapas de `WebBotNovo`; o conteúdo das etapas 2 a 5 não tem prancheta própria e segue o guia de estilo pelo FR2 e o FR13 (`wireframes.md`).

## Requisitos não funcionais

- **NFR1 — Testes mudam junto, sem perder caso.** A troca segue a prática "Troca de visual que segue um canvas aprovado" do `team.md` (Q1 das práticas). Os textos e rótulos que specs e testes Jest leem mudam junto com os testes; cada ajuste confere o mesmo comportamento, não baixa a cobertura e é listado no resumo da Unit. Continuam iguais os `data-testid`, os atributos `data-status`, `data-state` e `data-deleted`, os `id` que os specs procuram, os papéis e a estrutura (um h1 por tela, tabelas com `tbody`, `tr` e `td`, diálogos com nome acessível, `columnheader`, `listitem`) (C-06).
  - **NFR1.1** — *Dado* o fim de qualquer parte, *quando* os casos do `verify.sh` são contados com `playwright test --list` sobre as pastas dele, *então* há pelo menos 110 casos e nenhum caso da base de 110 casos em 31 arquivos (29 pastas) do commit `0367a99` foi apagado (C-06; Q2 do escopo).
  - **NFR1.2** — A B1 apura a causa da diferença entre os 125 casos registrados no commit `6dab7e7` e os 110 medidos no `0367a99`, registra-a no resumo da Unit e a leva ao fundador; até lá vale a medida de 110 (I-04; Q5 do escopo).
  - **NFR1.3** — Antes do push de uma Unit que muda a rota do scanner ou arquivos copiados entre os apps, rodam os testes antigos com lista fechada que a mudança alcança (`U7ContractsTest`, `RouteRegistryTest`, `GuestOpenApiContractTest` e os testes de paridade entre `apps/web` e `apps/admin`) (regra do `project.md` de 2026-12-13).
- **NFR2 — Cobertura.** O Jest de `apps/web` e de `apps/admin` e o JaCoCo da API ficam com pelo menos 80% de cobertura de linhas; os componentes de `src/components/ui` contam na cobertura (C-07; `team.md`, "Piso de cobertura").
- **NFR3 — Esqueleto e prova do ponto de controle.** Um spec de ponta a ponta novo, só de leitura e sem o prefixo `zz-`, que o fundador acrescenta ao `verify.sh`, abre a entrada, confere o painel e que os dois links abrem as páginas públicas, entra, confere o h1 no topo com o selo do modo e a marca "MemeTrade", confere "desconhecido" no scanner, nos dois temas, e falha em qualquer violação de CSP. A prova de cada ponto de controle é o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto (C-21; Q2 das práticas).
- **NFR4 — Prova visual.** No fim de cada parte e uma vez antes da publicação, o workflow `captures` fotografa, num só run, todas as telas dos dois apps nos dois temas, em 1280 e 360 px, no Chromium, no Firefox e no WebKit, inclusive a captura nova do detalhe do token (que espera o detalhe pronto pelo `data-testid` dele) e a da entrada do admin; o fundador aprova cada run (C-17, C-22; R-08; Q5 das práticas).
  - **NFR4.1** — O fundador sobe o `timeout-minutes` do job do `captures.yml` de 90 para 180 antes do fim da B1; sem isso a B1 não fecha (C-18; I-03; Q5 do escopo).
  - **NFR4.2** — O tempo do primeiro run nos dois temas fica no resumo da Unit da B1; se passar de 180 minutos, a forma de dividir o run volta ao fundador com o tempo medido (Q5 das práticas).
- **NFR5 — Desempenho da lista com busca.** O cenário de carga do scanner, ampliado com a busca, mede 20 pessoas ao mesmo tempo, com uma mistura de começo de símbolo e mint exato, com e sem os demais filtros. *Dado* esse cenário, *quando* ele roda, *então* o p95 da lista com busca é de até 1 s e o contêiner fica abaixo de 900 MB; o relatório registra as pausas do GC e o heap usado, sem portão [Q4].
  - **NFR5.1** — O código do cenário fica em `scripts/load/`, ao lado do cenário `charts`, com o seu teste `node:test` verde na CI; a B2 entrega também o texto pronto que o fundador põe nas opções do `load-test.yml` (C-19; D-01; R-01).
  - **NFR5.2** — Este intent não cria índice, tabela nem migração; se a meta não passar, a decisão (por exemplo, um índice com migração) volta ao fundador com os números medidos [Q4].
- **NFR6 — Limite de leituras.** A busca não muda o limite de leituras por pessoa da lista do scanner (`ScannerRateLimitFilter`, 60 leituras por minuto divididas com a tendência e o histórico de preço); a busca por envio, e não por tecla, mantém um envio igual a uma leitura (`developer-scan.md`; FR8.1).
- **NFR7 — Portão da publicação.** O intent não implanta nada. A publicação na AWS, fora deste intent, exige `ci` e `security` verdes no SHA, a aprovação do fundador e um run verde do cenário de carga do scanner ampliado com a busca no mesmo SHA; o resto do intent é só visual e não aciona o portão por si (C-20; R-01; `team.md`, "Fidelidade ao canvas e publicação").
- **NFR8 — Testes obrigatórios da busca.** A busca segue a ordem das demais camadas (implementar e, em seguida, testar) e inclui os testes de: lista fechada de parâmetros e contrato (`openapi-guest.yaml`, `GuestOpenApiContractTest`, tipos gerados, `check:api`) e as listas de rotas antigas (`U7ContractsTest`, `RouteRegistryTest`); começo do símbolo e mint exato com cenários de resultado conhecido; os sinais `$`, `.`, `_` e `-` como literais (FR7.9); os dois lados do termo vazio: sem `search`, a API devolve a lista sem busca, e o app com o campo vazio ou só com espaços não envia `search`; `search` presente e vazio depois de aparar, longo demais ou fora do formato recusado com 400 no `ProblemDetail` (FR7.8, FR7.7); o termo na chave do cursor; isolamento entre contas na rota; nenhum token com campo `unknown` tratado como achado (R-06; Q3 das práticas).
- **NFR9 — Contraste nos dois temas.** O teste de contraste de cada app confere as duas paletas: texto 4,5:1; borda de campo e anel de foco 3:1; os pares das seis variantes do selo e a cor grafite do admin. Uma cor reprovada é ajustada no arquivo de tema e vai ao fundador (R-03; `team.md`, "Contraste nos dois temas").
- **NFR10 — Acessibilidade e teclado.** Toda ação funciona pelo teclado, o foco fica visível, os rótulos ficam visíveis e a cor sempre vem com texto, nos dois temas; os grupos de campos são `fieldset` com `legend` (`wireframes.md`; `project.md`, acessibilidade básica do beta).
  - **NFR10.1** — "Pular para o conteúdo" é a primeira parada do Tab nos dois apps [Q5].
  - **NFR10.2** — Os testes que contam paradas do Tab (`keyboard.spec.ts` e `LoginScreen.test.tsx`) passam a esperar o número do caminho novo, medido na B1; cada ajuste é listado no resumo da Unit [Q5].
  - **NFR10.3** — *Dado* um número novo de paradas maior que o de hoje (10 até conectar, 30 até o primeiro valor do scanner, 1 do h1 ao botão no login), *quando* a B1 fecha, *então* a diferença aparece ao fundador como linha da comparação lado a lado da B1, com o caminho medido [Q5].
- **NFR11 — 360 px.** Nenhuma tela rola para o lado em 360 px, nos dois temas; tabelas largas rolam dentro de uma região própria (`TableScroll`), e os specs que medem 320 px e 360 px continuam valendo (C-13).
- **NFR12 — CSP e estilo.** A CSP do `apps/web` continua estrita, sem `'unsafe-inline'`; nenhum componente usa `style` nem gera o atributo `style`; nenhum `<style>` entra sem o nonce; nenhuma página viola a CSP no navegador. Ícones, minigráficos, o painel do login e o detalhe fixo ficam em classes e atributos SVG (C-03).
- **NFR13 — Sem pacote novo.** Nenhum pacote novo de produção entra; a lista fechada do `real-lint.test.ts` não muda; o `lucide-react` já é dependência dos dois apps e a JetBrains Mono 500 é arquivo de fonte (C-02).
- **NFR14 — Termos proibidos e catálogo nos dois apps.** O `prohibited-terms.test.ts` do `apps/web` passa a ler todos os catálogos de texto do app, inclusive os sete que hoje ficam fora; o `apps/admin` ganha o mesmo teste, com a mesma lista (`content/prohibited-terms.json`); nos dois apps o teste falha com um termo plantado. Nenhum texto de interface, inclusive `aria-label`, fica escrito direto no código: `aria-label="Paginação"` e `aria-label="Carteiras disponíveis"` vão para o catálogo, e os textos novos (busca, painel do login, "Mais filtros") entram no catálogo em português do Brasil (C-07, C-12; Q4 das práticas).
- **NFR15 — Testes de guarda que leem o código.** `real-lint.test.ts`, `lint-rules.test.ts` e `guest-bundle-test.mjs` continuam verdes e sem mudança; a única mudança decidida nos testes de guarda é a do NFR14 (`team.md`, "Troca de visual nos apps web: o que não muda").

## Cantos conferidos (lista de cantos)

Os componentes deste intent são a busca, o botão do detalhe, a moldura, o login e as telas. Cada condição que se aplica virou requisito ou restrição:

| Condição | Onde ficou |
|---|---|
| Entrada vazia, só com espaços, longa demais ou com caracteres fora do formato | FR7.2, FR7.7, FR7.8, NFR8 |
| Caracteres especiais que poderiam virar curinga | FR7.9, NFR8 |
| Diferença de maiúsculas e minúsculas; identificador que diferencia caixa (mint Base58) | FR7.3, FR7.4 |
| Nenhum resultado | FR8.3 |
| Carregando, vazio, erro e `unknown` como estados distintos; `unknown` nunca vira zero | FR2, FR5, FR7.6, FR8.2 |
| Paginação com filtro mudando entre páginas | FR7.5 |
| Envio repetido ou rajada de pedidos | FR8.1, NFR6 |
| Isolamento entre contas | FR7.1, NFR8 |
| Mesmo usuário com o assistente aberto em várias abas; trabalho abandonado no meio; recarregar a página | FR9.2, FR9.3, FR13.2 |
| Item repetido numa seleção | FR9.4 |
| Dado ausente num item que dispara uma ação | FR9.5 |
| Status nunca só por cor; teclado; contraste | NFR9, NFR10 |
| Tabela larga ou texto longo em 360 px | NFR11, FR1.3 |
| Recurso desligado por configuração (REAL desligado) | FR4.4, FR4.6, FR9.1, FR19 |
| Navegadores suportados | NFR4: Chromium, Firefox e WebKit |
| Funciona local e falha na CI | NFR3: a prova é o `ci` verde do commit |

## Restrições

- A mudança é de layout, tipografia e texto, com Tailwind CSS v4, shadcn/ui copiado e o tema no arquivo de tema de cada app; nenhuma paleta nem biblioteca muda (C-01).
- No servidor, só a busca do FR7; "Variação 24h" no "Ordenar por", "Conta criada em" e a coluna "Decisão" não entram, e o botão do FR9 e o assistente do FR13 não mudam o servidor (C-09, C-10).
- PAPER e REAL nunca são somados, em nenhuma tela (C-11); nenhuma tela promete lucro (C-12); o aceite explícito continua no convite e no novo aceite, e as caixas de aceite não mudam sem parecer jurídico (C-16, C-23).
- Só o fundador altera `.github/workflows/` e as linhas de spec do `scripts/verify.sh`: o spec da fatia (NFR3), o `timeout-minutes` do `captures.yml` (NFR4.1) e o cenário do scanner no `load-test.yml` (NFR5.1) dependem dele (C-18, C-19).
- Entrega em cinco partes, B1 a B5, nesta ordem; uma parte só começa quando a anterior fecha com a revisão visual aprovada; uma revisão reprovada volta com commits da mesma parte e um novo run do `captures` (C-17; Q4 do escopo).
- Critério de pronto de cada parte: `ci` verde no commit, NFR1.1, NFR2, os ajustes listados, FR1.4 e o run do `captures` aprovado (Q2 do escopo).

## Premissas

- **Comparação manual.** A comparação lado a lado é feita sobre as capturas, com a lista de conferência do FR1.1, sem ferramenta nova na CI [Q1].
- **Universo da busca.** O beta tem cerca de 400 tokens simulados (200 por fonte); a meta do NFR5 cabe sem índice novo. Se não couber, o NFR5.2 devolve a decisão ao fundador [Q4] (`investigation-notes.md`).
- **Assistente.** O assistente de hoje já recebe o token pelo endereço e já não repete um mint na seleção (`BotWizard.tsx`), então o FR9 não pede estado novo no app [Q3].
- **Tempo das capturas.** Com os dois apps nos dois temas, o run cabe em 180 minutos; a estimativa ainda não foi medida, e o NFR4.2 cobre o caso contrário.

## Fora do escopo

- O intervalo de 5 min no gráfico do detalhe do token (Q3 da captura) [desc].
- "Variação 24h" no "Ordenar por", "Conta criada em" e a coluna "Decisão" (C-10).
- Qualquer outra mudança no servidor ou regra de negócio, tabela, migração ou índice (C-09, C-10; NFR5.2).
- Pacote novo de produção, CSP afrouxada e o atributo `style` (C-02, C-03).
- A frase "Ao entrar, você aceita…" e mudança nas caixas de aceite (C-16, C-23) [desc].
- Comparação automática de imagens na CI [Q1].
- Acrescentar o token a um rascunho existente pelo botão; desativar o botão para token com campo "desconhecido" [Q3].
- Implantação na AWS (C-20) [desc].

## Perguntas em aberto

- A causa da diferença entre 125 e 110 casos: apurada na B1 (NFR1.2).
- O tempo real do `captures` com os dois apps nos dois temas: medido no primeiro run da B1 (NFR4.2).
- Se a meta do NFR5 passa sem índice: medido no cenário de carga da B2 (NFR5.2).
- Os números novos de paradas do Tab: medidos na B1 (NFR10.3).

Nenhuma delas bloqueia o desenho; cada uma tem a parte que a resolve.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q5]: `requirements-analysis-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct") [Q1] [Q2] [Q3] [Q4] [Q5].
- As perguntas das etapas anteriores são citadas no texto como "Qn da captura" (`ideation/intent-capture/intent-capture-questions.md`), "Qn da viabilidade" (`ideation/feasibility/feasibility-questions.md`), "Qn do escopo" (`ideation/scope-definition/scope-definition-questions.md`), "Qn dos esboços" (`ideation/rough-mockups/rough-mockups-questions.md`) e "Qn das práticas" (`inception/practices-discovery/practices-discovery-questions.md`), todas respondidas e com o resumo confirmado. Restrições, riscos, problemas e dependências (C-xx, R-xx, I-xx, D-xx, A-xx): `ideation/feasibility/constraint-register.md` e `raid-log.md`; lista de desvios nº 1 a nº 20: `ideation/feasibility/feasibility-assessment.md`.

## Assumptions & Open Questions

None.
