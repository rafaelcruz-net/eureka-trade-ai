# Notas da investigação — Feasibility do `261213-canvas-fidelity`

Rascunho de trabalho do arquiteto (2026-12-13), base para `feasibility-assessment.md`, `constraint-register.md` e `raid-log.md`. Commit de partida: `0367a99` (HEAD). O código dos apps é o mesmo do `b08d6de`: `git diff --stat b08d6de HEAD -- apps` não mostra nenhuma mudança.

Os textos do canvas foram lidos das pranchetas `docs/design/reestilizacao-v2/canvas/*.dc.html`, inclusive do bloco `<script type="text/x-dc">` de cada uma, onde ficam as listas de exemplo, os itens do menu e as abas. Os títulos das telas vêm do atributo `heading` dos `<dc-import name="WebTop|AdminTop">`.

Legenda: **(a)** mantido de propósito (um teste lê, uma regra do produto ou uma decisão anterior); **(b)** lacuna (nada impede seguir o canvas); **(c)** o produto não tem, ou é conteúdo de exemplo do canvas.

---

## 1. `apps/admin` × canvas

**Visão geral.** O admin já passou pela reestilização v2 (U4 do `261210-restyle-v2`). Os textos do catálogo (`apps/admin/src/lib/i18n/messages.ts` e `features/real/messages.ts`) são quase todos iguais aos do canvas. Os rótulos de menu, colunas, campos, botões e diálogos de Convites, Kill switch, Filtro padrão, Metas, Pedidos LGPD e Registrar pedido conferem um a um. As diferenças ficam concentradas na moldura (topo), na entrada, nas páginas legais, em três telas do REAL e em dois layouts (Estado e Feedback).

### 1.1 Moldura: `AdminNav`, `AdminTop` e `AdminRealTabs` × `features/layout/`, `features/real/components/RealSection.tsx`

| Canvas | App hoje | Causa |
|---|---|---|
| Menu: marca "M", "MemeTrade Admin", "Administração"; 8 itens com ícone (Estado, Convites, Kill switch, REAL, Feedback, Pedidos LGPD, Filtro padrão, Metas do beta) (`AdminNav.dc.html`, script `list`) | Igual: mesmos 8 itens, na mesma ordem, cada um com ícone do lucide (`AdminNav.tsx:26-50`, `AdminLayout.tsx` sidebar) | igual |
| Topo: h1 da tela (`heading`) com o selo "REAL" nas telas do REAL, "Tema escuro", "Administrador Adm1…9zQ" e "Sair" (`AdminTop.dc.html`) | Topo com "Administração" (`AdminLayout.tsx:96`), "Tema escuro" (`:100`), carteira e "Sair"; o h1 fica em cada tela | (a): decisão Q2 do restyle-v2. Com a régua nova, é (b), como o h1 no topo do web |
| Sem nota fixa no topo | Nota fixa "Sem acesso a ledger, operações ou carteira completa dos convidados…" (`AdminLayout.tsx:122`, AC7.4.2) | (a): regra do produto. **Conflito novo** |
| Sem rodapé | `SiteFooter` com os links legais em toda tela administrativa (`AdminLayout.tsx:135`, BR1.11) | (a): regra do produto. É o mesmo caso do rodapé do web (Q4 da captura) |
| Abas do REAL em pílulas: Usuários, Tokens bloqueados, Kill switch REAL, Divergências, Restauração (`AdminRealTabs.dc.html`) | Igual (`RealSection.tsx:19-25`, `:67-92`) | igual |
| Selo "REAL" sem símbolo | "◆ REAL", com o "◆" escondido (`RealSection.tsx:35`); `real-admin.test.tsx` lê "◆ REAL" | (a). Com a régua nova, o teste muda junto |

### 1.2 Entrada: `AdminEntrar.dc.html` × `features/auth/AdminSignIn.tsx`

| Canvas | App hoje | Causa |
|---|---|---|
| "Conecte a carteira de administrador e assine uma mensagem para entrar." | "Conecte a carteira de administrador e assine a mensagem de entrada. A assinatura serve só para entrar e não autoriza operações." (`messages.ts:40-41`) | (b) (texto) |
| "Nunca pedimos frase secreta nem chave privada." | "Nunca pedimos sua frase secreta nem sua chave privada. Desconfie de qualquer tela que peça." (`messages.ts:42-43`) | (b) (texto) |
| "Conectar Phantom" e "Conectar Solflare" sempre visíveis | Só as carteiras detectadas; sem nenhuma, a frase `admin-sign-in-no-wallet` (`AdminSignIn.tsx:76-92`) | (b). É o mesmo caso do "Conectar Phantom" do web, que a captura já mandou seguir o canvas |

