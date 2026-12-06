# Especificação funcional — U1 `u1-web-foundation`

Base: `inception/units-generation/unit-of-work.md` (U1), `unit-of-work-story-map.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md`, `functional-design-questions.md` (Q1 a Q3) e `rules.md`.

**Histórias desta Unit:** US1.1, US1.2, US1.3, US1.4, US1.5, e US5.1 e US5.2 nesta parte. A U1 é a fatia fina de ponta a ponta. Não há entidade de negócio nova: os "dados" da Unit são os tokens do tema e os itens de navegação, já definidos no contrato C1 e no `components.md`.

## 1. Fluxos

### F1 — Primeiro carregamento de uma página do `apps/web`

1. O middleware gera o nonce do pedido, monta a CSP (`style-src 'self' 'nonce-…'`) e repassa `x-nonce`. Isso continua como hoje.
2. O layout raiz, no servidor, lê o `x-nonce` e renderiza o `NonceProvider` com o nonce, por fora dos providers de hoje (BR1.19).
3. O `NonceProvider`, no navegador, chama `setNonce(nonce)` uma vez, antes de qualquer componente do Radix montar, e oferece o valor por `useNonce()`. Com o nonce ausente, não faz nada.
4. O `globals.css` carrega o Tailwind, o `theme.css` e o `legacy.css`, nessa ordem. As telas não migradas continuam com as regras antigas, que agora leem as variáveis novas (Q1).
5. As fontes Inter e JetBrains Mono vêm do `next/font` e são servidas pelo próprio app (BR1.4).

### F2 — Navegação

1. A partir de 1280 px, a barra lateral fixa mostra os itens de hoje. O item atual leva `aria-current="page"`.
2. Abaixo de 1280 px, o topo mostra o botão de menu. Ao apertá-lo, o `Sheet` abre pela esquerda, o foco vai ao primeiro item e fica preso. Esc ou um clique fora fecham o painel, e o foco volta ao botão (BR1.13).
3. Escolher um item navega e fecha o painel.

### F3 — Abrir um diálogo (qualquer diálogo de hoje)

1. O usuário aciona a ação de hoje.
2. O componente base (`features/bots/Dialog.tsx` ou `features/real/components/ModalDialog.tsx`) abre o Dialog ou o AlertDialog do Radix por dentro, com o mesmo título, o mesmo papel e o mesmo `data-testid` (BR1.21).
3. A trava de rolagem injeta um `<style>` com o nonce (F1, passo 3).
4. Esc ou "Cancelar" fecham sem efeito, e o foco volta a `returnFocusTo`.

### F4 — Prova da CSP (spec novo, só leitura)

Na U1, os componentes do Radix em uso que injetam `<style>` são o Dialog, pelos diálogos base, e o Sheet, pelo menu em tela estreita. Nenhuma tela da U1 precisa de Select nem de Tooltip do Radix: os filtros do scanner continuam nativos (BR1.8), e a dica do scanner continua própria (BR1.9). O spec prova os componentes que existem. A Unit que trouxer o primeiro Select ou Tooltip do Radix amplia este mesmo spec para abri-lo (BR1.20).

1. O spec entra com a conta de teste do smoke e escuta o evento `securitypolicyviolation` e os erros de CSP no console.
2. Abre o diálogo de feedback (`FeedbackButton`, que existe em toda tela) e confere que o `<style>` da trava de rolagem tem o nonce do pedido.
3. Em 390 px de largura, abre o menu pelo botão do topo, o que abre o `Sheet`, e confere o mesmo.
4. Com `emulateMedia({ reducedMotion: 'reduce' })`, confere a duração 0 da transição do diálogo. Sem essa preferência, confere que ela é de no máximo 200 ms (BR1.22).
5. Termina falhando se houve qualquer violação (BR1.20).

### F5 — Ponto de controle da Unit

Ao terminar a U1, são produzidos (BR1.24):

- as capturas de W1 a W3 e de um erro, um vazio e um `unknown`, em 1280 px e 360 px;
- o tamanho do JavaScript por rota no `next build`, antes e depois;
- a contagem real de specs e de casos;
- o resultado da conferência à mão no Firefox, no Safari, no Chrome do Android e no Safari do iPhone;
- o pedido ao responsável para acrescentar o spec novo ao `verify.sh`.

## 2. Transições de estado das telas W1 a W3

