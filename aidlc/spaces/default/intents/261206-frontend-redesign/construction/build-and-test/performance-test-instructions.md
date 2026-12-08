# Instruções de testes de desempenho — intent `261206-frontend-redesign`

Data: 2026-12-08. Commit de referência: `43aa917`.

As quatro Units têm requisitos de desempenho (`nfr-requirements/performance-requirements.md`), mas nenhum é de tempo de resposta ou de taxa de requisições: nenhuma Unit muda chamada à API ou leitura pesada. Por isso não há cenário de carga neste intent, e o workflow `load-test` não é exigido para implantar este intent (`team.md`, Deployment: ele só é exigido quando a mudança toca o REAL no servidor, o TxSigner ou uma leitura pesada). O desempenho aqui é o do navegador.

## 1. O que é medido

| Grupo | IDs | Meta | Como medir |
|---|---|---|---|
| Tamanho do JavaScript por rota ("First Load JS") | U1 NFR9.1 e NFR9.2; U2 NFR9.5 e NFR9.6; U3 NFR9.12 e NFR9.13; U4 NFR9.8 e NFR9.9 | tabela antes e depois de cada rota; uma linha de explicação por rota que subir mais de 20% (registro, sem portão) | `next build` no estágio `build` do Dockerfile do app |
| Só componentes e ícones usados | U1 NFR9.3; U4 NFR9.10 | nenhum componente copiado sem uso; `lucide-react` importado por ícone | revisão e saída do `next build` |
| Nenhum pacote de produção novo depois da U1 | U2 NFR9.7; U3 NFR9.14 | `dependencies` iguais às do fim da U1 | `real-lint.test.ts` (lista fechada) |
| CSS do app | U3 NFR9.15 | sem `legacy.css`; CSS gerado só do Tailwind, do tema e da base | `src/app/styles-guard.test.ts` e revisão do CSS gerado |
| Fontes | U1 NFR9.4; U4 NFR9.11 | Inter 400/500/600 e JetBrains Mono 400 por `next/font`, servidas pelo app | revisão; `layout.test.tsx` do admin |
| Movimento | U1 NFR7.1 e NFR7.2; U2 NFR7.3; U3 NFR7.5; U4 NFR7.4 | transições de no máximo 200 ms; duração 0 com `prefers-reduced-motion: reduce` | `theme.test.ts` e `durations.test.ts` (Jest, nos dois apps); `csp-radix` e `u3-real-csp` com `emulateMedia({ reducedMotion })` |
| Sem rolagem lateral em 360 px | U1 NFR6.1; U2 NFR6.2; U3 NFR6.4; U4 NFR6.3 | `scrollWidth <= clientWidth` | `csp-radix`, `zz-u2-screen-width`, `u3-real-csp`, `u4-admin-width` e os specs de largura de hoje |
| Navegadores | U1 NFR8.1; U2 NFR8.2; U3 NFR8.4; U4 NFR8.3 | as duas versões mais recentes de Chrome, Edge, Firefox e Safari no computador; Chrome e Safari no celular | Chromium pelos specs; Firefox, Safari, Chrome do Android e Safari do iPhone à mão |

## 2. Como rodar

Tamanho por rota (máquina com memória suficiente para o build da imagem):

```bash
docker build --target build -f apps/web/Dockerfile -t web-build-check .
docker build --target build -f apps/admin/Dockerfile -t admin-build-check .
```

A tabela "Route (app) … First Load JS" sai no log do `next build`. Comparar com a tabela "depois" da Unit anterior (U1 → U2 → U4 → U3, na ordem dos commits).

Movimento, tema e CSS (sem ambiente):

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest src/app/theme.test.ts src/app/durations.test.ts src/app/styles-guard.test.ts
corepack pnpm@10.18.3 --dir apps/admin exec jest src/app/theme.test.ts src/app/durations.test.ts src/app/styles.test.ts src/app/layout.test.tsx
```

Movimento e largura no navegador (ambiente do `verify.sh` de pé): os specs da seção 1, ou o `bash scripts/verify.sh` inteiro.

Conferência à mão nos navegadores: as listas da seção "Conferência à mão" de cada `code-summary.md` (U1 seção 7, U2 seção 9, U3 seção 9, U4 seção 9), feitas pelo fundador em Firefox e Safari no computador e em Chrome do Android e Safari do iPhone, com o resultado registrado no resumo da Unit (AC5.2.3).

## 3. Detecção de regressão

- O tamanho por rota não tem portão (`team.md`: nenhum portão de desempenho até haver meta numérica). A regressão é detectada pela comparação com a tabela da Unit anterior, e todo aumento acima de 20% precisa de explicação registrada.
- Movimento e largura têm portão: o Jest e os specs falham.

## 4. Resultado nesta etapa

Tamanhos: tirados das tabelas das Units (o `docker build` não foi repetido nesta etapa; nenhuma mudança de JavaScript de produção depois das medidas além de uma classe a menos no `buttonVariants`, `cbb321e`). Movimento, tema e CSS: verdes no Jest desta etapa. Largura e movimento no navegador: verdes no `ci` 47966412347. Navegadores além do Chromium: não conferidos (Unverified). Matriz no `build-and-test-summary.md`.