### 1.3 Telas

| Prancheta | Diferenças achadas | Causa |
|---|---|---|
| `AdminEstado` | Ordem: o canvas abre com 4 cartões (Convidados ativos, Kill switch, Ordens recusadas hoje, Eventos de auditoria) e depois os grupos Convites, Bots por estado e Fontes de dados. O app mostra uma grade única na ordem Convidados, Convites, Bots, Kill switch, Fontes, Auditoria e Recusadas (`SystemStatusPage.tsx:89-142`). Os textos são iguais. | (b) layout |
| `AdminConvites` | Textos, colunas e diálogo iguais (`messages.ts:104-152`) | igual |
| `AdminKillSwitch` | Iguais (`messages.ts:153-183`) | igual |
| `AdminFeedback` | O canvas mostra cartões ("Tela /scanner · Tenant: Beta 2026 em …" e o comentário embaixo). O app mostra uma tabela densa com as colunas Origem e Comentário (`FeedbackListPage.tsx:77-81`, BR4.10 do frontend-redesign) | (b) layout |
| `AdminFiltro` | Iguais. O canvas usa os marcadores `[MÍNIMO]`/`[TETO]`, que são (c) | igual |
| `AdminMetas` | Iguais. `[META]` é (c) | igual |
| `AdminPedidos` | Colunas iguais. O canvas tem o cabeçalho visível "Ações". O app tem a coluna com o rótulo só para leitor de tela (`AdminDataRequestList.tsx:165-166`) | (b) |
| `AdminPedido` | Mesmos rótulos ("← Voltar para os pedidos", "Identidade confirmada por assinatura", diálogo "Digite ANONIMIZAR…"). O canvas põe os selos de situação e prazo e o "✓" na mesma linha | (b) layout fino |
| `AdminPedidoNovo` | Iguais (`messages.ts:430-444`) | igual |
| `AdminTermos` | O canvas mostra os termos **dentro da moldura logada** (AdminNav com `active="none"`, AdminTop "Termos de uso"), com as abas "Termos de uso / Política de privacidade" e a linha "Versão 3 · vigente desde…". O app tem uma página **pública, sem sessão, fora da moldura** (`LegalPage.tsx:16-19`, `:61`; FR2.1) | (a): regra do produto. **Conflito novo** |
| `AdminRealUsuarios` | Liberação "Vigente" contra "Ativa" (`real/messages.ts:67`). Divergência "Aberta" contra "N aberta(s)" (`:62`) | (b) (texto). A palavra "Vigente" é só rótulo do estado `ACTIVE` |
| `AdminRealUsuario` | Liberação "Vigente" (a mesma troca); o resto igual | (b) |
| `AdminRealTokens` | O canvas põe na própria tela, abaixo da tabela, a frase "Nenhuma carteira do bot compra um token bloqueado a partir do registro." No app ela só aparece no diálogo (`blockEffect`, `RealTokensScreen.tsx:137`) | (b) |
| `AdminRealKillSwitch` | O canvas tem a linha de estado "As carteiras do bot podem operar." (não está no catálogo), o h2 "O que muda" com as linhas "Ligado: …" e "Desligado: …", e o campo do motivo na própria tela. O app pede o motivo num diálogo (`RealKillSwitchScreen.tsx:99-110`). As aspas do canvas são curvas (“Kill switch”) e as do app são retas | (b). O campo na tela é uma decisão de layout |
| `AdminRealDivergencias` | Colunas: o canvas começa por "Carteira do bot" e termina em "Estado"; o app começa por "Situação" (`RealDivergencesScreen.tsx:98-102`). O botão do canvas é **"Resolver"**; o do app é **"Compensar"** (lançamento compensatório; quem resolve a divergência é a próxima reconciliação, `real/messages.ts:153-156`) | colunas (b); botão (a): regra do ledger. **Conflito novo** |
| `AdminRealRestauracao` | O canvas mostra na tela o aviso "Ainda há carteiras sem conferência limpa…", que no app é um erro do servidor (`RESTORE_NOT_CLEAN`) | o aviso de exemplo é (c); o resto igual |

