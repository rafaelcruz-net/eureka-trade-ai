# Desenho de desempenho — U2 `u2-paper-screens`

Base: `construction/u2-paper-screens/nfr-requirements/performance-requirements.md` (NFR6.1, NFR7.1, NFR7.2, NFR12.1) e `tech-stack-decisions.md`, `construction/u2-paper-screens/functional-design/functional-spec.md` e `frontend-components.md`, e `inception/contract-design/contract-summary.md` (C1 a C3).

A U2 não muda carga, chamada à API nem servidor. O desenho trata de três pontos: a cobertura dos componentes novos, a largura em 360 px e o run do `captures`.

## Cobertura (NFR6.1)

- `BotStateBadge` (`features/bots/BotStateBadge.tsx`) e `DataRequestStatusBadge` (`features/data-requests/DataRequestStatusBadge.tsx`) ganham um teste Jest cada, ao lado do arquivo: um caso por estado (variante e texto) e o `data-testid` repassado.
- O mapa de estado para variante é uma tabela constante, exportada e percorrida pelo teste, nos dois selos.
  - Na compilação, o mapa é um `Record<BotState, BadgeVariant>` (e `Record<DataRequestStatus, BadgeVariant>`). Um estado novo do contrato sem entrada falha no `tsc` do job `frontend` da CI, porque o Jest (SWC) não confere tipos.
  - Na execução, se chegar um valor fora do mapa, os dois selos mostram `neutral` com o texto recebido, sem erro na tela.
- Os selos neutros de `unknown` de `BotList`, `SignedValue`, `PnlModeBlock` e `LastCycleTokens` ganham casos nos testes Jest de cada componente. Cada caso confere o texto de hoje com o motivo, o `whitespace-normal` e o `[overflow-wrap:anywhere]`, e o `data-testid` e o `data-status` onde existem hoje.
- O `jest.config.ts` do `apps/web` não muda: o piso de 80% e o `collectCoverageFrom` ficam como estão, e a revisão do código confere o diff.

## Largura em 360 px (NFR7.1, NFR7.2)

- As tabelas largas de W4 e W8 continuam no `TableScroll` de hoje (`role="region"`, `aria-label`, `tabIndex=0`). A U2 só troca as classes do cartão em volta.
- O selo neutro de um `unknown` com motivo (`BotList`, `SignedValue`, `PnlModeBlock`, `LastCycleTokens`) recebe `whitespace-normal` e `[overflow-wrap:anywhere]` por `className`. Assim também quebra um motivo com um identificador longo, sem espaço. O `AssessmentPanel` da U1 já faz o mesmo com `whitespace-normal`. O `Badge` do kit não muda (C3).
- A conta do smoke provavelmente não gera `unknown` com motivo nessas telas, então nenhum spec de 360 px exercita esse caso. A prova é o teste Jest da classe, mais as capturas.
- Os cartões de resumo, os trilhos de período e os grupos de botões usam `flex-wrap` ou `grid` com `minmax`, sem largura fixa maior que 328 px (360 px menos as margens de 16 px).
- Prova: no tema claro, os specs de largura do `verify.sh`; no tema escuro, as capturas de 360 px do `captures`, conferidas pelo fundador. O tema escuro só troca cores e não muda medidas: as variáveis das duas paletas são as mesmas (NFR2 da U1). Por isso a largura do claro vale para o escuro, e a captura é a conferência visual. Essa prova do escuro é indireta, assim como a da CSP no escuro (NFR3.1). O desenho a aceita, e ela entra na lista do fundador no resumo da Unit. Se ele quiser prova automática, um caso no tema escuro no spec de largura é mudança no `verify.sh`, e essa mudança é dele.

## Run do `captures` (NFR12.1)

- Nenhuma mudança na suíte `e2e-captures`: ela já fotografa todas as telas nos dois temas desde a U1.
- O run da parte B2 só começa depois que o fundador sobe o `timeout-minutes` do `captures.yml` para 180. Se o run passar do limite, o caso vai ao fundador antes de dividir o run.

## Assumptions & Open Questions

None.
