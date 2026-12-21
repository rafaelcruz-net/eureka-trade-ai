# Catálogo de componentes: fidelidade do app web ao canvas

Entradas: `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md`, `inception/practices-discovery/team-practices.md` e a base de conhecimento do código (`codekb/eureka-trader-ai/architecture.md` e `component-inventory.md`), mais as respostas de `domain-design-questions.md`. O catálogo lista só os componentes que este intent toca; os demais módulos do backend e o `apps/admin` continuam como estão (o admin só ganha as linhas de paridade do tema e a cópia da fonte, sem mudar o visual).

```yaml
components:
  - name: WebTheme
    summary: Arquivo de tema do app com as duas paletas e os valores do canvas
    behaviour: >
      Declara como variáveis CSS os papéis de cor das duas paletas, a cor de link, as sombras, os raios, a escala
      tipográfica e as medidas que se repetem entre telas, ligados ao Tailwind pelo @theme. Toda variável nova entra
      com a mesma linha no tema do admin; nenhuma variável usada pelo admin muda de valor; um valor diferente vira
      variável nova. O globals.css fica só com a entrada do Tailwind, o tema e a base de html, body e foco visível.
      Contraste de 4,5:1 no texto e 3:1 em borda e foco, nas duas paletas. Fontes só por arquivos WOFF2 locais,
      inclusive a Plus Jakarta Sans 500, que o admin copia mas não carrega.
    responsibilities:
      - Paletas clara e escura e a cor de link
      - Sombras, raios, escala tipográfica e medidas do canvas
      - Base mínima do globals.css e as fontes locais
    depends_on: []
    dependents:
      - component: WebUiKit
        interaction: usa as variáveis do tema nas classes dos componentes
    external_dependencies: []
    entities:
      - name: DesignToken
        identifier: name
        attributes: [name, lightValue, darkValue, sharedWithAdmin]
  - name: WebUiKit
    summary: Componentes copiados de src/components/ui no visual do canvas
    behaviour: >
      Botão em pílula (principal 700, secundário com borda, discreto), link com aparência de botão nunca sublinhado,
      cartão, cartão grande com sombra, selo de seis variantes, campo de 44 px, tabela, aviso, segmentado, opção em
      cartão, etapas e diálogo. Muda nos dois apps só onde o admin fica igual; variante só do app fica em arquivo só do
      app, numa lista fechada do teste de paridade. Sem estilo inline, sem texto próprio e sem formatar valores.
    responsibilities:
      - Componentes de interface no visual do canvas
      - Variantes só do app em arquivos próprios
    depends_on:
      - component: WebTheme
        interaction: lê as variáveis do tema
        style: sync
    dependents:
      - component: WebShell
        interaction: monta o menu e o topo
      - component: WebPublicScreens
        interaction: monta as telas sem login
      - component: WebDashboard
        interaction: monta o painel
      - component: WebScanner
        interaction: monta o scanner
      - component: WebBots
        interaction: monta as telas de bots
      - component: WebPnl
        interaction: monta a tela de P&L
      - component: WebAccount
        interaction: monta a conta
      - component: WebReal
        interaction: monta as telas do REAL
    external_dependencies: []
    entities: []
  - name: WebShell
    summary: Moldura das telas com login (menu WebNav e topo WebTop)
    behaviour: >
      Menu com logo, itens com ícone e item ativo; abaixo de 1280 px vira painel lateral. Topo com o h1 da tela, o selo
      do modo da prancheta (painel com PAPER e REAL; telas do PAPER com MODO PAPER (simulado); telas do REAL com REAL;
      scanner, conta e demais sem selo) e as ações Tema escuro, Enviar feedback, carteira e Sair; no scanner, só Tema
      escuro e a carteira.
    responsibilities:
      - Menu, topo e selo do modo por tela
      - Troca de tema guardada no aparelho
    depends_on:
      - component: WebUiKit
        interaction: usa botão, selo e chip
        style: sync
    dependents:
      - component: WebDashboard
        interaction: envolve o painel
      - component: WebScanner
        interaction: envolve o scanner
      - component: WebBots
        interaction: envolve as telas de bots
      - component: WebPnl
        interaction: envolve a tela de P&L
      - component: WebAccount
        interaction: envolve a conta
      - component: WebReal
        interaction: envolve as telas do REAL
    external_dependencies: []
    entities: []
  - name: WebPublicScreens
    summary: Entrada, convite, novo aceite, termos, privacidade e página não encontrada
    behaviour: >
      Seguem as pranchetas Entrar, WebConvite, WebNovoAceite e WebTermos. A entrada mostra a frase de aceite como
      informação, com os dois links; o login não registra aceite; o aceite continua explícito no convite e no novo
      aceite.
    responsibilities:
      - Telas sem login no visual do canvas
    depends_on:
      - component: WebUiKit
        interaction: usa os componentes do kit
        style: sync
    dependents:
      - component: CapturesSuite
        interaction: fotografa as telas
    external_dependencies: []
    entities: []
  - name: WebDashboard
    summary: Painel (Main e PainelEscuro)
    behaviour: >
      Cartões de saldo por modo, nunca somados; gráfico do P&L PAPER; Do scanner; Seus bots com a coluna Última ordem,
      que mostra data e hora no fuso do usuário ou desconhecido. Estados de carregando, vazio e erro por cartão.
    responsibilities:
      - Painel no visual do canvas e a coluna Última ordem
    depends_on:
      - component: WebShell
        interaction: moldura
        style: sync
      - component: WebUiKit
        interaction: componentes
        style: sync
      - component: BotsModule
        interaction: lê a lista de bots com a última ordem
        style: sync
      - component: PnlModule
        interaction: lê os saldos e o P&L PAPER
        style: sync
    dependents:
      - component: CapturesSuite
        interaction: fotografa o painel
    external_dependencies: []
    entities: []
  - name: WebScanner
    summary: Scanner (Scanner e ScannerEscuro)
    behaviour: >
      Filtros, tabela de 7 colunas com cabeçalho sem maiúsculas, detalhe ao lado; busca, desconhecido e estados como
      hoje, no visual da prancheta. Lê a lista do scanner pela rota de hoje, que não muda.
    responsibilities:
      - Scanner no visual do canvas
    depends_on:
      - component: WebShell
        interaction: moldura
        style: sync
      - component: WebUiKit
        interaction: componentes
        style: sync
    dependents:
      - component: CapturesSuite
        interaction: fotografa o scanner
    external_dependencies: []
    entities: []
  - name: WebBots
    summary: Lista de bots, novo bot e detalhe do bot
    behaviour: >
      Seguem WebBots, WebBotNovo e WebBot; diálogos de excluir e encerrar no padrão do diálogo de WebRealModo; controles
      dirigidos por testes continuam nativos.
    responsibilities:
      - Telas de bots no visual do canvas
    depends_on:
      - component: WebShell
        interaction: moldura
        style: sync
      - component: WebUiKit
        interaction: componentes
        style: sync
      - component: BotsModule
        interaction: lê e muda bots pelas rotas de hoje
        style: sync
    dependents:
      - component: CapturesSuite
        interaction: fotografa as telas de bots
    external_dependencies: []
    entities: []
  - name: WebPnl
    summary: Tela de P&L PAPER (WebPnl) com a comparação com o período anterior
    behaviour: >
      Períodos, caixa Comparar com o período anterior (ativa em Hoje e 7 dias; desligada em 30 dias e Tudo, com o texto
      de apoio), quatro números (só o Total do período mostra o anterior), P&L por bot e Ledger e conciliação.
    responsibilities:
      - Tela de P&L no visual do canvas e a comparação
    depends_on:
      - component: WebShell
        interaction: moldura
        style: sync
      - component: WebUiKit
        interaction: componentes
        style: sync
      - component: PnlModule
        interaction: lê o P&L e o total do período anterior
        style: sync
    dependents:
      - component: CapturesSuite
        interaction: fotografa o P&L
    external_dependencies: []
    entities: []
  - name: WebAccount
    summary: Conta e pedidos LGPD (WebConta)
    behaviour: Segue WebConta; os pedidos LGPD funcionam como hoje.
    responsibilities:
      - Conta no visual do canvas
    depends_on:
      - component: WebShell
        interaction: moldura
        style: sync
      - component: WebUiKit
        interaction: componentes
        style: sync
    dependents:
      - component: CapturesSuite
        interaction: fotografa a conta
    external_dependencies: []
    entities: []
  - name: WebReal
    summary: Telas do REAL (WebReal, WebRealAtivacao, WebRealSaque, WebRealModo, WebRealOrdens)
    behaviour: >
      Seguem as pranchetas do REAL; Sacar na cor principal (desvio do guia Estilo); o saque continua disponível nos mesmos
      casos de hoje e só para a carteira principal; valores do REAL formatados só por features/real/money.ts.
    responsibilities:
      - Telas do REAL no visual do canvas
    depends_on:
      - component: WebShell
        interaction: moldura
        style: sync
      - component: WebUiKit
        interaction: componentes
        style: sync
    dependents:
      - component: CapturesSuite
        interaction: fotografa as telas do REAL
    external_dependencies: []
    entities: []
  - name: CapturesSuite
    summary: Suíte do captures com o filtro de telas por parte
    behaviour: >
      Fotografa as telas nos dois temas, em 1280 px e 360 px, nos três motores; aceita a lista de telas da parte e grava
      no registro do intent; o run da B1 é completo (app e admin). O texto pronto do campo screens do captures.yml é
      entregue para o fundador aplicar. Só lê as telas.
    responsibilities:
      - Capturas por parte e a evidência da comparação
    depends_on:
      - component: WebPublicScreens
        interaction: abre as telas no navegador
        style: sync
      - component: WebDashboard
        interaction: abre o painel no navegador
        style: sync
      - component: WebScanner
        interaction: abre o scanner no navegador
        style: sync
      - component: WebBots
        interaction: abre as telas de bots no navegador
        style: sync
      - component: WebPnl
        interaction: abre o P&L no navegador
        style: sync
      - component: WebAccount
        interaction: abre a conta no navegador
        style: sync
      - component: WebReal
        interaction: abre as telas do REAL no navegador
        style: sync
    dependents: []
    external_dependencies:
      - name: GitHub Actions (workflow captures)
        kind: other
        purpose: roda a suíte e guarda as capturas
    entities:
      - name: CaptureRun
        identifier: runId
        attributes: [runId, part, screens, themes, commitSha]
  - name: BotsModule
    summary: Módulo bots do backend; a lista de bots ganha a última ordem de cada bot
    behaviour: >
      A resposta da lista de bots ganha o campo da última ordem: data e hora da última ordem do bot no próprio modo, ou
      unknown quando não há ordem. Para bot PAPER consulta o ledger; para bot REAL consulta a execução REAL; nunca cruza
      modos. Bot excluído não aparece, como hoje. Tenant do contexto de autenticação; bot de outra conta nunca aparece.
      Entra no contrato openapi-guest.yaml e no cenário de carga do painel.
    responsibilities:
      - Última ordem por bot, no próprio modo
    depends_on:
      - component: LedgerModule
        interaction: data da última ordem PAPER de cada bot, pela interface pública
        style: sync
      - component: RealExecutionModule
        interaction: data da última ordem REAL de cada bot, pela interface pública
        style: sync
    dependents:
      - component: WebDashboard
        interaction: lista de bots com a última ordem
      - component: WebBots
        interaction: telas de bots
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: bots da conta
    entities:
      - name: Bot
        identifier: botId
        attributes: [botId, tenantId, mode, status, lastOrderAt]
  - name: LedgerModule
    summary: Módulo ledger; expõe a data da última ordem PAPER por bot
    behaviour: Leitura nova na interface pública, só leitura, filtrada pelo tenant; o ledger continua append-only.
    responsibilities:
      - Data da última ordem PAPER por bot
    depends_on: []
    dependents:
      - component: BotsModule
        interaction: última ordem PAPER
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: lançamentos do ledger PAPER
    entities:
      - name: PaperFill
        identifier: fillId
        attributes: [fillId, tenantId, botId, executedAt]
        references:
          - entity: Bot
            owned_by: BotsModule
            relationship: cada execução PAPER pertence a um bot
  - name: RealExecutionModule
    summary: Módulo de execução REAL; expõe a data da última ordem REAL por bot
    behaviour: Leitura nova na interface pública, só leitura, filtrada pelo tenant; não assina nem envia nada.
    responsibilities:
      - Data da última ordem REAL por bot
    depends_on: []
    dependents:
      - component: BotsModule
        interaction: última ordem REAL
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: ordens REAL
    entities:
      - name: RealOrder
        identifier: orderId
        attributes: [orderId, tenantId, botId, createdAt]
        references:
          - entity: Bot
            owned_by: BotsModule
            relationship: cada ordem REAL pertence a um bot
  - name: PnlModule
    summary: Módulo pnl; a rota do P&L ganha o total do período anterior
    behaviour: >
      Parâmetro opcional na rota do P&L para o período anterior, só PAPER, só Hoje e 7 dias. Hoje compara com o mesmo
      trecho de ontem; 7 dias com as 168 horas anteriores; cortes no fuso do usuário. Calcula o total do período anterior
      a partir dos retratos horários, em decimal exato; uma hora sem retrato ou com retrato unknown deixa o anterior
      unknown, nunca zero. Nunca soma modos. Tenant do contexto. Testes de resultado conhecido antes do código.
    responsibilities:
      - Total do período anterior a partir dos retratos horários
    depends_on: []
    dependents:
      - component: WebDashboard
        interaction: saldos e gráfico do P&L
      - component: WebPnl
        interaction: P&L e total do período anterior
    external_dependencies:
      - name: PostgreSQL
        kind: database
        purpose: retratos horários do P&L PAPER
    entities:
      - name: PaperPnlHourlySnapshot
        identifier: snapshotId
        attributes: [snapshotId, tenantId, hourUtc, totalPnl]
```

