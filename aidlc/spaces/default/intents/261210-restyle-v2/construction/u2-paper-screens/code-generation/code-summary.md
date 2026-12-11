# Resumo do código — U2 `u2-paper-screens`

Base: `code-generation-plan.md` (Steps 1 a 9, aprovado), `unit-test-instructions.md`, o desenho funcional e não funcional desta Unit e o relatório da construção.

A U2 passou ao visual do canvas as telas do PAPER do convidado (W4 a W14), nos dois temas. O tema, o kit, a moldura, a CSP, a configuração e as pastas do REAL ficaram como estavam.

## Verificação

| Verificação | Resultado |
|---|---|
| Comando da Unit antes das mudanças (Step 1) | 47 suítes, 533 testes, todos verdes |
| Comando da Unit depois | 50 suítes, 587 testes, todos verdes |
| `jest --coverage`, suíte inteira do `apps/web` | 125 suítes, 1521 testes, todos verdes; linhas 94,73% (6834/7214), instruções 94,17%, ramos 87,53%, funções 90,92% |
| `tsc --noEmit` | sem erro |
| `eslint .` | sem erro |
| `prettier --check src e2e` | limpo; o `--check .` só acusa um arquivo ignorado pelo git (`apps/web/aidlc/.aidlc-sessions/…binding.json`, de 14/11), fora deste trabalho |

Os comandos rodaram pelos executáveis de `apps/web/node_modules/.bin/` (equivale a `pnpm exec`), com o Node 24. O `corepack pnpm` desta máquina traz o pnpm 12, que recusa o `packageManager: pnpm@10.18.3`.

**Testes não executados nesta etapa:** os specs de ponta a ponta (`verify.sh`) precisam do Docker, que não está de pé aqui. A prova é o run do `ci` do commit no ponto de controle da U2.

## Arquivos

**Criados**
- `apps/web/src/features/bots/BotStateBadge.tsx` e `BotStateBadge.test.tsx`
- `apps/web/src/features/data-requests/DataRequestStatusBadge.tsx` e `DataRequestStatusBadge.test.tsx`
- `apps/web/src/features/badge-variants.test.ts`

**Alterados, código**
- `apps/web/src/components/screen-classes.ts` (desvio 1)
- `features/bots/`: `BotList`, `BotsShell`, `BotModeFilter`, `BotCreate`, `SelectionStep`, `BotWizard`, `BotDetail`, `BotFilterPanel`, `LastCycleTokens`
- `features/pnl/`: `SignedValue`, `PnlModeBlock`, `PnlScreen`, `PeriodSelector`, `BotTradesTable`, `LedgerList`, `PnlDeletedRow`, `ComparisonView`
- `features/data-requests/`: `DataRequestList`, `DataRequestDetail`
- `features/auth/InviteScreen`, `features/reacceptance/ReacceptanceScreen`, `features/legal/LegalPage`

**Alterados, testes:** `BotList`, `BotDetail`, `LastCycleTokens`, `SignedValue`, `PnlModeBlock`, `PnlDeletedRow`, `ComparisonView`, `PnlScreen`, `DataRequests`, `LegalPage` e `ReacceptanceScreen`. Todos ganharam casos novos; só um caso existente foi ajustado (abaixo).

Nenhum arquivo removido. Sem mudança: `package.json`, lockfile, `jest.config.ts`, `eslint.config.mjs`, `Dockerfile`, `.github/`, `apps/web/e2e`, `src/components/ui`, `src/app` (com `theme.css` e `layout.tsx`), `middleware.ts`, `features/real` e `apps/admin`.

## Teste Jest ajustado

- `SignedValue.test.tsx`, caso "an unknown amount is the word with its reason…". Antes ele conferia a classe `text-unknown` (itálico), que saiu. Agora confere o selo neutro (`data-slot="badge"`, `bg-badge-neutral-bg`, `whitespace-normal`, `[overflow-wrap:anywhere]`). O comportamento conferido é o mesmo: mesmo `data-testid`, `data-status="UNKNOWN"`, a palavra com o motivo e nunca zero.

