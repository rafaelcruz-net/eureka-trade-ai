## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-11T12:19:00Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261210-restyle-v2/construction/u4-admin/nfr-design/security-design.md > "Selo e estados" > Mapa de estados; performance-design.md > Cobertura > Mapa de estados; logical-components.md > linha "Mapa de estados" | O desenho diz que toda família do mapa é um `Record<chave, BadgeVariant>` tipado pelo enum do `schema.d.ts`, que o `tsc` acusa chave faltante ou inexistente e que o teste tem "uma linha por chave do tipo gerado". Isso é falso para duas famílias. Em `apps/admin/src/lib/api/schema.d.ts`, `RealAdminReleaseSummary.state` (linha 1204, BR3.4) e o `state` da divergência (linha 1154, BR3.5) são `string?`, não uniões. As telas já tratam essas chaves como `Record<string, string>` (`features/real/messages.ts`: `release`, `divergences.states`). Só as famílias de convite, pedido LGPD, fonte de dados e meta têm união gerada. Para liberação e divergência o `tsc` não acusa estado novo ou removido, e o teste por chave não tem tipo de onde partir. A defesa que sobra é só o `neutral` em runtime, e o texto do desenho promete mais. | Reescrever o desenho do mapa separando as famílias: as quatro com união gerada ficam com `Record` tipado, e liberação (NONE, QUARANTINE, ACTIVE, BLOCKED, REVOKED) e divergência (OPEN, COMPENSATED, RESOLVED) ficam com uma lista de chaves declarada no módulo do mapa, conferida por teste Jest contra as chaves dos catálogos `release` e `divergences.states`. Ajustar a coluna "Isolamento" de logical-components.md para não prometer o `tsc` nessas duas famílias. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u4-admin/nfr-design/security-design.md > "Tema, contraste e paridade" (NFR1.1, NFR2.1) | O `theme.css` do admin só troca `--primary`, `--ring` e `--muted` (linhas `admin_*` do C1). `--accent`, `--accent-foreground` e `--link` continuam azuis, e o kit copiado os usa: `components/ui/button.tsx` (variantes outline e ghost, `hover:bg-accent`). Os botões do admin teriam hover azul sob a marca grafite, e o desenho não diz se isso é intencional. Os pares de contraste listados cobrem o grafite, o item ativo sobre `--muted` e o anel, mas não `accent-foreground` sobre `accent` nem `link` no admin. | Registrar que o azul de `--accent` e `--link` no admin é aceito pelo C1 e vai para a lista do fundador, ou levar uma linha `admin_*` nova ao C1. Em qualquer caso, incluir os pares `accent-foreground`/`accent` e `link` nos testes de contraste do admin. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261210-restyle-v2/construction/u4-admin/nfr-design/security-design.md > "Selo e estados" > Texto e símbolo | A regra "um símbolo só fica onde um teste ou spec lê esse texto" é enumerada de forma incompleta. O código do admin tem também `⛔ ` e `○ ` em `RealKillSwitchScreen.tsx`, `✅ ` em `KillSwitchPage.tsx` e `⛔ ` em `RestrictedAccess.tsx`. Só "◆ REAL", `🛑`, `⊘` e "os do kill switch" são citados, sem dizer quais ficam e quais saem. Hoje só `layout.test.tsx` lê o `🛑` de forma explícita. | Listar cada símbolo do admin com o veredito (fica porque o teste X o lê, ou sai) para a lista do fundador ficar fechada e o NFR8.1 ser conferível. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência manual de upstream-coverage e traceability | OK: os 15 NFRs do `nfr-requirements` (NFR1.1 a NFR13.1) estão em `traceability.json` com alvo, e as BR citadas (BR1.1 a BR6.1) existem em `rules.md` | Sem lacuna de cobertura |
| Conferência contra o código: `middleware.ts` do admin | OK: já gera o nonce, o repassa em `x-nonce` e tem `'strict-dynamic'`. O `style-src` tem `'unsafe-inline'`, como o NFR3.2 diz | O script do tema roda sob a CSP sem mudança |
| Conferência contra o código: `app/layout.tsx` do admin | OK: `force-dynamic`, sem `<head>` explícito e sem leitura do nonce. O web já faz o desenho (`headers()` e `ThemeScript`) | A cópia é viável |
| Conferência contra o código: ESLint do admin | OK: `react/no-danger`, `forbid-dom-props` e `forbid-component-props` em `error`. `localStorage` proibido só nas pastas do REAL | O bloco de exceção só para o `ThemeScript.tsx` é possível e deve vir depois do bloco `src/**` |
| Conferência contra o código: `dialog.tsx`, `badge.tsx` e `theme.css` do admin | OK: o overlay ainda é `bg-black/60` e o `--overlay` já existe no `theme.css` copiado. O selo ainda tem as quatro variantes antigas. O `theme.css` do admin é hoje idêntico ao do web | O desenho parte do estado real |
| Conferência contra o código: `schema.d.ts` do admin | FALHA parcial: ver o finding Major sobre liberação e divergência | A promessa de tipagem não vale para duas famílias |

### Summary

O desenho é implementável e coerente com o código atual: CSP sem mudança, script com nonce, kit e runtime copiados do web, sem pacote novo e com as pendências do fundador explícitas. O ponto a corrigir é o mapa de estados, que promete ao `tsc` uma garantia que o `schema.d.ts` não dá para a liberação do REAL e para a divergência. Há uma questão menor sobre as cores azuis de `--accent` e `--link` no admin grafite e uma sobre a lista de símbolos.
