# Decisões de arquitetura — Reestilização v2

Base: `components.md`, `domain-design-questions.md` (Q1 a Q3), `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md`, `inception/practices-discovery/team-practices.md` e a base de conhecimento do código (`architecture.md`, `component-inventory.md`). Data: 2026-12-10. Situação de todas: aceitas, sujeitas à aprovação do fundador nesta etapa.

## ADR-001: Um único dono para a escolha do tema (ThemeRuntime)

- **Contexto:** a escolha do tema precisa ser lida antes da primeira pintura, por um script com o nonce, e gravada pelo botão "Tema escuro" (FR2, FR3). A CSP estrita do web não aceita script sem nonce (C-03). A regra `react/no-danger` proíbe `dangerouslySetInnerHTML` em todo o código, e as práticas abriram uma exceção para um único arquivo (`team-practices.md`, Q2 das práticas). O ESLint proíbe `localStorage` nas pastas do REAL.
- **Decisão:** um componente, ThemeRuntime em `lib/theme` de cada app, é o único que conhece a chave e os valores aceitos e o único que lê e grava a escolha. O script do `<head>` e o botão da moldura só chamam esse componente (Q3).
- **Consequências:**
  - Positivas: um só lugar para a chave, para os valores aceitos e para a regra de cair no claro; a exceção da `react/no-danger` e o teste de guarda ficam num arquivo só; o risco R-02 fica concentrado e testável.
  - Negativas: o texto do script é fixo e repete a regra de leitura em JavaScript puro, fora do React; uma mudança na regra precisa mudar o script e o teste de guarda juntos.
- **Alternativas rejeitadas:** o botão grava e o script lê, cada um com o próprio código (Q3, opção B): duplica a chave e os valores e abre espaço para os dois divergirem. Um pacote de tema como o `next-themes`: proibido sem decisão do fundador (C-05, NFR9).

## ADR-002: Gráficos do canvas num componente próprio (CanvasCharts)

- **Contexto:** os gráficos são desejáveis (Should) e entram só onde a API de hoje entrega a série, sem rota nem contrato novo (FR11, Q1 da análise de requisitos). Um gráfico precisa mostrar o dado ausente como `unknown` e não pode usar estilo inline (NFR10).
- **Decisão:** os gráficos ficam no componente CanvasCharts, que as telas do PAPER usam só onde há série (Q1).
- **Consequências:**
  - Positivas: o B5 pode sair inteiro sem mexer nas telas; as regras do `unknown` e do estilo sem `style=` ficam num lugar; os testes do gráfico não se misturam com os da tela.
  - Negativas: um componente a mais, que pode acabar sem uso se nenhum gráfico tiver série.
- **Alternativas rejeitadas:** os gráficos dentro dos componentes do painel e do scanner (Q1, opção B): tirar o B5 depois exigiria mexer nas telas e nos testes delas.

## ADR-003: Telas agrupadas por app e por área

- **Contexto:** as 37 telas se dividem pelo backlog em PAPER (B2), REAL (B3) e admin (B4), com a fatia entrar/painel/scanner em B1. As pastas do REAL têm regras próprias do ESLint (sem `localStorage`, valores só pelo `money.ts`).
- **Decisão:** três componentes de tela: WebPaperScreens (W1 a W14), WebRealScreens (W15, W16, W18 a W20) e AdminScreens (A1 a A17), cada um dentro da moldura do próprio app (Q2).
- **Consequências:**
  - Positivas: cada componente casa com uma parte do backlog e com uma fronteira de regras do ESLint; as Units podem seguir os mesmos cortes.
  - Negativas: W1 a W3 (a fatia do B1) ficam no mesmo componente que as telas do B2; a geração de Units precisa separar a fatia.
- **Alternativas rejeitadas:** um componente só de telas por app (Q2, opção B): mistura as regras do REAL com as do PAPER e não acompanha as partes do backlog.

## ADR-004: Tema, kit, script e botão como cópias iguais nos dois apps

- **Contexto:** as práticas fixam que não há workspace pnpm nem pacote compartilhado; os componentes do shadcn/ui são copiados em cada app com o mesmo código (`team-practices.md`, Code Style). O admin difere só na cor grafite (FR1.4).
- **Decisão:** ThemeTokens, ThemeRuntime e UiKit são componentes lógicos únicos, com uma cópia em cada app. A igualdade é conferida por testes de paridade (NFR2, NFR13); a única diferença aceita é a cor de marca do admin.
- **Consequências:**
  - Positivas: cada app continua independente no build e no `Dockerfile`; nenhuma mudança de estrutura do repositório.
  - Negativas: toda mudança é feita duas vezes; sem o teste de paridade, as cópias divergiriam (hoje só o `theme.css` tem esse teste, e ele passa a cobrir o script e o botão).
- **Alternativas rejeitadas:** um pacote compartilhado ou um workspace pnpm: contraria a prática afirmada e muda o build e a CI. Temas diferentes por app: contraria o canvas e a FR1.4.

## Assumptions & Open Questions

None.
