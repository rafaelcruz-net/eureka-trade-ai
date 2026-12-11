# Desenho de desempenho — U3 `u3-real-screens`

Base: `construction/u3-real-screens/nfr-requirements/performance-requirements.md` (NFR6.1, NFR7.1, NFR7.2, NFR12.1) e `tech-stack-decisions.md`, `construction/u3-real-screens/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`, e `inception/contract-design/contract-summary.md`.

A U3 não muda carga, chamada à API nem servidor. O desenho cobre três pontos: a cobertura do que entra, a largura em 360 px e o run do `captures`.

## Cobertura (NFR6.1)

- **`OrderStateBadge`** ganha `OrderStateBadge.test.tsx` ao lado do arquivo:
  - um caso por estado, conferindo a variante pela classe do par do selo, o símbolo e o texto;
  - o estado fora do mapa em `neutral`, com o código cru;
  - o valor reservado só no `AMBIGUOUS`;
  - o `testId` repassado.
- **O mapa de estado para variante** é uma tabela constante, exportada e percorrida pelo teste:
  - O tipo é `Record<OrderState, BadgeVariant>`, com `OrderState` como a união dos oito estados do catálogo. O `Record` só garante a completude do mapa: a propriedade `state` do `OrderStateBadge` continua `string`, como hoje, e o `OrdersScreen` não muda. Um teste confere que as chaves do mapa são as mesmas de `realMessages.orderStates`, então um estado novo no catálogo sem entrada no mapa falha no Jest.
  - Na execução, um valor fora do mapa vira `neutral` com o texto recebido, sem erro na tela.
- **A função de sinal para `bigint`** em `money.ts` ganha casos em `money.test.ts`:
  - positivo, negativo e zero;
  - o `lamportsSign(texto)` de hoje continua com os casos dele e passa a chamar a nova.
- **`real-look.test.tsx`** ganha casos para:
  - a cor de `--gain` e `--loss` do `RealPnlCard` pelo sinal;
  - o `font-mono` dos valores;
  - o cartão de opção escolhido do modo;
  - o trilho das abas.
- **O `jest.config.ts`** do `apps/web` não muda: o piso de 80% e o `collectCoverageFrom` ficam, e a revisão do código confere o diff.

## Largura em 360 px (NFR7.1, NFR7.2)

- **W20:**
  - continua com as duas formas de hoje, a tabela no `TableScroll` acima do ponto de quebra e os cartões abaixo dele, trocadas por classes do Tailwind;
  - a U3 não muda o ponto de quebra.
- **`OrderStateBadge`** continua com `whitespace-normal`. O valor reservado longo quebra dentro da célula ou do cartão, e o teste confere a classe.
- **A grade das partes do saldo (W15)** usa a `realGridClasses` de hoje (`minmax(min(100%,13.75rem),1fr)`), que vira uma coluna em 360 px.
- **Cartões, trilho das abas, cartões de opção do modo e grupos de botões** usam `flex-wrap` ou `grid`, sem largura fixa maior que 328 px.
- **Endereços e valores longos** ficam com `[overflow-wrap:anywhere]`, que a `realMainClasses` já aplica, mesmo com a `font-mono`.
- **Prova:**
  - tema claro: os specs de largura do `verify.sh`. O `real-ui` mede `/real`, `/real/ordens` e `/real/deposito-saque`, e o `u3-real-csp` mede W15, W18, W19 e W20. Nenhum spec mede a ativação (W16) em estado de ativação: o `u3-real-csp` só confere o redirecionamento de `/real/ativacao` com carteira ativa. Como os specs não mudam nesta troca de visual, a largura de W16 em 360 px, nos dois temas, entra como item obrigatório da lista do fundador, conferida nas capturas. Um caso novo de largura para W16 seria mudança no `verify.sh`, que é do fundador;
  - tema escuro: as capturas de 360 px. O escuro só troca cores e não muda medidas, então a largura do claro vale para ele, e a captura é a conferência visual. A conferência do escuro em 360 px e na CSP, de W15 a W20, é item obrigatório da lista do fundador no resumo da U3.

## Run do `captures` (NFR12.1)

- A suíte `e2e-captures` não muda, porque já fotografa as telas do REAL nos dois temas desde a U1.
- O run da parte B3 só começa depois que o fundador sobe o `timeout-minutes` do `captures.yml` para 180. Se o run passar do limite, o caso vai ao fundador.

## Assumptions & Open Questions

None.