**Contagem aproximada do admin:** cerca de 12 diferenças (b), 4 conflitos com regra ou decisão (topo com o h1, a nota fixa, o rodapé e os termos dentro da moldura; o "Resolver" é o quinto se contado à parte) e os marcadores (c).

---

## 2. Telas `Web*` não cobertas pela comparação de 2026-12-13

| Prancheta | Diferenças achadas | Causa |
|---|---|---|
| `WebTop` | h1 24 px, peso 700 e `letter-spacing: -0.02em`; selo "MODO PAPER (simulado)" ou "REAL"; "Tema escuro", "Enviar feedback", "Carteira A1b2…c3D4", "Sair". No app o h1 fica na tela, com 24 px e peso 600 (`screen-classes.ts:48`) | (b) (decidido: h1 no topo) |
| `WebBot` | Topo com o nome do bot e o selo PAPER; estado "Ativo" e a linha "Descoberta automática · ciclo a cada 5 min"; Pausar, Encerrar e Excluir; 4 números (Saldo virtual, P&L, Posições abertas, Ordens PAPER); "Filtros em uso"; "Tokens do último ciclo" com as colunas **Token / Liquidez / Holders / Decisão**. O app mostra os 5 campos do filtro (Liquidez, Volume, Holders, Idade e Risco) e **nenhuma coluna de decisão** (`LastCycleTokens.tsx:120-150`). A rota `GET /bots/{id}/selection/last-cycle` não traz a decisão por token: o esquema tem `cycleAt`, `filterKind`, `filterVersion`, `outcome` e `tokens[chain, fields, mint, symbol]` (`openapi-guest.yaml:4333-4389`). As decisões vêm de outra rota (`/bots/{id}/decisions`, com `action` BUY/SELL/HOLD/NO_TRADE e `cycleId`, `:3870-3885`), e o último ciclo não traz `cycleId`, então a junção só daria por horário | colunas (b); "Decisão" é (c) sem mudança no servidor |
| `WebBotNovo` | Etapas **1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites, 5 Revisão**; a etapa 1 tem "Como o bot escolhe os tokens" (Descoberta automática / Escolher tokens / Meus filtros), "Nome do bot" e "Criar rascunho"; **sem escolha de modo e sem estratégia modelo**. O app: etapa 1 "Modo e nome" (Simulado/Real, "Estratégia modelo" e nome; `BotCreate.tsx`), depois "Estratégia e tokens", "Limites e saldo", "Revisão" e "Início" (`bots/messages.ts:56`). Textos: "Meus filtros" contra "Usar meus filtros"; a descrição da descoberta difere (`:110-119`). `CreateBotRequest` aceita só `market`, `name` e `templateId` (`openapi-guest.yaml:3588-3607`): a escolha da seleção na etapa 1 pode ficar no app até o rascunho existir e ser salva depois pela rota de seleção, como o token vindo do scanner já é hoje | etapas (b) com **conflito**: a escolha do modo é regra da visão única (REAL); a estratégia modelo é obrigatória no servidor |
| `WebBots` | Filtro "Filtrar por estado", "3 de 3 bots ativos", "Criar bot", colunas Nome / Estado / Seleção / P&L / Ações, título "Bots PAPER" | coberto pela Q4 da captura; o título "Bots PAPER" (o app tem "Meus bots") segue o menu e a tela de P&L, que já tem h1 "P&L PAPER" com os dois blocos (`lib/i18n/messages.ts:353`) |
| `WebPnl` | Períodos "Hoje / 7 dias / 30 dias / Tudo", "Comparar com o período anterior", números Realizado / Não realizado / Total do período / Ordens PAPER, "P&L por bot" e "Ledger e conciliação". O app **já tem** o seletor de período e a comparação (`features/pnl/PeriodSelector.tsx`, `ComparisonView.tsx`) e mostra os blocos PAPER e REAL | layout (b); os dois blocos ficam pela regra da visão única (é o mesmo caso da lista de bots na Q4) |
| `WebConta` | "Seus dados": Carteira, **"Conta criada em"**, Termos aceitos e os links; "Pedidos sobre os seus dados (LGPD)" com "Fazer um pedido". O app mostra Carteira com a ajuda, Provedor, Sessão, Termos aceitos com ver/ocultar e "Modo REAL: indisponível no beta" (`AccountScreen.tsx`, `lib/i18n/messages.ts:78-102`). A rota `/api/v1/account` **não devolve a data de criação**; o esquema `Account` tem `acceptedTerms`, `provider`, `realMode`, `sessionExpiresAt`, `terms` e `walletAddressMasked` (`openapi-guest.yaml:2777-2810`). Só o resumo de acesso LGPD tem `accountCreatedAt` (`:2711`) | layout e textos (b); "Conta criada em" é (c) sem mudança no servidor; "Modo REAL: indisponível no beta" sai (o spec `u3-identity-access` lê esse texto) |
| `WebConvite` | Marca "MemeTrade Analytics" (a Q5 manda "MemeTrade"); "/convite" com "Código do convite" e "Continuar"; "Você foi convidado", "Convite válido até…", links "Termos de uso · versão 3" e "Política de privacidade · versão 2", **uma** caixa "Li e aceito os Termos de uso e a Política de privacidade.", "Conectar Phantom". O app tem **duas** caixas: "Li e aceito os termos de uso" e "Li e entendi o aviso de risco" (`lib/i18n/messages.ts:32-36`), mostra o texto dos termos e do aviso de risco na tela e diz "Marque os dois aceites para continuar" (o spec `u3-identity-access` lê esse texto) | layout (b); **caixas de aceite: conflito jurídico** |
| `WebNovoAceite` | Resumo em tópicos; caixas **"Li e aceito os Termos de uso (versão 4)."** e **"Li e aceito a Política de privacidade (versão 3)."**. O app: "Li e aceito os termos de uso e a política de privacidade" e **"Li e entendi o aviso de risco"** (`reacceptance/messages.ts:36-37`). O texto dos tópicos vem do resumo publicado pela API, e os do canvas são exemplo (c) | **caixas de aceite: conflito jurídico** (o aviso de risco deixa de ter aceite explícito) |
| `WebTermos` | Topo com a marca e "Entrar"; índice "Nesta página" (Resumo, Aviso de risco, Uso do serviço, Modo REAL, Retenção dos dados); "Versão 3 · vigente desde…"; rodapé com a marca e os links | (b) layout; os textos entre colchetes são (c) |
| `WebReal` (visão geral) | "Saldo total", "Depósito e saque", "Ordens", as partes (Saldo livre, Reservado em ordens, Reserva para taxas, Acima do teto), "Modo", "Teto de operação", "P&L REAL (com taxas)" | as 24 frases conferidas das 5 telas do REAL estão todas no catálogo (`features/real/messages.ts`); as diferenças são de layout e ficam para a comparação lado a lado |
| `WebRealAtivacao` | Etapas "Termos do REAL / 2 · Consentimento / 3 · Pronto", "Teto inicial em SOL (máximo 10)", "Assinar na carteira", "Ir para Depósito e saque" | textos já no catálogo; layout (b) |
| `WebRealSaque` | "Depositar", "Copiar", "Sacar", "Disponível para saque agora", "Sacar tudo", "Vender tudo e sacar" | textos já no catálogo; layout (b) |
| `WebRealModo` | "Como o bot opera com dinheiro real?", os 3 modos com "(atual)", "Salvar modo", o diálogo "Voltar para Assinada" | textos já no catálogo; layout (b) |
| `WebRealOrdens` | Abas "Ordens" e "Condicionais"; colunas Data e hora / Lado / Token / Valor / Estado; estados Confirmada, Em conferência, Falhou e Cancelada | textos já no catálogo; layout (b) |

