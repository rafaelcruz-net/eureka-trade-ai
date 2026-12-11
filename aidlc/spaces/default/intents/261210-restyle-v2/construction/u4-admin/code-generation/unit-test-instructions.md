# Instruções de teste — U4 `u4-admin`

Base: `code-generation-plan.md` (contrato de testes `custom`, estratégia `Standard`, piso de 80%), `construction/u4-admin/nfr-design/performance-design.md` e `security-design.md` e `team.md` (Testing Posture).

## Ferramentas

- Jest com Testing Library e `jest-environment-jsdom`, já configurados em `apps/admin/jest.config.ts` e `apps/admin/jest.setup.ts`. O mesmo vale no `apps/web`, para a paridade.
- Os specs de Playwright de hoje, rodados pelo `scripts/verify.sh`, sem spec novo.
- Nenhuma configuração nova de teste: o `coverageThreshold.global.lines = 80` e o `collectCoverageFrom` dos dois apps não mudam.

## Comandos desta Unit

Linha de base e testes da Unit no admin (todas as pastas que a U4 toca):

```
pnpm --dir apps/admin exec jest src/app src/components src/lib src/features
```

Paridade do tema com o admin, no web:

```
pnpm --dir apps/web exec jest src/lib/theme/theme.test.ts
```

Verificação de tipos, que pega qualquer uso restante de uma variante removida do selo e uma chave errada no mapa de estados:

```
pnpm --dir apps/admin exec tsc --noEmit
```

Lint e formatação do admin, com a exceção da `react/no-danger` só para o script do tema:

```
pnpm --dir apps/admin exec eslint .
pnpm --dir apps/admin exec prettier --check src
```

Cobertura (o piso é global e conferido no Build and Test):

```
pnpm --dir apps/admin exec jest --coverage
```

Specs de ponta a ponta que tocam o admin. Eles precisam do ambiente do `verify.sh` de pé; a prova do ponto de controle é o run do `ci` do commit:

```
pnpm --dir apps/web exec playwright test e2e/u4-admin-width e2e/u8-admin-feedback e2e/real-ui e2e/legal-documents
```

Se o `corepack pnpm` desta máquina recusar o `packageManager` fixado, os mesmos comandos rodam pelos executáveis de `apps/admin/node_modules/.bin/` e `apps/web/node_modules/.bin/`.

## O que testar (5 a 8 por componente)

| Componente | Testes |
|---|---|
| `theme.css` e contraste | paridade das paletas; diferença com o web só nas linhas `admin_*`; pares de texto 4,5:1 nas duas paletas, com a primária grafite, o item ativo, o `--accent` e o `--link`; anel grafite e borda de campo 3:1; pares das seis variantes |
| `lib/theme` (cópia) | claro na primeira visita; valor ausente, inválido ou ilegível e armazenamento bloqueado viram claro; troca e grava; nonce no script; guarda de `dangerouslySetInnerHTML`; paridade byte a byte com o web |
| `app/layout.tsx` | lê `x-nonce`; `ThemeScript` no `<head>`; `suppressHydrationWarning` no `<html>` |
| `ThemeToggle` | nome acessível; `aria-pressed` falso e verdadeiro; troca na hora; grava a escolha |
| `badge.tsx` e kit | as seis variantes e o `highlight`; nenhum `style=`; `bg-overlay` no diálogo; paridade do kit; guarda de cor solta |
| `status-variants.ts` | uma linha por chave de cada família; valor fora do mapa em `neutral`; lista da liberação e da divergência igual às chaves do catálogo |
| `AdminLayout`, `AdminNav`, `AdminEntryHeader` | botão no topo e no cabeçalho; "Administração", `admin-no-personal-data`, menu e `Sheet` de hoje; item ativo com as classes do tema; ícones `aria-hidden` sem texto |
| Telas A1 a A17 | o selo de cada estado mostrado; `data-state` próprio no estado do sistema; estado e efeito juntos no kill switch REAL; abas do REAL com os nomes e os test ids de hoje; documentos sem o menu |

## Simulações

- A API do admin: os mocks e as fixtures de hoje dos testes das telas.
- O armazenamento do navegador: o `localStorage` do jsdom e a falha simulada que os testes do runtime do web já usam.
- O nonce: o mock de `next/headers` que o teste do layout do web já usa.
- A navegação: o mock de `next/navigation` de hoje.
- Nenhum acesso à rede; nenhum relógio novo.

## Dados de teste

Nenhum dado de carteira, mint ou pessoa real. As telas usam as fixtures de hoje do admin.