## Component Diagram

```mermaid
graph TD
  WebUiKit -->|variáveis| WebTheme
  WebShell -->|componentes| WebUiKit
  WebPublicScreens -->|componentes| WebUiKit
  WebDashboard -->|moldura| WebShell
  WebDashboard -->|componentes| WebUiKit
  WebDashboard -->|lista de bots| BotsModule
  WebDashboard -->|saldos e P&L| PnlModule
  WebScanner -->|moldura| WebShell
  WebScanner -->|componentes| WebUiKit
  WebBots -->|moldura| WebShell
  WebBots -->|componentes| WebUiKit
  WebBots -->|bots| BotsModule
  WebPnl -->|moldura| WebShell
  WebPnl -->|componentes| WebUiKit
  WebPnl -->|P&L e anterior| PnlModule
  WebAccount -->|moldura| WebShell
  WebAccount -->|componentes| WebUiKit
  WebReal -->|moldura| WebShell
  WebReal -->|componentes| WebUiKit
  CapturesSuite -->|fotografa| WebPublicScreens
  CapturesSuite -->|fotografa| WebDashboard
  CapturesSuite -->|fotografa| WebScanner
  CapturesSuite -->|fotografa| WebBots
  CapturesSuite -->|fotografa| WebPnl
  CapturesSuite -->|fotografa| WebAccount
  CapturesSuite -->|fotografa| WebReal
  BotsModule -->|última ordem PAPER| LedgerModule
  BotsModule -->|última ordem REAL| RealExecutionModule
```