---

## 3. Servidor: busca de token e "Criar bot PAPER com este token"

### 3.1 Botão "Criar bot PAPER com este token": **não precisa de servidor**
- O assistente já aceita um token vindo do scanner no endereço: `scannerToken()` lê `?chain=&mint=` (`apps/web/src/features/bots/BotWizard.tsx:608-611`), começa em "Escolher tokens" com o token e mostra "Token vindo do scanner adicionado à seleção." (`:139-152`, `bots/messages.ts:102`).
- `BotCreate` repassa a query para o assistente (`BotCreate.tsx:115`); o teste `BotScreens.test.tsx:179` confere `/bots/new/{id}?chain=solana&mint=…`.
- Falta só o link no detalhe do token: hoje nenhum lugar do scanner leva a `/bots/new?…` (grep de `bots/new` em `src`). O modo "Simulado" já é o padrão da etapa 1. É só app.

### 3.2 Busca de token: **precisa de servidor para funcionar de verdade**
- `GET /api/v1/scanner/tokens` aceita `cursor`, `limit` (padrão 50, máximo 100), `sort`, `order`, `minLiquidity`, `maxAgeMinutes`, `minVolume24h`, `minHolders`, `maxRiskScore` e `sourceId`. **Não há parâmetro de busca** por símbolo nem por mint (`openapi-guest.yaml:2268-2340`; `ScannerController.java:96-131` com `ScannerQueryParser`).
- O universo é maior que uma página: o adaptador simulado gera 200 tokens por fonte e há duas fontes (`application.yml:437-440`, `MARKET_SIMULATED_TOKENS_PER_SOURCE:200`). Uma busca só no app filtraria a página carregada (até 100 linhas) e não acharia os tokens das páginas seguintes. Ler todas as páginas a cada busca bate no limite por pessoa (`ScannerRateLimitFilter`).
- O que faltaria: um parâmetro novo (por exemplo, `q`, com prefixo do símbolo ou o mint exato) no `ScannerQueryParser`, passando pela `ListingRequest` do `marketdata`; a entrada no `openapi-guest.yaml`; os tipos do web gerados de novo (`check:api`); os testes de contrato e de lista fechada (`U7ContractsTest` e afins, conforme a regra de `project.md` de 2026-12-13); e testes de isolamento e de `unknown`. A rota não é nova, então o `tenancy/route-registry.yml` não ganha linha. O parâmetro novo é que entra.
- **Efeito no portão:** a lista do scanner é leitura pesada do servidor e já está no cenário de carga do `261211-canvas-charts` (team.md, "Portão de carga das rotas novas"). Mudar o código dela faz a publicação exigir um run verde do `load-test` no mesmo SHA (team.md, Desempenho; `project.md` Mandated de 2026-12-01). O intent deixa de ser "só visual".

