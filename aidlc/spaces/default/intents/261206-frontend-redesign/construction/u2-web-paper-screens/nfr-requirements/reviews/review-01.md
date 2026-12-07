## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-07T02:42:00Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/nfr-requirements/performance-requirements.md > NFR6.2 | O requisito diz "sem rolagem lateral em 360 px nas telas W4 a W14" e marca portão "sim, falha o spec", mas os specs citados não cobrem todas as telas. Conferido em `apps/web/e2e`: os specs de 360 px abrem só `/bots`, `/bots/[botId]`, `/pnl`, `/` e `/bots?mode=REAL` (`zz-paper-real-unico`, `zz-bot-deletion`, `zz-discovery-paper`), e o de 320 px abre só `/privacidade` e `/termos` (`legal-documents`). Nenhum spec mede `/bots/new`, `/bots/new/[botId]`, `/conta`, `/convite`, `/convite/[codigo]` nem `/novo-aceite`. Para essas seis rotas o portão é nominal: a regra do `project.md` ("o spec de ponta a ponta confere a largura de 360 px de cada tela nova") não tem verificação nelas, e o `team.md` proíbe mudar os specs existentes. | Listar em NFR6.2 quais rotas cada spec de hoje cobre e quais ficam sem cobertura. Para as seis rotas descobertas, exigir um spec novo de largura em 360 px (que o responsável acrescenta ao `verify.sh`, sem alterar specs existentes) ou registrar como decisão do responsável que a conferência é manual no ponto de controle. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/nfr-requirements/traceability.json > coverage NFR2 e NFR5 | NFR2 (piso de 80% de cobertura) e NFR5 (acessibilidade) estão como N/A, mas a U2 cria código novo (`DetailShortcuts`, `LegalDocument` com índice lateral, reescrita das telas) sujeito a esse piso e aos critérios de teclado e foco (BR2.16). Nenhum requisito desta Unit nomeia uma verificação para eles. | Trocar o N/A por referência ao piso do Jest e ao teste de contraste da U1, ou acrescentar um NFR2.x e um NFR5.x curtos apontando a verificação (Jest com `coverageThreshold` e teste do foco levado ao título pelo `DetailShortcuts`). | New |
| R-03 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/nfr-requirements/performance-requirements.md > NFR7.3 | A meta de "no máximo 200 ms" nas transições da U2 tem como verificação só o teste Jest do `DetailShortcuts` e os diálogos da U1. As demais telas (hover e foco nos cartões e tabelas) não têm verificação da duração. O `theme.test.ts` atual só confere o `prefers-reduced-motion` global. | Dizer que a duração das telas da U2 vem do teste de tema da U1 (se ele cobre a duração) ou limitar NFR7.3 ao que é de fato verificado. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| grep `apps/web/package.json` e `real-lint.test.ts` | `dependencies` fechadas por igualdade exata (5 pacotes `@radix-ui/*`, `lucide-react` etc.) | Confirma NFR4.6 e NFR9.7: qualquer pacote novo falha o teste |
| grep `apps/web/eslint.config.mjs` | `react/forbid-dom-props`, `react/forbid-component-props` e `react/no-danger` em erro | Confirma NFR3.7 |
| grep `setViewportSize` em `apps/web/e2e` | 360 px e 320 px medem só parte das rotas da U2 | Origem do achado Major em NFR6.2 |
| Seção 5 do `code-summary.md` da U1 | Todas as 11 rotas de NFR9.5 estão na tabela "depois" | Referência de "antes" válida |

### Summary

As metas de segurança, dependências e tamanho do JavaScript são coerentes com a U1 e verificáveis por testes existentes. O principal risco é o portão de 360 px de NFR6.2, que na prática não mede seis das onze rotas da Unit; com um Major e dois Minor, o artefato é implementável.
