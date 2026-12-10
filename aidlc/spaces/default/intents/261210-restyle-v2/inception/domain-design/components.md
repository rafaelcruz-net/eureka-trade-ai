# Componentes — Reestilização v2

Base: `inception/requirements-analysis/requirements.md` (FR1 a FR11, NFR1 a NFR13), `inception/user-stories/stories.md` (US1.1 a US5.1), `inception/refined-mockups/interaction-spec.md` e `design-system-mapping.md`, `domain-design-questions.md` (Q1 a Q3), `inception/practices-discovery/team-practices.md` (Code Style) e a base de conhecimento do código (`architecture.md`, `component-inventory.md`: `web-shell`, `web-styles`, `web-ui-kit`, `admin-app`, `admin-styles`, `admin-ui-kit`).

Estes são os blocos de código que esta reestilização escreve ou muda, todos nos dois apps Next.js. A API, o worker, o TxSigner e o banco não mudam. Eles aparecem só como dependência externa das telas, que continuam chamando a API de hoje sem rota nem contrato novo. A topologia (quais blocos vão em qual Unit) é decidida na geração de Units.

O tema, o kit, o script e o botão existem como uma cópia em cada app, com o mesmo código e um teste de paridade (`team-practices.md`, "Tailwind CSS e shadcn/ui", "Paridade do tema e do kit"). Cada componente abaixo é a unidade lógica; as duas cópias são o mesmo componente.