### 3.3 Outros controles do canvas que a API não atende (achados)
- **"Ordenar por: Variação 24h"** (`Scanner.dc.html`, opções Volume 24h / Liquidez / Variação 24h). O `sort` da API só tem `AGE`, `LIQUIDITY`, `VOLUME_24H`, `HOLDERS` e `RISK_SCORE`. A variação de 24 h vem de outra rota, por token (`/api/v1/scanner/trends`). Ordenar por ela no servidor exigiria juntar a lista ao preço horário, mudando a leitura pesada (portão do `load-test`). Ordenar no app só valeria para a página carregada.
- **"Conta criada em"** (`WebConta`): campo ausente em `Account` (§2).
- **Coluna "Decisão"** nos tokens do último ciclo (`WebBot`): ausente na rota do último ciclo (§2).

---

## 4. Impacto nos testes

### 4.1 Specs de ponta a ponta (`apps/web/e2e`, que também cobre o admin)
Foram extraídos 152 trechos de texto lidos pelos specs (`toContainText`, `toHaveText`, `getByText`, `getByLabel` e `getByRole` com `name`). Os que mudam com a régua nova e com as decisões da captura:

| Spec (casos) | O que lê e muda | Por quê |
|---|---|---|
| `u1-walking-skeleton/smoke` (1) | `scanner-holders-*` com "unknown" (`:37-38`), cabeçalho "Price" com "24h" logo depois (`:49`), "unknown" na variação (`:54`) e na tendência (`:65`) | Holders sai da tabela (Q5); "Preço"; "desconhecido" |
| `u1-walking-skeleton/keyboard` (1) | ordem do Tab no scanner (a conferir) | 3 filtros à vista, detalhe fixo |
| `u4-discovery/smoke` (1) | `scanner-filter-minHolders` (`:72`) à vista, painel `assessment-panel` aberto por Enter e Esc de volta à linha (`:78-127`) | o filtro vai para "Mais filtros"; o detalhe fica fixo |
| `u5-bots-decision/smoke` (1) | "Meus bots"; "Etapa 2 de 5: Estratégia e tokens" … "Etapa 5 de 5: Início" | título "Bots PAPER"; etapas do canvas |
| `zz-discovery-paper` (3) | "Etapa 2/3 de 5 …"; "unknown" | etapas; "desconhecido" |
| `zz-paper-real-unico` (20) | "Meus bots" (2×), "Resultados por modo · desde o início", "Etapa 1 de 5: Modo e nome", "Etapa 2 de 5: Estratégia e tokens", "Criar rascunho simulado" | título, cartões do painel, etapas e botão |
| `zz-pnl-chart` (4) | período inicial 1D | abre em 7D (Q4) |
| `u3-identity-access` (1) | "Marque os dois aceites", "Modo REAL: indisponível no beta" | caixas do convite (se mudarem); Conta do canvas |
| `zz-u2-screen-width` (9) | `/novo-aceite` "com o resumo e as duas caixas" (W12) | só se as caixas mudarem |
| `u9-dashboard` (1), `u7-ledger-pnl` (1) | "Painel" (h1), "MODO PAPER (simulado)", cartão "Bots PAPER" | o h1 sobe ao topo (o texto continua); o cartão vira "Seus bots" |

