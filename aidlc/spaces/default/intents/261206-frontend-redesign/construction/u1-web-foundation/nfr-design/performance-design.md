# Desenho de desempenho — U1 `u1-web-foundation`

Base: `construction/u1-web-foundation/nfr-requirements/performance-requirements.md` (NFR6.1, NFR7.1, NFR7.2, NFR8.1, NFR9.1 a NFR9.4), `nfr-design-questions.md`, `construction/u1-web-foundation/functional-design/rules.md` (BR1.22 a BR1.24) e `inception/refined-mockups/interaction-spec.md`.

## 1. Tamanho do JavaScript por rota

| Item | Desenho |
|---|---|
| Commit de partida | `182af9b`, o último commit em `main` antes da U1. A tabela "antes" vem do `next build` desse commit (NFR9.1) |
| Medida "depois" | `next build` do commit final da U1, com a mesma coluna "First Load JS" das 20 rotas (NFR9.2) |
| Explicação | toda rota com aumento acima de 20% ganha uma linha de explicação no resumo da Unit, sem portão |
| Só o que é usado | cada componente do shadcn/ui copiado só se alguma tela da U1 o importar; ícones importados um a um (`import { Menu } from 'lucide-react'`), nunca o pacote todo (NFR9.3) |
| CSS | o Tailwind v4 gera só as classes usadas; o `legacy.css` mantém só as regras antigas ainda referenciadas pelas telas não migradas |

## 2. Fontes

- **Carregamento:** `next/font/google` baixa Inter (400, 500, 600) e JetBrains Mono (400) no build e as serve pelo próprio app, com `display: swap` e subconjunto `latin` (NFR9.4).
- **Variáveis:** as fontes entram como `--font-sans` e `--font-mono` no `theme.css`.
- **CSP:** nada é carregado de servidor externo, o que respeita a CSP (`font-src 'self'`).

## 3. Movimento

- **Duração:** as transições de Dialog, AlertDialog e Sheet usam as classes do shadcn, com duração de 150 a 200 ms (NFR7.1).
- **Movimento reduzido:** uma regra global no `theme.css` zera `transition-duration` e `animation-duration` sob `@media (prefers-reduced-motion: reduce)`, o que cobre também o pulso do `Skeleton` (NFR7.2).
- **Verificação:** o spec da CSP confere a duração calculada do diálogo com `emulateMedia` nos dois modos.

## 4. Telas estreitas

- **Largura:** o spec de largura de hoje passa a cobrir W1 a W3 em 360 px. Ele confere que `document.documentElement.scrollWidth` não passa de `clientWidth` (NFR6.1).
- **Tabelas:** continuam dentro do `TableScroll`.

## 5. Navegadores

- **Specs:** continuam no Chromium.
- **Conferência à mão:** no ponto de controle, no Firefox, no Safari, no Chrome do Android e no Safari do iPhone, registrada no resumo da Unit (NFR8.1).
- **Recursos de CSS:** o Tailwind v4 exige navegadores recentes (Safari 16.4 ou mais novo, Chrome 111 ou mais novo, Firefox 128 ou mais novo), o que está dentro da meta "duas versões mais recentes".