```yaml
components:
  - name: ThemeTokens
    summary: As duas paletas (clara e escura), as fontes, os raios e os espaçamentos do canvas, num arquivo de tema por app.
    behaviour: >
      Declara a paleta clara no bloco padrão e a escura num segundo bloco ativado por um seletor no <html>,
      com o mesmo conjunto de variáveis e o próprio color-scheme em cada uma. Liga as variáveis ao Tailwind
      pelo @theme. Nenhuma cor de tela fica fora daqui (a sobreposição dos diálogos e o ícone do app também).
      O admin difere só na cor de marca grafite. Todo par de texto passa de 4,5:1 e toda borda de controle e
      anel de foco passam de 3:1, nas duas paletas; uma cor reprovada é ajustada só aqui e vai ao fundador.
    responsibilities:
      - paletas clara e escura com os mesmos papéis de cor
      - variáveis de fonte (Plus Jakarta Sans e JetBrains Mono), raios e espaçamentos
      - cor de marca grafite do admin
      - base do teste de contraste e do teste de paridade entre paletas e entre apps
    depends_on: []
    dependents:
      - component: ThemeRuntime
        interaction: usa o seletor da paleta escura que o tema declara
      - component: UiKit
        interaction: os componentes leem as variáveis de cor, raio e fonte
      - component: CanvasCharts
        interaction: os gráficos leem as cores do tema
    external_dependencies:
      - name: Tailwind CSS v4 (@theme)
        kind: other
        purpose: gerar as classes a partir das variáveis do tema
      - name: next/font (Google Fonts servidas pelo app)
        kind: other
        purpose: servir a Plus Jakarta Sans e a JetBrains Mono pelo próprio site
    entities:
      - name: Palette
        identifier: name
        attributes: [name, colorRoles, colorScheme, brandColor]

  - name: ThemeRuntime
    summary: O único dono da escolha do tema; aplica o tema guardado antes da primeira pintura e troca o tema na hora.
    behaviour: >
      O script do <head> (ThemeScript, texto fixo, com o nonce da requisição) lê a escolha guardada no
      localStorage e põe o seletor do tema no <html> antes da primeira pintura. Sem escolha, com valor inválido
      ou ilegível, ou com o armazenamento bloqueado, não põe nada e vale o claro, sem erro na tela. A troca pelo
      botão aplica o tema na hora e grava a escolha; uma falha ao gravar não impede a troca na página atual.
      Só este componente conhece a chave e os valores aceitos. É o único arquivo com dangerouslySetInnerHTML,
      com a exceção da react/no-danger só para ele e um teste de guarda. Outra aba só segue a escolha quando
      carrega de novo. Nada vai à API, ao servidor ou ao banco.
    responsibilities:
      - ler e gravar a escolha do tema no navegador
      - aplicar o tema antes da primeira pintura, com o nonce
      - expor o estado do tema e a troca à moldura
    depends_on:
      - component: ThemeTokens
        interaction: aplica o seletor da paleta escura declarado no tema
        style: sync
    dependents:
      - component: WebShell
        interaction: o layout põe o ThemeScript no <head> e o botão chama a troca
      - component: AdminShell
        interaction: o layout põe o ThemeScript no <head> e o botão chama a troca
    external_dependencies:
      - name: localStorage do navegador
        kind: other
        purpose: guardar a escolha do tema por aparelho e por app
    entities:
      - name: ThemePreference
        identifier: storageKey
        attributes: [storageKey, value]
        references:
          - entity: Palette
            owned_by: ThemeTokens
            relationship: cada escolha guardada aponta para uma das duas paletas

  - name: UiKit
    summary: O kit de componentes copiado do shadcn/ui (botão, campo, cartão, selo, abas, diálogos, tabela) no estilo do canvas.
    behaviour: >
      Botões em pílula com 44 px, campos com raio de 12 px e 44 px, cartões com raio de 20 px e borda de 1 px
      sem sombra, diálogos com sombra suave e sobreposição do tema, abas em trilho. O selo tem seis variantes
      (paper, real, success, warning, error, neutral), sem ícone, com o texto do estado vindo do catálogo de
      mensagens; neutral cobre o unknown. Nenhum componente usa style=, gera <style> sem nonce, tem texto
      próprio ou formata valor. Os controles que os testes dirigem continuam nativos. O kit é igual nos dois
      apps e cada componente usado por uma tela tem testes.
    responsibilities:
      - componentes visuais do canvas nos dois temas
      - selo de seis variantes
      - paridade do kit entre os apps
    depends_on:
      - component: ThemeTokens
        interaction: lê as variáveis de cor, raio e fonte
        style: sync
    dependents:
      - component: WebShell
        interaction: monta a moldura com botões, painel e selo
      - component: AdminShell
        interaction: monta a moldura com botões, painel e selo
      - component: WebPaperScreens
        interaction: monta as telas do PAPER
      - component: WebRealScreens
        interaction: monta as telas do REAL
      - component: AdminScreens
        interaction: monta as telas do admin
    external_dependencies:
      - name: Radix UI, lucide-react, class-variance-authority, clsx, tailwind-merge
        kind: other
        purpose: primitivas acessíveis, ícones e variantes, já na lista fechada de pacotes
    entities:
      - name: BadgeVariant
        identifier: variant
        attributes: [variant, textColorRole, backgroundColorRole, meaning, size]
        references:
          - entity: Palette
            owned_by: ThemeTokens
            relationship: cada variante usa um par de cores de cada paleta

  - name: WebShell
    summary: A moldura do apps/web (leiaute raiz, menu lateral, topo, painel abaixo de 1280 px, aviso de computador) com o botão "Tema escuro".
    behaviour: >
      O layout raiz lê o x-nonce, carrega as fontes e põe o ThemeScript no <head>. O topo mostra o h1, o selo
      do modo, o botão "Tema escuro" (texto fixo, ícone aria-hidden, aria-pressed), "Enviar feedback", a
      carteira e "Sair"; nas telas sem sessão, o cabeçalho mostra a marca e o botão. A partir de 1280 px o
      menu lateral de 232 px fica fixo; abaixo, o menu vira painel e o aviso "feita para computador" aparece.
      Os data-testid, o aria-current e a ordem dos itens não mudam.
    responsibilities:
      - leiaute raiz, fontes e script do tema no web
      - menu, topo e botão "Tema escuro" do web
      - moldura abaixo de 1280 px e aviso de computador
    depends_on:
      - component: ThemeRuntime
        interaction: põe o script no <head> e liga o botão à troca
        style: sync
      - component: UiKit
        interaction: usa botões, painel e selo
        style: sync
    dependents:
      - component: WebPaperScreens
        interaction: as telas do PAPER rodam dentro da moldura
      - component: WebRealScreens
        interaction: as telas do REAL rodam dentro da moldura
    external_dependencies:
      - name: middleware.ts (CSP com nonce)
        kind: other
        purpose: entregar o nonce da requisição em x-nonce
    entities: []

  - name: AdminShell
    summary: A moldura do apps/admin (leiaute, menu, topo, entrada e acesso restrito) com o botão "Tema escuro" e a marca grafite.
    behaviour: >
      O layout do admin passa a ler o x-nonce e põe o ThemeScript no <head>. O topo leva o botão "Tema
      escuro" como no web. A marca e o anel de foco usam o grafite. AdminShell continua decidindo entre a
      entrada, o acesso restrito e o leiaute com menu. A CSP do admin não fica mais frouxa do que hoje.
    responsibilities:
      - leiaute, fontes e script do tema no admin
      - menu, topo e botão "Tema escuro" do admin
      - entrada e acesso restrito no visual novo
    depends_on:
      - component: ThemeRuntime
        interaction: põe o script no <head> e liga o botão à troca
        style: sync
      - component: UiKit
        interaction: usa botões, painel e selo
        style: sync
    dependents:
      - component: AdminScreens
        interaction: as telas do admin rodam dentro da moldura
    external_dependencies:
      - name: middleware.ts do admin (CSP)
        kind: other
        purpose: entregar o nonce da requisição em x-nonce
    entities: []

  - name: WebPaperScreens
    summary: As telas do convidado fora do REAL (entrar, painel, scanner, bots, resultado, conta, convite, novo aceite, termos, privacidade) no visual novo.
    behaviour: >
      Cada tela segue a prancheta do canvas, ou o guia de estilo quando não tem prancheta, nos dois temas,
      com o mesmo h1, as mesmas seções e a mesma ordem. Carregando, vazio, erro, não encontrado e unknown são
      estados distintos no guia de estilo. O dado ausente continua unknown, nunca zero; PAPER e REAL nunca
      são somados; nada rola para o lado em 360 px. Os specs da tela continuam verdes sem mudança.
    responsibilities:
      - telas W1 a W14 no visual novo
      - estados das telas pelo guia de estilo
      - uso dos gráficos do canvas onde a API entrega a série
    depends_on:
      - component: WebShell
        interaction: roda dentro da moldura
        style: sync
      - component: UiKit
        interaction: monta as telas com o kit
        style: sync
      - component: CanvasCharts
        interaction: mostra o gráfico do P&L no painel e a tendência no scanner, quando entram
        style: sync
    dependents: []
    external_dependencies:
      - name: API guest (apps/api, openapi-guest.yaml)
        kind: other
        purpose: os mesmos dados de hoje, sem rota nem contrato novo
    entities: []

  - name: WebRealScreens
    summary: As telas do REAL do convidado (visão geral, ativação, depósito e saque, modo, ordens) no visual novo.
    behaviour: >
      Cada tela segue a prancheta do canvas nos dois temas, com o h1 e o selo REAL de hoje. Os valores
      continuam formatados só pelo money.ts, em SOL, e nunca somados com o PAPER. O saque continua disponível
      com o kill switch acionado ou o REAL desligado. A rota /real/carteira continua só redirecionando. As
      regras do ESLint das pastas do REAL continuam (sem localStorage).
    responsibilities:
      - telas W15, W16 e W18 a W20 no visual novo
    depends_on:
      - component: WebShell
        interaction: roda dentro da moldura
        style: sync
      - component: UiKit
        interaction: monta as telas com o kit
        style: sync
    dependents: []
    external_dependencies:
      - name: API guest (rotas do REAL)
        kind: other
        purpose: os mesmos dados de hoje, sem rota nem contrato novo
    entities: []

  - name: AdminScreens
    summary: As telas do apps/admin (A1 a A17) no visual novo, com as abas do REAL.
    behaviour: >
      Cada tela segue a prancheta do canvas nos dois temas, com o h1 de hoje; as telas do REAL ganham as abas
      do canvas. O elemento data-state do estado do sistema continua próprio. Os textos legais não mudam.
      Nada rola para o lado em 360 px.
    responsibilities:
      - telas A1 a A17 no visual novo
    depends_on:
      - component: AdminShell
        interaction: roda dentro da moldura
        style: sync
      - component: UiKit
        interaction: monta as telas com o kit
        style: sync
    dependents: []
    external_dependencies:
      - name: API admin (apps/api, openapi-admin.yaml)
        kind: other
        purpose: os mesmos dados de hoje, sem rota nem contrato novo
    entities: []

  - name: CanvasCharts
    summary: Os gráficos do canvas (P&L no painel e tendência no scanner), usados só onde a API de hoje entrega a série.
    behaviour: >
      Desenha a série que a tela já recebe, sem pedir dado novo. Um ponto sem dado aparece como unknown, nunca
      como zero. A cor nunca é o único sinal: há rótulo ou legenda em texto. Não usa estilo inline; valores
      calculados viram atributos de SVG ou classes. Um gráfico que a API de hoje não alimenta não é usado e vai
      para a lista de um intent futuro.
    responsibilities:
      - gráfico do P&L do painel
      - tendência do scanner
    depends_on:
      - component: ThemeTokens
        interaction: lê as cores do tema
        style: sync
    dependents:
      - component: WebPaperScreens
        interaction: o painel e o scanner usam os gráficos
    external_dependencies: []
    entities: []
```