Leitura: cerca de **9 a 11 arquivos de spec** com ajustes de texto ou de estrutura (perto de 25 a 30 linhas), sem apagar caso. Os specs do admin (`u4-admin-width`, `u8-admin-feedback`, `zz-admin-default-filter`) leem "Estado", "Kill switch ACIONADO", "REVOGADO" e "Histórico das versões do filtro padrão", que não mudam. Os seletores por `data-testid` continuam valendo sempre que o elemento continuar existindo.

### 4.2 Jest
- 139 arquivos de teste no `apps/web` e 42 no `apps/admin`. A maioria lê os textos pelo catálogo (`text.*`), e a troca de texto passa sozinha.
- Leem literais que mudam (contagem por arquivo): "unknown" em asserções em 10 arquivos do web (scanner: `trend-cells` 3, `token-price-detail` 3, `ScannerScreen` 2, `cells` 1, `AssessmentPanel` 1; `SignedValue` 2; `LastCycleTokens` 2; `BotDetail` 1; `dashboard-state` 1) e 2 do admin (`SystemStatusPage`, `screen-classes`); "Price" em 10; "Holders" em 7; "Risco" em 5; "◆" em 4 do web e 2 do admin; "'1D'" em 8; "MemeTrade Analytics" em 3 (`TopBar.test.tsx` e afins); "Meus bots" em 2; "Modo e nome" e "Estratégia e tokens" em 2; "Lista de tokens" em 1 de cada app.
- Estimativa: **25 a 35 arquivos Jest** com ajuste, mais os testes novos (busca, botão, painel do login, detalhe fixo, "Mais filtros").

### 4.3 Testes de guarda
- `prohibited-terms.test.ts`: lê o catálogo do web, que vai mudar. Nenhuma frase do canvas tem termo proibido ("Nenhum resultado é garantido" não bate com "lucro garantido"). O teste não muda, só passa a ler o texto novo.
- `real-lint.test.ts` (lista fechada de dependências): não muda, porque não entra pacote novo.
- `lint-rules.test.ts` (EventSource, `Number(` no painel): não muda; o cartão "Do scanner" no painel não pode usar `Number(`.
- `guest-bundle-test.mjs` (nada do admin no bundle do convidado): não muda.
- `theme.test.ts` (paridade do tema): não muda, a menos que entre uma variável nova de tema (por exemplo, o `letter-spacing` do h1); nesse caso entra nos dois arquivos.
- `font-guard.test.ts`: tem a lista fechada de 5 arquivos WOFF2 e compara as cópias do admin (`app/font-guard.test.ts:16-22`). **Muda** se entrar a JetBrains Mono 500 (§5).
- `real-admin.test.tsx` lê "◆ REAL" (`RealSection.tsx:30`): muda junto.

---

## 5. Fontes

- O canvas carrega a Plus Jakarta Sans 400/500/600/700 e a JetBrains Mono 400/500 (41 pranchetas, link do Google Fonts no `<helmet>`).
- Os apps servem do próprio site a Plus Jakarta Sans 400/600/700 e a JetBrains Mono **400/600** (`apps/web/src/app/layout.tsx:21-37`, igual no admin). As famílias são as mesmas.
- Diferenças que se notam ("mudando fontes de texto"):
  1. **h1**: canvas 24 px, peso **700** e `letter-spacing: -0.02em` (login 28 px); app 24 px, peso **600** e sem espaçamento (`screen-classes.ts:48` dos dois apps).
  2. **Tamanho base**: o canvas usa 15 px no corpo, no menu e no topo (raiz de cada prancheta); o app usa 16 px no corpo (padrão do Tailwind) e 14 px (`text-sm`) no menu e em muitos textos (`AdminNav.tsx:109`).
  3. **JetBrains Mono 500**: o canvas usa peso 500 em 4 lugares (variação de 24 h no scanner e no detalhe, total do P&L por bot). Sem o arquivo 500, o navegador cai no 400, e o número fica mais leve que no canvas. Corrigir pede o arquivo `jetbrains-mono-latin-500-normal.woff2` nos dois apps (licença OFL, sem pacote) e a lista do `font-guard.test.ts`.
  4. Os textos do canvas são quase todos 600/700 (243 e 122 ocorrências contra 26 de 400). Os rótulos e valores em peso 600 do canvas aparecem em 400 em vários lugares do app (achado por amostra, a conferir tela a tela).