```mermaid
stateDiagram-v2
  [*] --> Carregando
  Carregando --> Conteudo: resposta com dados
  Carregando --> Vazio: resposta sem itens
  Carregando --> Erro: falha
  Erro --> Carregando: Tentar de novo (onde existe hoje)
  Conteudo --> Carregando: atualização
```

Em texto: a tela começa carregando. Ela vai para conteúdo, vazio ou erro. Do erro, volta a carregar só onde hoje há "Tentar de novo". As transições são as de hoje: nenhum estado, texto, ação ou temporizador novo (BR1.18).

### Estados por tela (os de hoje, só com o visual novo)

| Tela | Carregando | Erro | Vazio |
|---|---|---|---|
| W1 entrar | estado "conectando" de hoje no botão da carteira | `login-rejected` (`role="alert"`), com "tentar de novo" (`login-retry`) | — |
| W2 painel | `dashboard-bots-loading` (`role="status"`) | `dashboard-card-error-<card>` (`role="alert"`), com `dashboard-card-retry-<card>` | `dashboard-bots-empty` |
| W3 scanner | `scanner-loading` (`role="status"`) | `scanner-error` e `scanner-all-failed` (`role="alert"`), com `scanner-retry-button` | `scanner-empty` e `scanner-empty-filtered` |

Regras do visual novo dos estados:

- **Carregando:** o elemento `role="status"` continua com o texto e o `data-testid` de hoje. Ao lado entra um `Skeleton` decorativo (`aria-hidden`), que aparece junto com ele, sem temporizador.
- **Erro:** vira um `Alert` `destructive` em volta do mesmo elemento, com o mesmo texto, o mesmo `role` e o mesmo `data-testid`. Hoje nenhum desses erros mostra o `correlationId`, e ele não é acrescentado.
- **Vazio:** o mesmo texto e a mesma ação de hoje, com um ícone decorativo (`aria-hidden`). Nenhuma ação nova.

## 3. Telas da Unit

| Tela | O que muda | O que não muda |
|---|---|---|
| W1 `/entrar` (`LoginScreen`) | cartão centralizado, botões das carteiras e o aviso de assinatura em `Alert` | textos, ordem das carteiras, fluxo de assinatura, `data-testid` |
| W2 `/` (`DashboardScreen`) | cartões Simulado e Real, tabela de bots, lista ao vivo e botão de pausa com o visual novo | sem soma dos modos, aviso fixo, `PauseButton` e o diálogo de hoje, canal ao vivo |
| W3 `/scanner` (`ScannerScreen`) | linha de fonte (`DataSourceNotice`) em `Alert` neutro, filtros com `<select>` nativo estilizado, tabela densa, selo `unknown`, painel de avaliação em `Card` | dica dentro da célula, filtros dirigidos pelos specs, a coluna de cobertura com o texto, o `title` do cabeçalho e o `data-testid` de hoje (`scanner-coverage-<id>`); nenhum elemento novo |

O `legacy.css` mantém o visual das outras 17 telas até a U2 e a U3.

## 4. Testes Jest afetados

Estes testes leem a marcação ou o CSS, e o ajuste é permitido se conferir o mesmo comportamento (Q6 da descoberta de práticas):

- `features/dashboard/dashboard-layout.test.ts` lê as regras de layout do painel no CSS. Passa a ler as classes do Tailwind ou o `legacy.css` e continua conferindo uma coluna abaixo de 768 px e nenhum corte de valor.
- Os testes de contraste de hoje (`lib/shell.test.tsx` e `features/real/components/base.test.tsx`) passam a ler o `theme.css`.

Cada ajuste é listado no resumo da Unit.

## 5. Resumo das regras

A fonte da verdade é o `rules.md`. Resumo:

- **Tema:** BR1.1 a BR1.3 e BR1.22.
- **Tipografia e marca:** BR1.4 e BR1.5.
- **Componentes:** BR1.6 a BR1.10 e BR1.21.
- **Moldura:** BR1.11 a BR1.14.
- **Telas:** BR1.15 a BR1.18 e BR1.23.
- **CSP:** BR1.19 e BR1.20.
- **Ponto de controle:** BR1.24.

## 6. Modelo de dados (derivado do C1 e do `components.md`)

```mermaid
erDiagram
  ThemeTokens {
    string tokenName
    string value
    string role
  }
  NavigationItem {
    string section
    string href
    string label
    boolean visibleWhenRealOn
  }
  AllowedDependency {
    string packageName
    string reason
  }
```

Em texto: três conjuntos de configuração sem relação entre si. São os tokens do tema, os itens de navegação e as dependências permitidas.