Texto: o tema alimenta o kit; o kit alimenta a moldura e as telas; as telas com login usam a moldura; o painel e as telas de bots leem o módulo `bots`, que pergunta a última ordem ao `ledger` (PAPER) e à execução REAL; o painel e o P&L leem o módulo `pnl`; a suíte do `captures` só abre as telas.

## Component Summary

| Component | Purpose | Depends On | Dependents | Entities Owned |
|---|---|---|---|---|
| WebTheme | Paletas e valores do canvas | — | WebUiKit | DesignToken |
| WebUiKit | Kit no visual do canvas | WebTheme | WebShell, WebPublicScreens, WebDashboard, WebScanner, WebBots, WebPnl, WebAccount, WebReal | — |
| WebShell | Menu e topo | WebUiKit | WebDashboard, WebScanner, WebBots, WebPnl, WebAccount, WebReal | — |
| WebPublicScreens | Telas sem login | WebUiKit | CapturesSuite | — |
| WebDashboard | Painel | WebShell, WebUiKit, BotsModule, PnlModule | CapturesSuite | — |
| WebScanner | Scanner | WebShell, WebUiKit | CapturesSuite | — |
| WebBots | Telas de bots | WebShell, WebUiKit, BotsModule | CapturesSuite | — |
| WebPnl | P&L e comparação | WebShell, WebUiKit, PnlModule | CapturesSuite | — |
| WebAccount | Conta | WebShell, WebUiKit | CapturesSuite | — |
| WebReal | Telas do REAL | WebShell, WebUiKit | CapturesSuite | — |
| CapturesSuite | Capturas por parte | as telas | — | CaptureRun |
| BotsModule | Última ordem na lista de bots | LedgerModule, RealExecutionModule | WebDashboard, WebBots | Bot |
| LedgerModule | Última ordem PAPER | — | BotsModule | PaperFill |
| RealExecutionModule | Última ordem REAL | — | BotsModule | RealOrder |
| PnlModule | Total do período anterior | — | WebDashboard, WebPnl | PaperPnlHourlySnapshot |

