# Componentes de interface — U5 `u5-admin`

Base: `functional-spec.md` e `rules.md` desta pasta, as 20 pranchetas `Admin*`, `inception/contract-design/contract-summary.md` (C4: `AdminShell` com `title`, `titleId`, `titleTag`, `focusTitleKey`; `PageHeading` e `NavItem` iguais nos dois apps; C5: catálogos do admin) e o código de `apps/admin/src` no commit `c5ec61a` [desc] [scope] [Q1].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Hierarquia

```text
AdminSessionGate (U1) — carregando | AdminSignIn | RestrictedAccess | tela
├── AdminSignIn (F1)                       → AdminEntryHeader + cartão + WalletButtons (Q2)
├── AdminShell → AdminLayout (U1: menu, topo com o único h1, nota ligada ao h1, KillSwitchBanner, main, SiteFooter)
│   ├── SystemStatusPage (A01)             → StatusHeader, StatusCard ×4, StatusGroup ×3
│   ├── InvitesPage (A02)                  → tabela + IssueInviteDialog, RevokeInviteDialog
│   ├── FeedbackListPage (A03)             → FeedbackCard ×N + "Carregar mais"
│   ├── DefaultFilterPage (A04)            → form (cabeçalho com a versão vigente) + History + ConfirmDialog
│   ├── BetaGoalsPage (A05)                → GoalCard ×3 + nota + tabela de convidados
│   ├── KillSwitchPage (A06)               → cartão do estado + KillSwitchDialog
│   ├── AdminDataRequestList (A07)         → barra (Situação, Registrar) + tabela
│   ├── RegisterEmailRequestForm (A08)     → BackLink + formulário
│   ├── AdminDataRequestDetail (A09)       → BackLink + "Dados do pedido" + controles de LGPD de hoje (desvio nº 41) + AnonymizeAccountDialog
│   └── RealSection (A10–A15)              → RealTabs ("Áreas do REAL") + tela
│       ├── RealUsersScreen, RealUserDetailScreen
│       ├── RealTokensScreen, RealKillSwitchScreen (Q10)
│       └── RealDivergencesScreen, RealRestoreScreen
└── LegalPageView (A16, A17; sem portão) → AdminEntryHeader + LegalTabs (Q6) + LegalDocument + SiteFooter
Peças comuns: PageHeading (kit, com describedBy), RealLabel, Badge, TableScroll, screen-classes.ts, AdminActionDialog
```

## Componentes novos

### LegalTabs — BR11.2

| Propriedade | Tipo | Uso |
|---|---|---|
| `current` | `'terms' \| 'privacy'` | o documento da página; o link dele leva `aria-current="page"` |
| `label` | `string` | o `aria-label` da `nav`, do catálogo legal ("Documentos") |

Dois links (`/termos`, `/privacidade`) com os textos do catálogo legal (`title.terms`, `title.privacy`), no visual de abas da prancheta `AdminTermos` (trilho em pílula, a atual na superfície do cartão, como as abas do REAL). Sem estado, sem `style`, sem texto próprio. Fica em `features/legal`.

### StatusCard e StatusGroup — BR3.2 a BR3.5

| Propriedade | Tipo | Uso |
|---|---|---|
| `label` | `string` | o h2 da parte, do catálogo |
| `part` | `Part` | o status e o valor que a API manda |
| `testId` | `string` | o `data-testid` de hoje (`status-guests` etc.) |
| `children` | `(value) => ReactNode` | o valor conhecido (número grande, selo ou linhas) |

Os dois são uma `section` HTML comum com `aria-labelledby` no h2 e o atributo `data-state="known|unknown"`; nunca um componente do Radix. O cartão (raio de 20 px, padding de 20 px) tem o h2 de 14 px na cor discreta e o valor grande; o grupo tem o h2 de 16 px e uma linha por contagem, o rótulo à esquerda e o número à direita, na JetBrains Mono. A parte desconhecida desenha "desconhecido" (20 px, cor discreta) e o motivo (13 px) abaixo, sem "?" e sem parênteses. Substituem o `Item` de hoje e ficam no próprio `SystemStatusPage.tsx`.

