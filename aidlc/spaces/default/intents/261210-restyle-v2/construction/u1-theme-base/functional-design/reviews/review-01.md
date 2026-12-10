## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-10T18:34:04Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261210-restyle-v2/construction/u1-theme-base/functional-design/rules.md > BR1.3 e BR1.5 (valores de `--input` do C1) | Os valores do C1 para `--input` (claro `#D5D9E2`, escuro `#33363D`) dão contraste de 1,41:1 e 1,51:1 sobre `--card` e 1,32:1 e 1,63:1 sobre `--background`, bem abaixo dos 3:1 que BR1.3 e AC1.1.3 exigem para a borda de campo. O `UI_PAIRS` atual de `lib/theme/contrast.ts` mede `input` contra background, card e popover. O teste de contraste vai falhar na primeira execução e o desenho só diz, em geral, "ajusta no tema e vai ao fundador" (BR1.5), sem dizer qual é o valor, nem se o canvas separa a borda visual da borda de 3:1. | Registrar no desenho que o `--input` do canvas reprova o 3:1 e decidir já: um valor de `--input` que passe nas duas paletas (listado ao fundador) ou uma variável separada para a borda decorativa do cartão. Levar essa lista ao resumo da Unit como caso conhecido, não como surpresa da Geração de Código. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u1-theme-base/functional-design/frontend-components.md > `badge.tsx` e `ThemeScript` (contra C3 e C2 do contract-summary.md) | O desenho mantém as variantes antigas como sinônimos no `cva` e define o padrão `neutral` (Q2), enquanto o C3 v2 diz `variant` obrigatório e lista `removed_variants`. Para o `ThemeScript`, o C2 declara `nonce: string` obrigatório e o desenho usa `nonce?: string` que não renderiza sem nonce (Q4). As duas escolhas foram aprovadas nas respostas, mas o contrato que a U2, a U3 e a U5 leem continua dizendo o contrário. | Acrescentar ao desenho a nota de que o C3 e o C2 mudam (padrão `neutral` e sinônimos transitórios; `nonce` opcional) e atualizar os dois contratos no mesmo commit, com a data de remoção dos sinônimos. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u1-theme-base/functional-design/frontend-components.md > Componentes alterados | A lista não cita `theme.test.ts`, que hoje fixa `color('input')` em `#66728a` e a `--font-sans` na Inter, nem o `badge` e o `ThemeToggle` com testes novos, nem a posição da exceção `react/no-danger` no `eslint.config.mjs` (que tem seis blocos com a regra, e a exceção precisa vir depois de todos). Sem isso, a Geração de Código descobre os ajustes pela falha. | Listar os testes Jest que mudam (`theme.test.ts` e o de contraste) e dizer que o bloco de exceção do ESLint fica depois dos blocos existentes e vale só para `src/lib/theme/ThemeScript.tsx`. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u1-theme-base/functional-design/rules.md > BR3.1 | A regra de "primeira pintura já escura" não diz como o teste a observa. Um spec que olha a classe depois da hidratação passa mesmo com o piscar; o risco R-02 é justamente o piscar. | Dizer que o spec confere a classe `dark` no `<html>` no `DOMContentLoaded`, antes da hidratação (por exemplo, com o JavaScript do React atrasado ou bloqueado), e que o teste Jest compara o texto do script. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Cobertura AC x BR (US1.1 a US1.7, 28 ACs) | PASS | Todo AC aparece em `traceability.json` e tem BRx.y existente em `rules.md`; nenhuma regra órfã de fonte. |
| Verificação de contraste do C1 (WCAG, calculada à mão) | FAIL em `--input` | Confirma o finding Major; `--ring`, `--warning` e o par do admin passam. |
| Conferência do código atual do `apps/web` | PASS | `layout.tsx` já lê `x-nonce`, `theme.css` e `contrast.ts` aceitam a extensão, o mock de fonte fica em `jest.setup.ts`; nada impede a implementação. |

### Summary

O desenho cobre todos os ACs, mantém a CSP, o conjunto de pacotes e os specs intactos e respeita o escopo do `apps/web`. O ponto real é que os valores de `--input` do canvas reprovam o contraste que o próprio desenho exige; o ajuste deve ser decidido agora. Os demais itens são acertos de contrato e de testabilidade.
