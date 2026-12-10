# Instruções de teste — U1 `u1-theme-base`

Base: `code-generation-plan.md` (contrato de testes `custom`, estratégia `Standard`, piso de 80%), `construction/u1-theme-base/nfr-design/performance-design.md` e `security-design.md` e `team.md` (Testing Posture).

## Ferramentas

- Jest 30 com Testing Library e `jest-environment-jsdom`, já configurados em `apps/web/jest.config.ts` e `apps/web/jest.setup.ts` (e no `apps/admin` para os ajustes de fonte).
- Playwright para o spec novo de primeira pintura e CSP, rodado pelo `scripts/verify.sh`.
- Nenhuma configuração nova de teste; o `coverageThreshold.global.lines = 80` não muda.

## Comandos desta Unit

Linha de base e testes da Unit no `apps/web` (só os arquivos desta Unit):

```
pnpm --dir apps/web exec jest src/app/theme.test.ts src/lib/theme src/components/shell src/components/ui src/lib/shell.test.tsx src/features/auth src/features/dashboard src/features/scanner
```

Ajustes de fonte e tema no `apps/admin`:

```
pnpm --dir apps/admin exec jest src/app/theme.test.ts
```

Spec novo (com o ambiente do `verify.sh` de pé):

```
pnpm --dir apps/web exec playwright test e2e/theme-first-paint
```

Cobertura da Unit (o piso é global e conferido no Build and Test):

```
pnpm --dir apps/web exec jest --coverage src/app/theme.test.ts src/lib/theme src/components/shell src/components/ui
```

## O que testar (5 a 8 por componente)

| Componente | Testes |
|---|---|
| `theme.css` + `contrast.ts` | contraste de texto 4,5:1 nas duas paletas; borda de campo e anel 3:1 nas duas (com o `--input` ajustado); seis pares de selo nas duas; mesmas variáveis nas duas paletas; `color-scheme` por bloco; `--font-sans` na Plus Jakarta Sans; paridade byte a byte com o admin |
| `theme.ts` | claro sem valor; claro com valor inválido; claro com armazenamento que lança; `applyTheme('dark')` põe a classe; `saveTheme` grava; falha ao gravar não lança |
| `ThemeScript` | leva o nonce; devolve `null` sem nonce; texto igual ao aprovado |
| guarda do script | só o `ThemeScript.tsx` tem o atributo; texto com menos de 1 KB; sem `src`, `import` nem `fetch` |
| `ThemeToggle` | texto "Tema escuro" fixo; `aria-pressed` falso e verdadeiro; alterna a classe; grava a escolha; Enter e Espaço funcionam; foco continua no botão |
| `badge` | seis variantes com as classes do tema; padrão `neutral`; `highlight`; sem ícone; sinônimos antigos ainda renderizam |
| moldura | `ThemeToggle` no topo; `aria-current` e `data-testid` de hoje; painel abaixo de 1280 px |

## Simulações

- `localStorage`: `jest.spyOn(Storage.prototype, 'getItem')` e `'setItem'` para valor inválido e para lançar erro.
- `next/font/google`: o mock do `jest.setup.ts` devolve `{ variable: '--font-…', className: '…' }` para `Plus_Jakarta_Sans` e `JetBrains_Mono`.
- `headers()` do Next para o nonce: o mesmo mock que os testes do layout já usam.
- Nenhum acesso à rede; nenhum relógio.

## Dados de teste

Nenhum dado de carteira, mint ou pessoa. As telas usam as fixtures e o adaptador de mercado simulado de hoje.