### FeedbackCard — BR5.1

Um `article` (`feedback-item-<id>`) com a linha de metadados ("Tela <tela>", "Tenant: <nome>", "em <data e hora>", 13 px, cor discreta, separados por espaço) e o comentário (`feedback-text`) como texto puro com `whitespace-pre-wrap`. A lista (`feedback-list`) é um `ul` de cartões (lista sem marcador, 16 px entre eles). Fica no próprio `FeedbackListPage.tsx`.

### BackLink — BR9.2, BR9.3

Link "← Voltar para os pedidos" com o ícone `ArrowLeft` do `lucide-react` (`aria-hidden`) antes do texto do catálogo (`dataRequests.back`); o nome acessível continua "Voltar para os pedidos". Mantém `data-request-back` no detalhe; no registro, ganha `data-request-new-back`. Fica em `features/data-requests`.

## Componentes que mudam

### PageHeading (kit, os dois apps) — BR1.4, BR12.10

Ganha a propriedade opcional `describedBy?: string`, escrita em `aria-describedby` no h1. Mesmo código nos dois apps (paridade); sem a propriedade, nada muda. Teste novo no `page-heading.test.tsx` dos dois apps.

### AdminLayout — BR1.1, BR1.4, BR1.6

| Parte | Mudança |
|---|---|
| linha do h1 | sai o `span` "Administração" (`admin-area`), Q1; o h1 recebe `describedBy` com o id da nota |
| nota fixa | o `p` `admin-no-personal-data` ganha o id `admin-no-personal-data-note` e passa a 13 px, logo abaixo da linha do h1 |
| `main` | máximo de 1180 px (hoje 1200 px) |
| menu, topo, aviso, rodapé | sem mudança (U1) |

### AdminSignIn — BR2.1 a BR2.4

| Parte | Mudança |
|---|---|
| lista das carteiras | sempre "Conectar Phantom" e "Conectar Solflare", nessa ordem, a partir de uma lista fixa (`PHANTOM`, `SOLFLARE`) cruzada com as carteiras encontradas; o botão de carteira não encontrada põe o estado `noWallet` e `aria-describedby="admin-sign-in-no-wallet"` |
| aviso sem carteira | `role="status"`, `id` e `data-testid` `admin-sign-in-no-wallet`; aparece sem nenhuma carteira ou depois do clique num botão sem carteira |
| aviso com o escudo | ícone `ShieldCheck` (`aria-hidden`) no lugar da borda de aviso; "Nunca pedimos frase secreta nem chave privada." (Q3, B) |
| abertura | "Conecte a carteira de administrador e assine uma mensagem para entrar." (Q3, B) |

Estado novo: `noWallet: boolean`. Nenhuma chamada nova.

### SystemStatusPage — BR3.1 a BR3.5

| Parte | Mudança |
|---|---|
| cabeçalho | `system-status-updated` à esquerda e `system-status-refresh` à direita, na mesma linha |
| partes | `dl` com sete `Item` vira quatro `StatusCard` (guests, kill switch, rejected, audit outbox) e três `StatusGroup` (invites, bots, sources) |
| `countList` | sai; cada contagem vira uma linha rótulo e número |
| fontes | nome; abaixo "simulada · última coleta às <hora>" (`status.simulated` + `status.sourceUpdated`), ou só a coleta, ou "nenhuma coleta ainda"; o selo à direita |

### InvitesPage — BR4.1

`section` com `aria-label` "Lista de convites"; `TableScroll` com o rótulo "Tabela de convites"; "+ Emitir convite" à direita. Datas como hoje (Q4).

### FeedbackListPage — BR5.1

A `Table` e o `TableScroll` saem, e com eles o `data-testid` `feedback-scroll`; `FeedbackCard` por comentário, na lista `feedback-list`; o conteúdo limitado a 960 px.

### DefaultFilterPage — BR6.1 a BR6.4

