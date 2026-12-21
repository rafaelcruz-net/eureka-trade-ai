# Instruções de teste da U1 (u1-base)

## Ferramentas

- Jest com Testing Library nos dois apps (`apps/web/jest.config.ts`, `apps/admin/jest.config.ts`), já configurados; o piso de 80% de linhas (`coverageThreshold.global.lines = 80`) continua.
- Playwright para o spec `canvas-fidelity-slice` (roda na CI pelo `verify.sh`; não roda na máquina local).
- `node:test` para a função do filtro do `captures`, se ela ficar em `.mjs`.

## Comandos desta Unit (só os arquivos da U1)

Conferir o runner antes do primeiro teste:

```bash
pnpm --dir apps/web exec jest --listTests src/app/theme.test.ts
```

Testes do app:

```bash
pnpm --dir apps/web exec jest src/app/theme.test.ts src/app/styles-guard.test.ts src/app/font-guard.test.ts src/app/layout.test.tsx src/components/ui/canvas src/components/shell src/components/ui/nav-item.test.tsx src/components/ui/page-heading.test.tsx src/features/auth/LoginScreen.test.tsx src/lib/i18n
```

Testes do admin alcançados pela paridade:

```bash
pnpm --dir apps/admin exec jest src/lib/theme/parity.test.ts src/app/font-guard.test.ts src/app/theme.test.ts
```

Filtro do `captures`:

```bash
pnpm --dir apps/web exec jest e2e-captures
```

Listagem dos casos do spec da fatia (sem rodar o navegador):

```bash
pnpm --dir apps/web exec playwright test --list e2e/canvas-fidelity-slice
```

## Cobertura esperada

- O kit do canvas (`src/components/ui/canvas/`) e a função do filtro com pelo menos 90% de linhas; o app inteiro continua acima de 80%.
- Nenhuma exclusão nova no `collectCoverageFrom`.

## Testes previstos (5 a 8 por componente)

| Arquivo | O que confere |
|---|---|
| `components/ui/canvas/button.test.tsx` | variantes, tamanhos 40/44/52, peso 700 no principal, link sem sublinhado, `disabled`, foco |
| `components/ui/canvas/card.test.tsx` | cartão, cartão grande com a sombra do tema, sem atributo `style` |
| `components/ui/canvas/field.test.tsx` | rótulo 13/600 ligado ao campo, borda `--btn-border`, 44 px, erro e ajuda |
| `components/ui/canvas/notice.test.tsx` | aviso do canvas, ícone `aria-hidden`, papel `status` quando pedido |
| `app/theme.test.ts` | variáveis novas nas duas paletas e no admin, contraste de link, hover e foco, guarda de sombra |
| `app/styles-guard.test.ts` | ausência das regras de base que saíram, base mínima presente |
| `app/font-guard.test.ts` (dois apps) | sete arquivos, teto de 122.880 bytes, cópia no admin, licença |
| `app/layout.test.tsx` | pesos 400, 500, 600 e 700 da Plus Jakarta Sans |
| `components/shell/*.test.tsx` | menu e topo com os valores do canvas, selo por tela, Carteira do bot sempre, topo do scanner |
| `features/auth/LoginScreen.test.tsx` | painel com "MemeTrade Analytics", frase de aceite com os dois links, ordem do Tab, nenhum aceite no login |
| `e2e-captures/screens.test.ts` | filtro vazio, lista válida, nome inexistente, espaços e vírgulas extras |

## Simulação e dados

- `next/font/local` continua simulado no `jest.setup.ts`.
- A entrada usa o `test-support.tsx` de `features/auth` (carteira simulada); nenhuma carteira real.
- Nenhum acesso à rede nos testes.
