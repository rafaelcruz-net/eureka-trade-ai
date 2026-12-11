## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-11T03:02:44Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261210-restyle-v2/construction/u3-real-screens/nfr-design/performance-design.md > Largura em 360 px, Prova | O desenho afirma que os specs `real-ui`, `u3-real-csp`, `zz-real-close-delete` e `zz-real-discovery` provam que nenhuma tela de W15 a W20 rola para o lado em 360 px no tema claro. Nenhum deles mede a tela de ativação (W16) em estado de ativação. O `real-ui` mede 320 px só em `/real`, `/real/ordens` e `/real/deposito-saque`. O `u3-real-csp` mede W15, W18, W19 e W20, e em W16 só confere o redirecionamento de `/real/ativacao` para `/real` com carteira ativa. O `zz-real-close-delete` e o `zz-real-discovery` medem telas de bots e de P&L. A ativação (três passos, sem trilho) é a tela com mais texto e botões em coluna, e só os testes Jest a cobrem. | Dizer na prova que W16 não tem medida de largura no `verify.sh`. Escolher uma de duas saídas: (a) pedir na Geração de Código uma medida de 360 px da ativação com uma carteira ainda não ativada, num spec novo ou num caso novo de spec já existente, ou (b) registrar a ativação como item obrigatório da lista do fundador nos dois temas, junto das capturas de 360 px. A mesma correção vale para a NFR7.1 do `performance-requirements.md`. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u3-real-screens/nfr-design/security-design.md > Valores do REAL e separação dos modos | O desenho cria `solSign(lamports: bigint)` em `features/real/money.ts`. O `apps/web/src/features/pnl/money-format.ts` já exporta `solSign(lamports: string)`, que chama `lamportsSign` e é usada em `BotList.tsx` e `PnlModeBlock.tsx`. Passam a existir duas funções com o mesmo nome e assinaturas diferentes, e o auto-import pode escolher a errada (um `bigint` onde se espera texto). | Dar à função nova um nome sem colisão (por exemplo `signOfLamports`) ou registrar no desenho a diferença entre as duas. Conferir que o `pnl/money-format.ts` continua passando por `lamportsSign`, que agora chama a função nova. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u3-real-screens/nfr-design/performance-design.md > Cobertura (NFR6.1), mapa de estado para variante | O desenho tipa o mapa como `Record<OrderState, BadgeVariant>` e diz que um estado novo sem entrada falha no `tsc`. O código de hoje recebe `state: string` (`OrderStateBadge.tsx`, `ICONS: Record<string, string>`), e o desenho também exige que um valor fora do mapa vire `neutral` na execução. O texto não diz qual é o tipo da propriedade `state`. Se virar `OrderState`, o `OrdersScreen` e os testes precisam de conversão. Se ficar `string`, o `tsc` não cobre o estado novo na tela. | Declarar que a propriedade `state` continua `string`, que o `Record<OrderState, BadgeVariant>` só garante a completude do mapa, e como o `OrderState` se liga ao catálogo `realMessages.orderStates` (por exemplo, um teste que compara as chaves dos dois). | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência manual do código (`badge.tsx`, `badge-variants.test.ts`, `badge-alert.test.tsx`, `OrderStateBadge.tsx`, `money.ts`, `verify.sh`, `e2e/`) | Sinônimos `state`, `simulated` e `unknown` só em `OrderStateBadge.tsx` (`state`) e em `badge-alert.test.tsx`; o `admin` tem cópia própria, fora da U3. `verify.sh` lista 30 arquivos de spec, o que bate com a referência de 126 casos em 30 arquivos. | A saída dos sinônimos num só commit é viável e coerente. O `tsc --noEmit` pega o uso restante de variante, e a guarda pega texto e `badgeVariants` montado. |
| `traceability.json` do estágio | Os 12 IDs NFR (3.1, 5.1, 5.2, 6.1, 7.1, 7.2, 8.1, 8.2, 9.1, 10.1, 11.1, 12.1) têm alvo `OK`. | Cobertura completa dos requisitos que a U3 recebeu. O alvo da NFR7.1 herda a lacuna do primeiro achado. |

### Summary

O desenho é coerente: sem servidor, sem pacote novo, sem mudança de CSP, saída dos sinônimos do selo segura num só commit, e o saque do REAL intocado. A ressalva mais relevante é que a prova de largura em 360 px não mede a tela de ativação W16, o que se resolve com um spec pequeno ou com a lista do fundador. Os dois achados menores são de nome e de tipo.