| Parte | Mudança |
|---|---|
| cabeçalho do formulário | h2 "Nova versão" e, à direita, "Versão vigente: N" (`defaultFilter.currentTitle`, com `data-testid` `default-filter-current`) |
| rótulo de cada campo | o rótulo de hoje e, num `span` de cor discreta, o operador entre parênteses (`defaultFilter.operators`); o nome acessível passa a incluir o operador |
| histórico | "vigente" num selo neutro ao lado do número, no lugar de " (vigente)"; formulário e histórico um abaixo do outro |
| `CurrentVersion` e aviso fixo | saem (Q8, C); o `text.nextCycle` continua só dentro do `ConfirmDialog` |

### BetaGoalsPage — BR7.1, BR7.2

`Indicator`: h2 no lugar do h3; ordem nome, razão (30 px, 700), "Parcela · Meta" numa linha, selo; "Ainda no prazo: N" quando vem. A nota sem a borda de aviso.

### KillSwitchPage — BR8.1

`section` com `aria-label` "Estado do kill switch"; o selo de destaque passa a conter "Estado: DESLIGADO" ou "Estado: ACIONADO" inteiro (`killSwitch.state(...)`); o resto como hoje. `KillSwitchDialog`: o contador na mesma linha da ajuda, separado por " · ".

### AdminDataRequestList — BR9.1

A primeira linha passa a ter o `select` "Situação" antes do link "Registrar pedido…" no HTML (o link à direita); `section` "Lista de pedidos"; `TableScroll` "Tabela de pedidos"; o último cabeçalho passa de "Abrir" (`sr-only`) a "Ações" visível (`dataRequests.columns.actions`).

### AdminDataRequestDetail, RegisterEmailRequestForm, AnonymizeAccountDialog — BR9.2 a BR9.5

| Parte | Mudança |
|---|---|
| detalhe | `BackLink`; `section` "Dados do pedido" com a linha de selos (situação, `DeadlineAlert` em selo, identidade com o ícone `Check` `aria-hidden`), a lista Conta ligada, Recebido em e Prazo, "Texto do pedido", "Resposta", "Concluir" e "Recusar"; os controles de LGPD de hoje depois, em cartões de `Estilo` (Q9, B; desvio nº 41) |
| registro | `BackLink`; E-mail do titular e Recebido em lado a lado a partir de 768 px; sai o `p` da ajuda do identificador e o `aria-describedby` dele (Q9, B); o conteúdo limitado a 760 px |
| diálogo da anonimização | h2, a frase curta "A anonimização não pode ser desfeita." (`p` com `anonymize-dialog-irreversible`; complemento da Q9, amplia o desvio nº 41), h3 "O que fica…" (`anonymize-dialog-kept`), a confirmação e as ações; saem o resto da abertura, o h3 "O que sai" e a lista `anonymize-dialog-removed` (Q9, B) |

### RealSection, RealLabel — BR1.2, BR1.3

`RealLabel`: o `span` com "◆" sai; fica `adminRealMessages.badge`. A `nav` das abas passa a `aria-label` "Áreas do REAL" (`adminRealMessages.tabsLabel`, novo). `RealSection` aceita um elemento opcional `actions`, desenhado à direita das abas na mesma linha (usado só pelos Tokens bloqueados).

### Telas do REAL — BR10.1 a BR10.8

