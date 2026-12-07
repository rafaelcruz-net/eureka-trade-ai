# Desenho de desempenho — U4 `u4-admin`

Base: `construction/u4-admin/nfr-requirements/performance-requirements.md` (NFR6.3, NFR7.4, NFR8.3, NFR9.8 a NFR9.11) e `construction/u4-admin/functional-design/`.

## 1. Tamanho do JavaScript por rota

- **Antes:** o `next build` do estágio `build` do `apps/admin/Dockerfile` (`docker build --target build`), no último commit verde antes da U4. A medida é tirada no primeiro passo da geração de código, antes da primeira mudança em `apps/admin`, ou num `git worktree` desse commit, se a árvore já tiver mudado. A tabela traz todas as rotas do admin (NFR9.8).
- **Depois:** o mesmo build no commit final da U4. O resumo da Unit traz as duas colunas e explica toda rota que subir mais de 20% (NFR9.9).
- **O que pesa:** os pacotes do Radix, `tailwind-merge` e `class-variance-authority`. Só os componentes usados são copiados, e os ícones são importados um a um (NFR9.10).

## 2. Fontes

- **Carga:** `next/font/google` no `RootLayout` do admin, com Inter (400, 500, 600) e JetBrains Mono (400), `display: swap`, subconjunto `latin` e as variáveis `--font-inter` e `--font-jetbrains-mono` (NFR9.11).
- **Build:** as fontes são baixadas uma vez, no build da imagem `admin`. Se o download falhar no build, é falha de infraestrutura: repete-se só o job.

## 3. Movimento

- **Diálogos e menu:** usam as animações do tema copiado, de 150 a 200 ms.
- **Movimento reduzido:** a regra global do `theme.css` zera transições e animações (NFR7.4).
- **Teste:** um teste Jest das durações, igual ao do web, varre `src/features` e `src/components` do admin e falha em classe `duration-` acima de 200.

## 4. Largura em telas estreitas

- **Tabelas:** toda lista fica no `TableScroll`, com `relative` e `overflow-x-auto`, e o cabeçalho fixo dentro da região.
- **Formulários:** os formulários usam grade de uma coluna `minmax(0, 1fr)` em 360 px, para um `<select>` nativo longo não alargar a página.
- **Verificação:** o spec novo `e2e/u4-admin-width` (NFR6.3).

## 5. Navegadores

Os specs rodam no Chromium. A conferência à mão no Firefox e no Safari fica registrada no resumo da Unit, junto com as capturas de A1 a A17 em 1280 px e 360 px (NFR8.3).