## Diagrama de componentes

```mermaid
graph LR
  ThemeRuntime -->|aplica o seletor| ThemeTokens
  UiKit -->|lê variáveis| ThemeTokens
  CanvasCharts -->|lê cores| ThemeTokens
  WebShell -->|script e troca| ThemeRuntime
  WebShell -->|kit| UiKit
  AdminShell -->|script e troca| ThemeRuntime
  AdminShell -->|kit| UiKit
  WebPaperScreens -->|moldura| WebShell
  WebPaperScreens -->|kit| UiKit
  WebPaperScreens -->|gráficos| CanvasCharts
  WebRealScreens -->|moldura| WebShell
  WebRealScreens -->|kit| UiKit
  AdminScreens -->|moldura| AdminShell
  AdminScreens -->|kit| UiKit
```

Em texto: o tema (ThemeTokens) não depende de nada. O ThemeRuntime, o UiKit e o CanvasCharts leem o tema. As duas molduras usam o ThemeRuntime e o UiKit. As telas usam a moldura do próprio app e o UiKit, e as telas do PAPER usam também os gráficos. O grafo não tem ciclo.

## Resumo dos componentes

| Componente | Propósito | Depende de | Dependentes | Entidades |
|---|---|---|---|---|
| ThemeTokens | paletas, fontes, raios, espaçamentos | — | ThemeRuntime, UiKit, CanvasCharts | Palette |
| ThemeRuntime | escolha do tema e aplicação antes da pintura | ThemeTokens | WebShell, AdminShell | ThemePreference |
| UiKit | kit visual e selo de seis variantes | ThemeTokens | WebShell, AdminShell, WebPaperScreens, WebRealScreens, AdminScreens | BadgeVariant |
| WebShell | moldura do web e botão do tema | ThemeRuntime, UiKit | WebPaperScreens, WebRealScreens | — |
| AdminShell | moldura do admin, botão do tema e marca grafite | ThemeRuntime, UiKit | AdminScreens | — |
| WebPaperScreens | telas W1 a W14 | WebShell, UiKit, CanvasCharts | — | — |
| WebRealScreens | telas W15, W16, W18 a W20 | WebShell, UiKit | — | — |
| AdminScreens | telas A1 a A17 | AdminShell, UiKit | — | — |
| CanvasCharts | gráficos do canvas | ThemeTokens | WebPaperScreens | — |