| Tela | Mudança |
|---|---|
| `RealUsersScreen` | `section` "Usuários do REAL"; `TableScroll` "Tabela de usuários do REAL"; Divergência "Aberta" na cor de erro ou "—" (Q11, A) |
| `RealUserDetailScreen` | `section` "Dados do usuário" com a lista e "Ações" (Liberar, Baixar teto, Desligar REAL); depois `section` "Ordens recentes"; lado e estado por `adminRealMessages.sides` e `orderStates` (Q7); a data de efeito da liberação continua depois do selo (Q12, A; desvio nº 42) |
| `RealTokensScreen` | "+ Bloquear token" em `actions` da `RealSection`; `section` "Tokens bloqueados"; `TableScroll` "Tabela de tokens bloqueados"; a frase `tokens.effectOnScreen` abaixo da tabela |
| `RealKillSwitchScreen` | a frase da separação com aspas curvas; dois cartões (estado; "O que muda" com os dois efeitos); o campo do motivo (`admin-real-kill-switch-reason`, estado da tela `reason`) no cartão "O que muda", com o contador e o erro (`admin-real-kill-switch-reason-error`) ligados por `aria-describedby`; o botão roda o `reasonProblem` antes de abrir e passa `reasonText={reason}` à confirmação; o `submit` do `useAdminAction` recebe `{ reason: reasonText.trim(), activate }`, a mesma rota e a mesma chave numa nova tentativa; depois do sucesso o campo é limpo, depois de Cancelar, Esc ou erro mantém o texto (Q10, A) |
| `AdminActionDialog` | propriedade opcional `reasonText?: string` (Q10, A). Com ela: não desenha o campo nem usa o estado interno do motivo; mostra o motivo como texto (`<testId>-reason-text`); roda o `reasonProblem` de hoje sobre `reasonText` antes de `onSubmit` e, com problema, deixa "Confirmar" desabilitado com o erro em texto, sem envio; envia exatamente `reasonText.trim()`. Sem ela (liberar, desligar REAL, baixar teto, bloquear e desbloquear token, compensar, restaurar), como hoje, com o campo no diálogo |
| `RealDivergencesScreen` | colunas Carteira do bot, Aberta em, Medida, Estado, Ações; `section` "Divergências"; `TableScroll` "Tabela de divergências" |
| `RealRestoreScreen` | `section` "Restauração"; a frase `restore.effect` também na tela, abaixo da explicação |

### LegalPageView — BR11.1 a BR11.3

`LegalTabs` entre o cabeçalho e o documento; o `main` passa a 960 px (hoje `max-w-6xl`); o documento e os estados sem mudança.

## Validação dos formulários

| Campo | Regra (sem mudança) | Mensagem (catálogo de hoje) |
|---|---|---|
| Tenant, Validade (horas) | tenant ativo; 1 a 720 horas | `invites.tenantRequired`, `invites.validityInvalid` |
| Motivo (kill switch geral) | 1 a 500 caracteres | `killSwitch.reasonEmpty`, `killSwitch.reasonTooLong` |
| Motivo (ações do REAL; o do kill switch REAL na tela, Q10 A) | 1 a 500 caracteres | `adminRealMessages.reason.empty`, `.tooLong` |
| Campos do filtro padrão | número sem sinal, inteiro onde pede, piso e teto do servidor | `defaultFilter.invalidNumber`, `.wholeNumber`, `.belowMinimum`, `.aboveMaximum` |
| Registro por e-mail | tipo, texto até 1.000, e-mail válido, data não futura, conta existente | `dataRequests.form.*` |
| Novo teto em SOL (admin) | `parseSol` do admin, menor que o atual, até 9 casas | `detail.capInvalid` |
| Mint a bloquear | endereço Base58 válido | `tokens.mintInvalid` |
| Confirmação da anonimização | exatamente ANONIMIZAR | `anonymization.disabledReason` |

## Integração com a API

Nenhuma chamada nova, retirada ou alterada. As telas continuam usando o cliente de `lib/api` com as mesmas leituras e escritas de hoje (estado do sistema, convites, feedback, kill switch, filtro padrão, metas, pedidos de titular, anonimização, documentos legais e as rotas `/api/v1/admin/real/*`), com as mesmas `Idempotency-Key`. Os tipos continuam gerados do `openapi-admin.yaml`.

## Textos novos no catálogo do admin