## Selos trocados

| Onde | Antes | Depois |
|---|---|---|
| `BotsShell`, `BotTradesTable`, `LedgerList`: rótulo PAPER | `state` | `paper` |
| `PnlScreen`: "sem liquidez" e "parcial" (`pnl-partial-tag`, achado pela guarda) | `state` | `warning` |
| `PnlDeletedRow`: "Excluído" | `state` | `neutral` |
| `BotList` (`bots-state-<id>`) e `BotDetail` (`bot-state`, tamanho `highlight`) | texto solto | `BotStateBadge` |
| `DataRequestList` (`data-requests-row-status`) e `DataRequestDetail` | texto solto | `DataRequestStatusBadge` |
| `unknown` em `BotList`, `SignedValue`, `PnlModeBlock` e `LastCycleTokens` | `<span>` itálico | `Badge` `neutral`, mesmo texto, `data-testid` e `data-status` |

Os sinônimos `state`, `simulated` e `unknown` continuam no `badge.tsx`, porque o `OrderStateBadge` do REAL ainda os usa. Eles saem na U3.

## Desvios do plano

1. **`components/screen-classes.ts` mudou.** Saiu `unknownValueClasses`, que nenhuma tela usa mais. Entraram quatro constantes compartilhadas:
   - `unknownBadgeClasses`;
   - `optionCardClasses`, os cartões de opção de W5 e W6;
   - `pillRadioClasses` e `pillRailClasses`, o trilho de pílulas de W8 e W4, com rádio nativo.
2. **`data-requests-row-status`** foi da `<td>` para o selo, com o mesmo texto; nenhum spec lê esse id. No detalhe, `data-request-detail-status` ficou no `<dd>`, com o selo dentro.
3. **`BotStateBadge`** ganhou as props `size` e `className`; o W7 usa o tamanho de destaque.
4. **W8**: os dois modos ficam um abaixo do outro em qualquer largura. Saíram as duas colunas a partir de 1280 px.
5. **BR5.3**: o erro e a versão não encontrada dos termos mantêm o aviso de hoje (o `Alert`). Um selo "Erro" seria texto novo, então o caso vai para a lista do fundador.
6. **Cabeçalho do `LegalPage`**: o link da marca mostra o `Logo`, com o mesmo nome acessível ("MemeTrade Analytics").
7. **Componentes sem mudança**, porque já usavam o kit da U1 e não tinham marcação a trocar: `ModeStep`, `RealBotLimitsStep`, `RealDiscoveryAcceptance`, `LimitFields`, `DetailShortcuts`, `BotNotFound`, os diálogos, `UndoToast`, `BotPnlLines`, `ProratedLines`, `ReconciliationPanel`, `TradeHypotheses`, `AccountScreen`, `TermsStatusPanel`, `DataRequestsSection`, `DataRequestForm`, `AccessSummaryView`, `LegalDocument`, `VersionHistory`, `RetentionTable`, `DeploymentFields`, `RequestButton`, `LegalSummary` e `TermsConsentBoxes`.

## Lista de intent futuro (BR2.3)

- A caixa "Comparar com o período anterior" de `WebPnl`: a tela de hoje não tem a função.
- O cartão "Ordens PAPER" de `WebPnl`: a API de hoje não entrega a contagem.

## Lista do fundador

- **Prova indireta do tema escuro:** a largura em 360 px e a CSP no tema escuro de W4 a W14 não têm spec automático. O claro é provado pelos specs do `verify.sh`, e o escuro pelas capturas. Um caso no tema escuro no spec de largura seria mudança no `verify.sh`, que é sua.
- **Selo "Erro" nos termos (BR5.3):** ficou o aviso de hoje, sem texto novo.
- **Run do `captures` da parte B2:** depende de você subir o `timeout-minutes` do `captures.yml` de 90 para 180.
- **Ponto de controle da U2:** a prova é o `verify.sh` pelo run do `ci` do commit, com a referência de 126 casos em 30 arquivos.

## Assumptions & Open Questions

None.