## Entity Ownership

| Entity | Owning Component | Identifier | Attributes | References |
|---|---|---|---|---|
| DesignToken | WebTheme | name | name, lightValue, darkValue, sharedWithAdmin | — |
| CaptureRun | CapturesSuite | runId | runId, part, screens, themes, commitSha | — |
| Bot | BotsModule | botId | botId, tenantId, mode, status, lastOrderAt | — |
| PaperFill | LedgerModule | fillId | fillId, tenantId, botId, executedAt | Bot (BotsModule) |
| RealOrder | RealExecutionModule | orderId | orderId, tenantId, botId, createdAt | Bot (BotsModule) |
| PaperPnlHourlySnapshot | PnlModule | snapshotId | snapshotId, tenantId, hourUtc, totalPnl | — |

## External Dependencies

| Component | Dependency | Kind | Purpose |
|---|---|---|---|
| CapturesSuite | GitHub Actions (workflow captures) | other | roda a suíte e guarda as capturas |
| BotsModule | PostgreSQL | database | bots da conta |
| LedgerModule | PostgreSQL | database | lançamentos do ledger PAPER |
| RealExecutionModule | PostgreSQL | database | ordens REAL |
| PnlModule | PostgreSQL | database | retratos horários do P&L PAPER |

## Rationale

| Component | Por que é separado |
|---|---|
| WebTheme | Concentra todos os valores do canvas num lugar só e carrega a paridade com o admin |
| WebUiKit | Compartilhado com o admin; muda num ritmo diferente das telas |
| WebShell | Aparece em todas as telas com login; o selo e as ações mudam por tela |
| WebPublicScreens a WebReal | Uma área do app por componente, uma parte do intent por grupo, como nas pranchetas |
| CapturesSuite | Evidência da comparação; não é código de produção |
| BotsModule, LedgerModule, RealExecutionModule | Cada modo tem um dono das ordens; o `bots` junta sem cruzar modos e sem ler tabela de outro módulo |
| PnlModule | Dono dos retratos horários; o cálculo financeiro fica no núcleo, com testes antes do código |

Uma só decomposição é viável do lado do app (as camadas que o código já tem); do lado da API, as alternativas rejeitadas estão em `decisions.md`.
