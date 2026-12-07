# Especificação funcional — U4 `u4-admin`

Base: `functional-design-questions.md` (Q1 e Q2), `rules.md` (BR4.1 a BR4.20), `inception/user-stories/stories.md` (US4.1 a US4.4, US5.1 e US5.2), `inception/units-generation/unit-of-work.md` (U4), `inception/refined-mockups/mockups.md` (A1 a A17), `inception/domain-design/components.md` e `inception/contract-design/contract-summary.md` (C1 a C4).

A U4 leva ao `apps/admin` a base que a U1 montou no web e migra as 17 telas do admin. Comportamento, textos, rotas, chamadas à API e `data-testid` continuam os de hoje. A U4 não cria entidade nem regra de negócio nova, então não há `entities.md`.

## 1. Fluxos

### F1 — Base copiada do web

1. `apps/admin/src/app/theme.css` é cópia do arquivo do web.
2. O teste de paridade compara os dois arquivos nos dois apps. No web, o `it.todo` "liga na U4" vira um caso real (BR4.1).
3. O `tokens.ts` do admin e o `:root` antigo saem. Os testes de contraste do admin passam a ler o `theme.css`.
4. O admin ganha `postcss.config.mjs`, `src/lib/utils.ts` (`cn`) e, em `src/components/ui`, só os componentes que as telas usam, com o mesmo código do web (BR4.2, BR4.3).
5. Os pacotes de interface entram nas `dependencies` com a mesma versão do web, e a lista fechada do `real-lint.test.ts` do admin passa a aceitá-los pelo nome (BR4.4).
6. O ESLint do admin proíbe `style` e `dangerouslySetInnerHTML`, com amostras que provam as regras (BR4.5).
7. A CSP do admin não muda (BR4.6).
8. O `RootLayout` do admin carrega Inter (400, 500, 600) e JetBrains Mono (400) por `next/font/google`, com as mesmas variáveis do web (`--font-inter`, `--font-jetbrains-mono`) que o `theme.css` copiado lê. As fontes são baixadas uma vez, no build da imagem `admin`, e servidas pelo próprio app (`font-src 'self'`). O `jest.setup.ts` do admin ganha o mesmo mock de `next/font/google` do web (BR4.21).

### F2 — Moldura do admin

1. O `AdminShell` mostra os estados de hoje (carregando, entrada e acesso restrito) com o visual novo (BR4.8).
2. Com sessão, o `AdminLayout` vira a moldura nova (BR4.7):
   - a partir de 1280 px, barra lateral com os itens de hoje na ordem de hoje (Estado, Convites, Kill switch, REAL, Feedback e os demais), `aria-current` no item atual e o `data-testid` `admin-navigation` e `admin-nav-*` mantidos;
   - topo com "Administração" e a carteira de administrador;
   - abaixo de 1280 px, botão de menu que abre o `Sheet`, com o foco preso no painel e devolvido ao botão ao fechar;
   - nenhum aviso de computador;
   - o `KillSwitchBanner` como `Alert` acima do conteúdo, com o estado em texto.
3. Os elementos de hoje que specs e testes leem continuam, com o visual novo:
   - **Nome do app:** `admin-app-name` com o texto "MemeTrade Admin", lido pelo `layout.test.tsx`, fica no topo da barra lateral e no topo abaixo de 1280 px. "Administração" é o rótulo da área no topo, ao lado do nome, sem trocar esse texto.
   - **Sair:** o botão `admin-sign-out` ("Sair"), usado por `u8-admin-feedback`, `zz-admin-default-filter` e `auth.test.tsx`, fica no topo, ao lado da carteira.
   - **Aviso de dados:** a nota `admin-no-personal-data`, lida por `u8-admin-feedback`, fica no topo, abaixo do nome.
   - **Rodapé:** o `SiteFooter`, com os links legais, fica no fim da página.
   - **Pular:** o link `admin-skip-to-content` do `RootLayout` continua o primeiro foco, agora com classes do Tailwind (`sr-only` e `focus:not-sr-only`, com anel visível), porque o CSS dele no `globals.css` sai.

### F3 — Diálogos (decisão Q1)

1. **`Dialog.tsx`:** usa o `Dialog` do Radix por dentro. Ele é aberto pelos fluxos de convite, kill switch e anonimização.
2. **`AdminActionDialog`:** usa o `AlertDialog` do Radix por dentro. Ele é aberto pelas ações administrativas do REAL.
3. **O que não muda:** propriedades, títulos, papéis, textos, `data-testid`, foco inicial no primeiro elemento e devolução do foco a `returnFocusTo`. O Esc fecha sem efeito onde fecha hoje, e nenhum passo novo entra (BR4.9).
4. **Clique fora:** como hoje, o clique fora do diálogo não fecha nenhum dos dois (`onInteractOutside` evitado no `Dialog`; o `AlertDialog` já não fecha), para não perder o que foi digitado nos diálogos de convite e de anonimização.
5. **Nome acessível:** o título de cada diálogo continua sendo o nome acessível (`DialogTitle` e `AlertDialogTitle`, ligados por `aria-labelledby`), com teste Jest.
4. **Testes Jest:** os de hoje continuam. Um teste que lia o atributo `open` do `<dialog>` nativo passa a ler `data-state="open"` e fica listado no resumo.