---

## 6. Base de casos do `verify.sh`

- Comando: `npx --no-install playwright test --list` com as 29 pastas da linha 161-162 de `scripts/verify.sh`, sem subir ambiente.
- Resultado: **110 casos em 31 arquivos (29 pastas)** no commit de partida `0367a99`. É o mesmo número do CI do `b08d6de`.
- Por arquivo: `zz-paper-real-unico` 20; `zz-u2-screen-width` 9; `legal-documents`, `real-ui`, `u3-real-csp` e `u4-admin-width` 6 cada; `csp-radix`, `zz-bot-deletion` e `zz-real-discovery` 5 cada; `real-bot-wallet`, `real-ops`, `real-v2-exits`, `zz-pnl-chart` e `zz-real-close-delete` 4 cada; `real-v1-exports` e `zz-discovery-paper` 3 cada; `real-swap` 2; os outros 14 arquivos têm 1 caso cada.
- Observação: o `team.md` registra "125 casos em 29 arquivos" no `6dab7e7` (restyle-v2). A diferença de 125 para 110 não foi investigada aqui. Para este intent vale a medida do commit de partida: 110 casos em 31 arquivos.

---

## 7. Riscos

- **CSP:** o canvas usa estilo inline em tudo, mas não tem largura nem altura calculada (nenhum `width: {{…}}`). Os 29 SVG do canvas são ícones e minigráficos, que viram lucide-react ou atributos SVG. O painel de apresentação do login e o detalhe fixo são só layout. Risco baixo; os specs de CSP (`csp-radix`, `u3-real-csp`, `theme-first-paint`) e o ESLint `react/forbid-dom-props` seguram.
- **Contraste:** os textos novos usam as cores do tema que já passam nos dois temas (texto, `text-secondary`, `muted`, selos). O risco está nos tamanhos menores do canvas (12-13 px em `muted`): a regra de 4,5:1 vale igual. O "desconhecido" fica no selo neutro já testado.
- **Tamanho do trabalho:** 41 pranchetas: 21 do app do usuário (contando `WebNav`, `WebTop`, `Estilo` e as variantes escuras) e 20 do admin (contando `AdminNav`, `AdminTop` e `AdminRealTabs`), 9 a 11 specs e 25 a 35 arquivos Jest ajustados. Sugestão de partes:
  1. **Base comum (esqueleto):** tipografia (h1 700, base 15 px, Mono 500), topo com h1 e selo, marca "MemeTrade", "desconhecido", login com o painel e os links, nos dois apps.
  2. **Scanner e painel:** 7 colunas, 3+5 filtros, detalhe fixo com Holders, Idade e Risco, busca, botão "Criar bot PAPER…", painel com aviso, cartões, "Do scanner", "Seus bots" e 7D.
  3. **PAPER restante:** bots (lista, assistente, detalhe), P&L, conta, convite, novo aceite, termos e privacidade.
  4. **REAL do web:** 5 telas.
  5. **Admin:** moldura, entrada e 17 telas.
- **Captures:** a suíte `apps/web/e2e-captures/captures.spec.ts` não fotografa o detalhe do token (W03 tira a lista, o "unknown", o vazio e o erro; nenhuma captura abre o `assessment-panel`). Com o detalhe fixo do canvas, a tela do scanner já o mostra, mas a captura precisa garantir um token selecionado e o detalhe pronto (nova captura, por exemplo `W03-scanner-detalhe`). O W07 (bot) depende de a conta do smoke ter bot.
- **Servidor:** se a busca for no servidor, o intent sai do "só visual", e a publicação passa a exigir o `load-test` verde do SHA (§3.2).
- **Jurídico:** as caixas de aceite do convite e do novo aceite (§2) mudam o que a pessoa declara.
