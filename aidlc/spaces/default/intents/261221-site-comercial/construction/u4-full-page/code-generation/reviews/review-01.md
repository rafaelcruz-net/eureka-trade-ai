## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-22T23:24:13Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u4-full-page/code-generation/code-summary.md > "Comparação com o canvas", linhas 76 a 95 | A tabela de desvios não cita as cores dos selos no tema escuro, que diferem do canvas. Completa: texto #86efac no site e #3DD68C no canvas (fundo #123323 e #12261D). Parcial: #f5d27a e #F5C451. REAL: fundo #2a2045 e #261B40. PAPER: fundo #1b2240 e #1B2140. Valem as cores do app (`apps/site/src/app/theme.css`), mas `design-system-mapping.md` diz que essa diferença entra na tabela, e é por ela que o fundador aprova os desvios (AC1.1.4). | Acrescentar o desvio dos selos no tema escuro às linhas "Chamada principal e prévia" e "Simulado e real" da tabela. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261221-site-comercial/inception/refined-mockups/mockups.md > T2 (linhas 119 e 120) e desvio D3 (linha 241) | O corte passou para 1120 px em `requirements.md` e `stories.md`, mas as telas refinadas ainda dizem coluna única abaixo de 1440 px e links de seção escondidos abaixo de 1024 px. O código segue 1120 px. A especificação funcional diz que o D3 vale abaixo de 1120 px, mas quem aprovar o D3 por `mockups.md` lê outro número. | Registrar o corte de 1120 px no D3 e em T2, ou escrever o D3 já corrigido na tabela do resumo da Unit. | New |
| R-03 | Minor | apps/site/src/components/Badge.tsx > VARIANTS (linha 1) | `design-system-mapping.md` diz que selo e cartão são cópias do kit do `apps/web`, com paridade conferida. O selo entregue é um componente próprio do site, com cinco variantes, sem teste de paridade, e os cartões são classes soltas nas seções. O resumo diz "Desvios do plano: Nenhum" e não registra a diferença. O efeito é o selo do site poder se afastar do selo do app sem nenhum teste falhar. | Registrar no resumo da Unit que o selo e os cartões são próprios do site, ou acrescentar um teste que compare as classes de cor das variantes do selo com as do app. | New |
| R-04 | Minor | apps/site/src/lib/i18n/messages.test.ts > "has the texts of the canvas, word for word, in every section" (linhas 63 a 85) | O teste só confere que cada texto do catálogo existe em algum ponto do HTML do canvas. Um texto do canvas que falte no catálogo não é apanhado, e uma palavra curta como "Token" ou "Preço" passa em qualquer lugar. Conferi as seções à mão contra `Main.dc.html` e hoje não falta texto nenhum. | Se o teste deve proteger o T3, conferir também o sentido inverso (cada texto visível do canvas presente na página gerada, com a lista fechada de exceções). | New |
| R-05 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u4-full-page/code-generation/code-summary.md > "Resultados" e "Testes escritos e não executados" (linhas 40 a 62) | Não rodei o ponta a ponta, porque o pedido de revisão excluiu Playwright e Docker. Os "13 verdes" locais e o peso medido não foram conferidos por mim. O próprio resumo diz que dois casos (API e admin) e os três links legais contra o app de verdade ainda não rodaram. O alvo dos links existe no código do app: `/termos` e `/privacidade` são montadas no servidor e `#legal-risk-heading` está em `LegalDocument.tsx`. | Tratar o run verde do `ci` do commit (`smoke` e `e2e`) como condição do ponto de controle da U4. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `(cd apps/site && corepack pnpm exec jest --coverage)` | PASS: 14 suítes, 361 testes; linhas 93,89% (492/524) | Confere com o resumo da Unit; acima do piso de 80% |
| `pnpm lint` e `pnpm format:check` em `apps/site`; `tsc --noEmit` | PASS, sem saída de erro | Sem achado |
| `tsc --noEmit` em `apps/web`; `eslint` e `prettier --check` em `e2e/site-waitlist` | PASS | O spec alterado compila e está formatado |
| Leitura de `apps/site/out` (build local já existente) | Nenhum `style=` nem `<style>`; um hash de script; sem `'unsafe-inline'`; sem origem de terceiro (só app, API e o namespace do SVG) | A CSP segue as regras do projeto; não refiz o build |
| `git status` em `apps/admin`, `apps/web/src`, `apps/api`, `scripts`, `.github` | Sem mudança vinda desta Unit | Confere com o resumo |
| Playwright, `scripts/verify.sh`, Docker | Não rodados (excluídos pelo pedido de revisão) | Ver o último achado |

### Summary

Não achei falha de comportamento: a ordem das seções, os textos do canvas, o estado sem JavaScript, o acordeão, o foco da região da prévia, o destino `#convite` e a separação entre PAPER e REAL estão como o desenho pede. Os cinco achados são menores: registros que faltam na lista de desvios, um teste de texto que só confere um sentido e o ponta a ponta que ainda depende do `ci`.