### F4 — Telas

| Tela | Rota | O que muda no visual | Regras |
|---|---|---|---|
| A1 | `/` | cartões de estado; o elemento com `data-state` continua simples | BR4.13 |
| A2 | `/convites` | tabela densa com ação; emitir e revogar nos diálogos base | BR4.9, BR4.10, BR4.14 |
| A3 | `/feedback` | tabela densa | BR4.10 |
| A4 | `/filtro-padrao` | formulário em `Card` com os pisos em `aria-describedby`; histórico ao lado a partir de 1280 px | BR4.11 |
| A5 | `/metas` | cartões de meta | BR4.10 |
| A6 | `/kill-switch` | estado em texto e ação; confirmação no diálogo base | BR4.12 |
| A7 | `/pedidos` | tabela densa | BR4.10 |
| A8 | `/pedidos/novo` | formulário em cartão, `Label` e `Input` | BR4.14 |
| A9 | `/pedidos/[id]` | detalhe e ações; anonimização no diálogo base | BR4.9 |
| A10 | `/real` | tabela densa | BR4.10 |
| A11 | `/real/usuarios/[id]` | detalhe e ações no `AdminActionDialog` | BR4.9 |
| A12 | `/real/divergencias` | tabela e ações | BR4.10 |
| A13 | `/real/kill-switch` | estado em texto e ação | BR4.12 |
| A14 | `/real/restauracao` | formulário e ação; a rede continua `<select>` nativo (`admin-real-network`) | BR4.14 |
| A15 | `/real/tokens` | tabela e ações | BR4.10 |
| A16, A17 | `/termos`, `/privacidade` | leitura fora da moldura | BR4.15 |

Toda lista fica numa `Table` dentro do `TableScroll`, com o cabeçalho fixo (`sticky top-0`) e os estados de hoje: o `Skeleton` decorativo ao lado do texto de carregando, o `Alert` no erro e o texto de vazio (BR4.10). O `TableScroll` do admin recebe a mesma correção do web: `relative`, para um texto `sr-only` da tabela não escapar da rolagem.

### F5 — Fim do CSS antigo

1. As regras do `globals.css` do admin, com 457 linhas, viram classes do Tailwind nos componentes.
2. O `globals.css` fica só com o `@import "tailwindcss"`, o tema e a camada base (BR4.16).

### F6 — Prova de largura (decisão Q2)

O spec novo `e2e/u4-admin-width` (BR4.17):

1. **Entrada:** entra com a carteira de administrador do smoke, como o `u8-admin-feedback`.
2. **Telas:** abre A1 a A17 em 360 px e confere que nenhuma rola para o lado. Antes de medir, espera um `data-testid` da tela pronta.
3. **Telas de detalhe:** `/pedidos/[id]` e `/real/usuarios/[id]` são abertas pelo primeiro item da lista. Na ordem do `verify.sh`, a conta do smoke já tem pedido de dados (`data-requests`) e usuário REAL liberado (`real-bot-wallet`) quando o spec roda. Mesmo assim, se a lista vier vazia, o caso falha com a mensagem "sem item para medir", em vez de pular em silêncio, e o resumo do ponto de controle traz a medida à mão dessas telas.
4. **Menu:** abre o menu em painel e confere que o foco volta ao botão ao fechar.
5. **Escrita:** nada é enviado, então a pasta não leva o prefixo `zz-`.
6. **`verify.sh`:** o responsável acrescenta o spec. Como ele só lê, pode entrar em qualquer posição da lista; a sugestão é logo depois de `e2e/u8-admin-feedback`.

## 2. Transições de estado das telas

As telas não ganham estado novo. O diagrama da U2 vale para A1 a A15:

```mermaid
stateDiagram-v2
    [*] --> Carregando
    Carregando --> Pronta: resposta com dados
    Carregando --> Vazia: resposta sem itens
    Carregando --> Erro: falha
    Erro --> Carregando: tentar de novo
    Pronta --> DialogoAberto: ação com confirmação
    DialogoAberto --> Pronta: cancelar ou concluir (foco volta ao botão)
```

Texto alternativo: a tela carrega e vai para pronta, vazia ou erro. Do erro, volta a carregar quando a pessoa tenta de novo. Na tela pronta, uma ação com confirmação abre o diálogo, que devolve a tela e o foco ao fechar.

A moldura tem os estados de hoje: carregando, entrada sem sessão, acesso restrito (403) e logado.

## 3. Testes Jest afetados

- **Ajuste:** um teste Jest só é ajustado quando a marcação que ele lê muda, por exemplo o `open` do `<dialog>`. O ajuste confere o mesmo comportamento e fica listado no resumo da Unit.
- **Specs de ponta a ponta:** os que passam pelo admin (`u8-admin-feedback`, `real-ui`, `real-ops`, `anonymization`, `data-requests`) não mudam.

## 4. Resumo das regras (derivado de `rules.md`)

- **Base:** BR4.1 a BR4.6 (tema, Tailwind, componentes, lista fechada, ESLint e CSP).
- **Moldura:** BR4.7 e BR4.8.
- **Diálogos e telas:** BR4.9 a BR4.15.
- **Fim do CSS antigo:** BR4.16.
- **Prova e qualidade:** BR4.17 a BR4.20.
