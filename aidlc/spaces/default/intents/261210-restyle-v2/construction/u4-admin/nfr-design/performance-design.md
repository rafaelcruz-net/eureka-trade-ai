# Desenho de desempenho — U4 `u4-admin`

Base: `construction/u4-admin/nfr-requirements/performance-requirements.md` (NFR4.1, NFR6.1, NFR7.1, NFR12.1) e `tech-stack-decisions.md`, `construction/u4-admin/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`, e `inception/contract-design/contract-summary.md` (C2).

A U4 não muda carga, chamada à API nem servidor. O desenho cobre quatro pontos: a primeira pintura no tema escolhido, a cobertura do que entra, a largura em 360 px e o run do `captures`.

## Primeira pintura sem piscar (NFR4.1)

- O `app/layout.tsx` do admin já é `force-dynamic`. Ele passa a ler o nonce com `(await headers()).get('x-nonce')`, como o layout do web, e põe `<ThemeScript nonce={nonce} />` dentro de um `<head>` explícito, antes do `<body>`.
- O `ThemeScript` é a cópia do web: um `<script>` síncrono, de texto fixo, sem `src`, sem `async` nem `defer`. Ele põe a classe `dark` no `<html>` só quando o valor guardado é `'dark'`. O `<html>` leva `suppressHydrationWarning`, como no web, porque a classe é posta antes da hidratação.
- O script não pede nada à rede. As fontes continuam as de `next/font/local` do layout de hoje.
- **Prova:** testes Jest do `ThemeScript` (texto aprovado, nonce, posição no `<head>`) e do layout (lê `x-nonce`), e as capturas do admin no tema escuro. A falta de um spec de primeira pintura do admin no `verify.sh` vai para a lista do fundador.

## Cobertura (NFR6.1)

- **Runtime do tema:** os testes do web são copiados junto com os arquivos: claro por padrão; valor ausente, inválido ou ilegível; armazenamento bloqueado; troca e gravação; nonce; guarda de `dangerouslySetInnerHTML`.
- **`ThemeToggle` e `AdminEntryHeader`:** um teste cada: nome acessível, `aria-pressed` nos dois estados, a troca, a marca no cabeçalho.
- **Mapa de estados:** um teste percorre cada família de BR3.1 a BR3.7, uma linha por chave, mais o valor fora do mapa em `neutral`.
  - Convite, pedido LGPD, fonte de dados e meta têm união gerada no `schema.d.ts`. Cada uma é um `Record<união, BadgeVariant>`, e o `tsc` acusa uma chave que falte ou não exista.
  - Liberação do REAL e divergência têm `state` como `string` no `schema.d.ts`. Cada uma usa uma lista de chaves declarada no módulo, e o teste confere essa lista contra as chaves dos catálogos de `features/real/messages.ts`.
- **Kit:** os testes dos componentes copiados do web entram junto com eles, e o `badge-alert.test.tsx` do admin passa às seis variantes.
- **`jest.config.ts`:** o do admin não muda. O piso de 80% e o `collectCoverageFrom` ficam, e a revisão do código confere o diff.

## Largura em 360 px (NFR7.1)

- **Moldura:** a de hoje fica (menu em `Sheet` abaixo de 1280 px, botão de menu no topo). O botão "Tema escuro" entra no topo com rótulo e ícone e quebra para a linha de baixo com `flex-wrap` quando não cabe. Nada no topo tem largura fixa.
- **Tabelas:** as tabelas largas (convites, pedidos, usuários do REAL, divergências, tokens, metas) continuam dentro do `TableScroll`. Um selo com texto longo usa `whitespace-normal` dentro da célula.
- **Cartões, grades e grupos de botões:** usam `grid` com `minmax(min(100%, …), 1fr)` ou `flex-wrap`, sem largura fixa maior que 328 px. Endereços e identificadores longos levam `[overflow-wrap:anywhere]`.
- **Cabeçalho sem moldura:** marca e botão com `flex-wrap` e `justify-between`. O cartão central tem largura máxima e ocupa a largura toda em 360 px.
- **Prova:** no tema claro, o spec `u4-admin-width` do `verify.sh`, sem mudança. No escuro, as capturas de 360 px: o escuro só troca cores e não muda medidas, e a conferência dele é item obrigatório da lista do fundador.

## Run do `captures` (NFR12.1)

- A suíte `e2e-captures` já fotografa as telas do admin nos dois temas desde a U1, e não muda.
- O run da parte B4 só começa depois que o fundador sobe o `timeout-minutes` do `captures.yml` para 180. Se o run passar do limite, o caso vai ao fundador.

## Assumptions & Open Questions

None.
