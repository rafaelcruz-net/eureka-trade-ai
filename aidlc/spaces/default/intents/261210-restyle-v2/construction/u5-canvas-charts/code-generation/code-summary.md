# Resumo do código — U5 `u5-canvas-charts`

Base: `code-generation-plan.md` (contrato de testes `custom`, estratégia `Standard`), `unit-test-instructions.md` e `construction/u5-canvas-charts/functional-design/` (`functional-spec.md`, `rules.md` BR1.1 a BR1.6).

A U5 não escreve código de aplicação. A conferência do desenho funcional mostrou que a API de hoje não entrega a série de nenhum gráfico do canvas. Por isso, como `unit-of-work.md` prevê, a Unit termina só com a lista para um intent futuro (BR1.2). **Nenhum arquivo de aplicação mudou.**

## Conferência dos gráficos

| Gráfico | Tela | O que a API de hoje entrega | Veredito |
|---|---|---|---|
| P&L PAPER (linha e área, 1D/7D/30D) | painel (W2) | `getPnlByMode` (`/api/v1/pnl/by-mode`): só agregados do período por modo (`realized`, `unrealized`, `fees`, `total`), sem pontos no tempo. `getPnl` é um agregado por token, e o painel não a chama. `/api/v1/ledger` é fluxo de caixa, não P&L | fora deste intent (BR1.1, BR1.2) |
| Tendência por token (linha curta de 9 pontos) | scanner (W3), coluna "Tendência" | `listScannerTokens`: o `ScannerRow` traz só o valor atual de preço, liquidez, volume, holders e idade, sem série | fora deste intent (BR1.1, BR1.2) |
| Preço do token no detalhe (5m/1h/4h/1D) | scanner (W3), painel de detalhe | nenhuma rota de preço no tempo; `getTokenAssessment` é a avaliação de risco | fora deste intent (BR1.1, BR1.2) |
| Coluna "24h" | scanner (W3) | o `ScannerRow` não traz variação de 24h; um "0%" no lugar violaria a regra de que dado ausente é `unknown`, nunca zero | fora deste intent (BR1.3) |
| `WebPnl`, `WebBot` | W8, W7 | nenhum gráfico nas pranchetas | nada a avaliar |

O painel e o scanner ficam como a U1 os deixou, nos dois temas: nenhum gráfico, ponto fixo, coluna sem dado, componente ou pacote novo (BR1.4).

## Lista para um intent futuro

Cada gráfico pede, antes, uma mudança no contrato da API, fora deste intent (C4):

1. **P&L PAPER no painel:** uma série do P&L PAPER por período (1D, 7D, 30D), em US$, com cada ponto `KNOWN` ou `UNKNOWN`, como o `PnlAmount` de hoje, e nunca somada com o REAL.
2. **Tendência por token no scanner:** uma série curta de preço por token na resposta do scanner, com os pontos ausentes como `UNKNOWN`. Junto entra a variação de 24h da coluna "24h", que também não existe hoje.
3. **Preço do token no detalhe:** uma rota de preço no tempo por token, nos intervalos 5m, 1h, 4h e 1D.

Para os três, também ficam para o intent futuro:
- o modo de desenhar sem estilo inline e sem pacote novo, já que a lista fechada do `real-lint.test.ts` não aceita biblioteca de gráfico;
- a conta em decimal fora de `Number`, que o `lint-rules.test.ts` proíbe nas pastas do painel e do P&L;
- as regras BR1.5 (ponto sem dado como `unknown`, nunca zero, sem mudar texto que os specs leem) e BR1.6 (cor nunca como único sinal, com rótulo ou texto acessível; valores calculados como atributos do SVG ou classes, nunca `style=`).

## Testes rodados

Comando da Unit (`unit-test-instructions.md`), no commit `903311f`, com `apps/` sem mudança:

- `pnpm --dir apps/web exec jest src/features/dashboard src/features/scanner`: o `pnpm` não está no PATH do Git Bash, e o `corepack pnpm` recusa o `packageManager` fixado (`ERR_PNPM_BAD_PM_VERSION`: projeto em 10.18.3, corepack em 12.16.1), como as instruções preveem.
- Executado pelos executáveis locais, em `apps/web`: `node node_modules/jest/bin/jest.js src/features/dashboard src/features/scanner`. Rodado duas vezes (passos 1 e 2), com o mesmo resultado:
  - **Suítes:** 15 (10 do painel, 5 do scanner): 14 verdes, 1 vermelha.
  - **Testes:** 193: 185 verdes, 8 vermelhos.
  - Os 8 vermelhos são todos de `src/features/dashboard/lint-rules.test.ts`, que roda o ESLint: nesta máquina o ESLint não consegue carregar `eslint-plugin-react-hooks` a partir do `eslint-config-next` (o pacote existe só dentro de `node_modules/.pnpm`, sem ligação que o `eslint-config-next` resolva). É problema do `node_modules` local, não do código: é a mesma falha registrada no achado R-01 da revisão da U4 (`construction/u4-admin/code-generation/reviews/review-01.md`), e nenhum arquivo de `apps/` mudou.
  - Prova na CI: no run `48791684956` do workflow `ci` do mesmo commit `903311f`, o job `frontend` (lint, formatação, tipos e Jest completo do `apps/web`, com o `lint-rules.test.ts`) terminou verde, assim como `backend`, `txsigner`, `contract`, `admin` e `smoke`; o `e2e` ainda rodava na hora da conferência. O workflow `security` do mesmo commit também está verde.
- `git status --short apps/`: saída vazia; nenhum arquivo de `apps/` mudou por esta Unit (BR1.4).
- Nenhum teste foi escrito nem ajustado, e não há teste escrito e não executado. O `jest.config.ts`, o piso de 80% e os specs de ponta a ponta não mudaram. O `scripts/verify.sh` não foi rodado nesta etapa.

## Lista do fundador

1. **Gráfico do P&L PAPER no painel (W2):** fora deste intent; pede a série do P&L PAPER por período na API.
2. **Tendência por token no scanner (W3):** fora deste intent; pede a série curta de preço por token na resposta do scanner.
3. **Gráfico de preço no detalhe do scanner (W3):** fora deste intent; pede uma rota de preço no tempo por token.
4. **Coluna "24h" do scanner:** fora deste intent; pede a variação de 24h no `ScannerRow`.
5. **Regras para o intent futuro:** BR1.5 (ponto sem dado como `unknown`, nunca zero) e BR1.6 (cor nunca como único sinal e sem estilo inline), mais o desenho sem pacote novo e a conta em decimal fora de `Number`.
6. **Ambiente local:** o `lint-rules.test.ts` do painel (8 testes) falha nesta máquina porque o `eslint-plugin-react-hooks` não é resolvido no `node_modules`; o job `frontend` da CI está verde no mesmo commit. Um `pnpm install` limpo, com o pnpm 10.18.3, deve resolver a falha local (mesmo caso do R-01 da U4).

## Arquivos

- Nenhum arquivo de aplicação (`source-manifest.json` com `writes` vazio).
- Registros desta etapa: `code-summary.md`, `traceability.json`, `source-manifest.json` e as caixas marcadas de `code-generation-plan.md`.

## Assumptions & Open Questions

None.
