## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-14T14:09:10Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u1-base-comum/nfr-requirements/security-requirements.md > CSP e estilo (NFR12.2 a NFR12.6) e Ameaças consideradas | O documento trata a CSP sem `'unsafe-inline'` como controle contra injeção de estilo e script, e NFR12.3 lista o `AdminLayout` entre os componentes protegidos por ela. No código, `apps/admin/src/middleware.ts` declara `style-src 'self' 'unsafe-inline'`, e só o `apps/web` tem `style-src` com nonce. No admin, a CSP não barra estilo inline, e o spec da fatia (NFR12.6) só coleta violações do web. O único controle do admin é o ESLint `react/forbid-dom-props` e `forbid-component-props` em `eslint.config.mjs`. A ameaça "injeção de estilo" fica com uma garantia que não existe no admin. | Escrever em NFR12.2 e na tabela de ameaças que o admin mantém `'unsafe-inline'` em `style-src` (sem mudança nesta Unit), e que lá o controle é o ESLint mais um teste Jest que falha se `AdminLayout`, `PageHeading` ou `NavItem` gerarem o atributo `style`. Dizer também que o spec da fatia cobre só o web. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u1-base-comum/nfr-requirements/performance-requirements.md > NFR13.1 | O teto de 105 KB não é conferido por nenhum teste. O `font-guard.test.ts` confere só a lista fechada de arquivos, a licença e a paridade, e não mede bytes (nenhuma asserção de tamanho no teste de hoje). Os números batem: os cinco WOFF2 de hoje somam 79.276 bytes (cerca de 79 KB) e, com o 500 de cerca de 22 KB, dão cerca de 101 KB, com folga de 4 KB. Um arquivo de 500 maior que o previsto passaria em silêncio. | Ou o `font-guard.test.ts` ganha uma asserção de soma de bytes de `src/app/fonts/*.woff2` (no máximo 105 KB), ou NFR13.1 passa a dizer que a conferência é só a revisão do resumo da Unit. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u1-base-comum/nfr-requirements/security-requirements.md > NFR13.4 e NFR13.5 | O `src/app/fonts/OFL.txt` lista os arquivos um a um (Plus Jakarta 400/600/700 e JetBrains Mono 400/600, "Fontsource 5.3.0"). O 500 novo não aparece, e nada exige atualizar o `OFL.txt`. NFR13.5 fala de "tamanho e hash" sem dizer contra o quê. A origem é o `@fontsource/jetbrains-mono` 5.3.0, mas o documento não cita a versão. | Acrescentar a NFR13.4 que o `OFL.txt` dos dois apps lista o arquivo `jetbrains-mono-latin-500-normal.woff2`. Em NFR13.5, fixar a versão do pacote Fontsource (5.3.0) e dizer que o hash é o do arquivo publicado nessa versão. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u1-base-comum/nfr-requirements/traceability.json > coverage de NFR1, NFR4 e NFR10 | Os alvos listam só IDs novos da Unit (NFR1.4 a 1.6, NFR4.3 a 4.4, NFR10.4 a 10.5). Os IDs que `requirements-analysis/requirements.md` define (NFR1.1 a 1.3, NFR4.1 e 4.2, NFR10.1 a 10.3) não aparecem em nenhum alvo. NFR1.4 e NFR1.5 repetem NFR1.1 e NFR1.2, e NFR1.6 repete NFR1.3. NFR10.1 ("Pular para o conteúdo" é a primeira parada do Tab) só existe dentro do texto de NFR10.4. O mapa fica ambíguo para quem rastreia pelo ID de origem. As linhas N/A de NFR5 a NFR8 são válidas, porque a busca e o portão de carga são da u2. | Citar os IDs de origem nos alvos (por exemplo, "NFR1.1 e NFR1.4") ou reaproveitar os IDs de origem nos requisitos, para que NFR10.1 a 10.3, NFR1.1 a 1.3 e NFR4.1 e 4.2 tenham linha própria. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u1-base-comum/nfr-requirements/performance-requirements.md > NFR3.2 | O "Como é conferido" é `bash scripts/verify-checkpoint.sh`. A regra de `team.md` e `project.md` diz que esse script não roda mais o `verify.sh` local e que a prova é o run verde do `ci` do commit. O texto mistura as duas coisas e pode sugerir um run local. | Escrever que a prova é o run verde do `ci` (jobs `smoke` e `e2e`) do commit, e que o `verify-checkpoint.sh` só confere árvore limpa e commit no remoto. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Tamanhos de fonte (`ls -l` em `apps/web` e `apps/admin` `src/app/fonts`) | 21168 + 21860 + 11816 + 12188 + 12244 = 79276 bytes; arquivos idênticos nos dois apps | O "79 KB" está certo, e o 500 de cerca de 22 KB é plausível (os pesos 400 e 600 têm 21 a 22 KB). O teto de 105 KB cabe, mas nenhum teste o impõe. |
| Versões em `package.json` (web e admin) | `next` 15.5.28, `react` 19.2.9, `tailwindcss` 4.3.5, `lucide-react` 1.84.0 | Batem com `tech-stack-decisions.md` e NFR13.3. |
| CSP em `apps/web/src/middleware.ts` | `style-src 'self' 'nonce-…'`, `font-src 'self'` | NFR12.2 está correto para o web. |
| CSP em `apps/admin/src/middleware.ts` | `style-src 'self' 'unsafe-inline'` | Confirma o achado Major. |
| Código de hoje (`layout.tsx`, `font-guard.test.ts`, ThemeScript) | Fontes por `next/font/local` com JetBrains Mono 400 e 600; `dangerouslySetInnerHTML` só em `ThemeScript.tsx` (e nos testes de guarda); `ThemeScript` presente nos dois apps; ESLint do admin proíbe `style` | Coerente com NFR12.3, NFR12.5 e NFR13.4. O `font-guard` precisa passar a esperar o 500 (já previsto na Q1). |
| `keyboard.spec.ts` e limite de login | O spec existe e cita o limite de 10 por minuto por IP (BR1.11) | NFR3.1 e NFR10.4 têm alvo real. |
| `apps/admin/src` catálogos de texto | `lib/i18n/messages.ts`, `features/real/messages.ts` e `features/legal/messages.ts` | NFR14.3 cobre todos os catálogos do admin. |

### Summary

O conjunto é mensurável, não contradiz `team.md` nem o desenho funcional, e os números de fonte conferem. O ponto principal é que o texto de segurança promete a CSP estrita também para o admin, que mantém `'unsafe-inline'` em `style-src`. Os demais itens são ajustes de redação e rastreio, que não bloqueiam. Verdict: READY.