| Catálogo e chave (sugestão) | Texto | Origem |
|---|---|---|
| `messages.invites.listLabel` | "Lista de convites" | `AdminConvites` |
| `messages.invites.tableLabel` | "Tabela de convites" | `AdminConvites` |
| `messages.dataRequests.listLabel` | "Lista de pedidos" | `AdminPedidos` |
| `messages.dataRequests.tableLabel` | "Tabela de pedidos" | `AdminPedidos` |
| `messages.dataRequests.columns.actions` | "Ações" | `AdminPedidos` (Q5) |
| `messages.dataRequests.detailLabel` | "Dados do pedido" | `AdminPedido` |
| `messages.killSwitch.stateLabel` | "Estado do kill switch" | `AdminKillSwitch` |
| `adminRealMessages.tabsLabel` | "Áreas do REAL" | `AdminRealTabs` |
| `adminRealMessages.users.listLabel`, `.tableLabel` | "Usuários do REAL", "Tabela de usuários do REAL" | `AdminRealUsuarios` |
| `adminRealMessages.users.divergenceOpen` | "Aberta" | `AdminRealUsuarios` (Q11, A) |
| `adminRealMessages.detail.dataLabel` | "Dados do usuário" | `AdminRealUsuario` |
| `adminRealMessages.sides`, `.orderStates` | "Compra", "Venda"; "Proposta", "Cotada", "Assinada", "Enviada", "Confirmada", "Falhou", "Em conferência", "Cancelada" | `AdminRealUsuario` (Q7) |
| `adminRealMessages.release.ACTIVE` | "Vigente" (no lugar de "Ativa") | FR22.1 |
| `adminRealMessages.tokens.listLabel`, `.tableLabel` | "Tokens bloqueados", "Tabela de tokens bloqueados" | `AdminRealTokens` |
| `adminRealMessages.tokens.effectOnScreen` | "Nenhuma carteira do bot compra um token bloqueado a partir do registro." | `AdminRealTokens` (FR22) |
| `adminRealMessages.killSwitch.stateLabel`, `.effectLabel`, `.whatChanges` | "Estado do kill switch REAL", "Efeito", "O que muda" | `AdminRealKillSwitch` |
| `adminRealMessages.killSwitch.onLine`, `.offLine` | "Ligado: novas ordens REAL bloqueadas para todos; saques liberados.", "Desligado: as carteiras do bot voltam a poder operar; nenhum bot é religado sozinho." | `AdminRealKillSwitch` (as palavras "Ligado:" e "Desligado:" em negrito) |
| `adminRealMessages.killSwitch.offState` | "As carteiras do bot podem operar." | `AdminRealKillSwitch` (Q10, A) |
| `adminRealMessages.killSwitch.separate` | "Este é o kill switch das carteiras do bot (REAL). O do PAPER fica em “Kill switch”." (aspas curvas) | `AdminRealKillSwitch` |
| `adminRealMessages.divergences.columns.state` | "Estado" (no lugar de "Situação") | `AdminRealDivergencias` |
| `adminRealMessages.divergences.listLabel`, `.tableLabel` | "Divergências", "Tabela de divergências" | `AdminRealDivergencias` |
| `legalMessages.tabsLabel` | "Documentos" | `AdminTermos` (Q6) |
| `messages.signIn.intro` | "Conecte a carteira de administrador e assine uma mensagem para entrar." (no lugar do texto de hoje) | `AdminEntrar` (Q3, B) |
| `messages.dataRequests.anonymization.irreversible` | "A anonimização não pode ser desfeita." (no lugar da abertura de hoje) | complemento da Q9 (fundador, 2026-12-15; desvio nº 41) |
| `messages.signIn.neverAskSecret` | "Nunca pedimos frase secreta nem chave privada." (no lugar do texto de hoje) | `AdminEntrar` (Q3, B) |

Saem do catálogo, sem uso: `messages.feedback.columns` (a tabela do feedback sai), `adminRealMessages.users.divergences` (Q11, A), `messages.dataRequests.form.userIdHelp` e `messages.dataRequests.anonymization.intro`, `.removedTitle` e `.removed` (Q9, B; a frase de irreversibilidade passa à chave nova `anonymization.irreversible`, pelo complemento da Q9). O `messages.defaultFilter.nextCycle` fica, usado só no diálogo de afrouxamento (Q8, C).

## Assumptions & Open Questions

- Os nomes das chaves e dos componentes novos são sugestões; a geração de código pode escolher outros, desde que os textos fiquem nos três catálogos do admin e o kit fique igual nos dois apps.
- O `describedBy` do `PageHeading` e o `actions` do `RealSection` são acréscimos opcionais; o primeiro alcança o contrato C4 (dono U1) sem mudar nenhuma tela do web.