## Donos das entidades

| Entidade | Componente dono | Identificador | Atributos | Referências |
|---|---|---|---|---|
| Palette | ThemeTokens | name | name, colorRoles, colorScheme, brandColor | — |
| ThemePreference | ThemeRuntime | storageKey | storageKey, value | Palette (ThemeTokens): cada escolha aponta para uma paleta |
| BadgeVariant | UiKit | variant | variant, textColorRole, backgroundColorRole, meaning, size | Palette (ThemeTokens): cada variante usa um par de cores de cada paleta |

## Dependências externas

| Componente | Dependência | Tipo | Propósito |
|---|---|---|---|
| ThemeTokens | Tailwind CSS v4 (`@theme`) | other | gerar as classes a partir das variáveis |
| ThemeTokens | `next/font` | other | servir as fontes pelo próprio site |
| ThemeRuntime | `localStorage` do navegador | other | guardar a escolha do tema |
| UiKit | Radix UI, `lucide-react`, `cva`, `clsx`, `tailwind-merge` | other | primitivas, ícones e variantes, já na lista fechada |
| WebShell | `middleware.ts` (CSP com nonce) | other | entregar o nonce em `x-nonce` |
| AdminShell | `middleware.ts` do admin | other | entregar o nonce em `x-nonce` |
| WebPaperScreens, WebRealScreens | API guest | other | os mesmos dados de hoje |
| AdminScreens | API admin | other | os mesmos dados de hoje |

## Justificativa

| Componente | Por que é um bloco separado |
|---|---|
| ThemeTokens | dono único das cores; muda quando o canvas muda; é a base dos testes de contraste e de paridade |
| ThemeRuntime | dono único da escolha guardada (Q3); concentra o risco da CSP e do piscar (R-02) e a exceção da `react/no-danger` num só lugar |
| UiKit | o mesmo código nos dois apps e em todas as telas; muda junto com o canvas e tem testes próprios |
| WebShell e AdminShell | cada app tem a própria moldura, o próprio middleware e a própria marca; o botão do tema mora aqui |
| WebPaperScreens e WebRealScreens | áreas com regras de código diferentes (o ESLint das pastas do REAL) e partes diferentes do backlog, B2 e B3 (Q2) |
| AdminScreens | outro app, outra persona, parte B4 (Q2) |
| CanvasCharts | o B5 é condicional e pode sair inteiro sem mexer nas telas; isola o cuidado com `unknown` e com o estilo sem `style=` (Q1) |

**Alternativas rejeitadas:** os gráficos dentro das telas (Q1, opção B), um bloco só de telas por app (Q2, opção B) e o botão e o script com código próprio para a escolha guardada (Q3, opção B). Os detalhes estão em `decisions.md` (ADR-001 a ADR-004).

## Assumptions & Open Questions

None.
