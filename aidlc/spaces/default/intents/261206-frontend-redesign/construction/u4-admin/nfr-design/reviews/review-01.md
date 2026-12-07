## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-07T13:55:03Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/nfr-design/security-design.md > 1. Camadas > O spec `e2e/u4-admin-width`, passos 2 e 3 | O desenho não diz como o spec chega a cada tela de A1 a A17. O token do admin fica só em memória e a página se reidrata pelo cookie de renovação (`AdminSessionProvider`, `refreshSession`), então um `page.goto` por tela funciona, mas faz uma renovação por navegação. Em 360 px os links `admin-nav-*` ficam dentro do menu em painel, e o `u8-admin-feedback` navega clicando neles. Quem implementar terá de adivinhar entre `goto` e clique no menu, e se há limite de taxa na renovação. | Registrar no desenho o método de navegação do spec (por exemplo, `goto` com a sessão por cookie, ou menu em painel mais clique) e confirmar que o número de renovações de A1 a A17 cabe no limite do endpoint de renovação. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/nfr-design/security-design.md > O spec `e2e/u4-admin-width`, passo 6 ("A pasta não leva `zz-`") | O spec não leva `zz-` e, com `workers: 1` e `fullyParallel: false`, o Playwright o roda em ordem alfabética: depois de `data-requests` e `real-*`, mas antes de `u4-discovery` e `u8-admin-feedback`. As telas de detalhe (A9 e A11) dependem de pedido de dados e de usuário REAL já existentes, e isso só vale por essa ordem, que o desenho não registra. | Dizer no desenho que o nome da pasta fixa a ordem e que a posição na linha do `verify.sh` não a muda. Registrar também que o spec é só leitura e por isso não precisa de `zz-`. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/nfr-design/security-design.md > 1. Camadas > camada 2 (ESLint do admin) | O `apps/admin/eslint.config.mjs` de hoje só tem as proibições do REAL e não tem `react/forbid-dom-props`, `react/forbid-component-props` nem `react/no-danger`. Só a camada 1 é marcada "de hoje, sem mudança"; a camada 2 não diz que as regras são trabalho novo. A camada 2 passa por controle existente, quando ainda não existe. | Marcar na camada 2 que as três regras e as amostras de prova são trabalho novo do admin, com os mesmos arquivos de configuração e de teste do web. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/nfr-design/traceability.json > coverage > NFR4.9 | O alvo de NFR4.9 cita "security-design 1, layer 3 and tech stack". A camada 3 só trata da lista fechada de pacotes e nada nesta etapa trata de `devDependencies`, versão exata e `--frozen-lockfile`. O "tech stack" é um artefato de `nfr-requirements`, fora desta etapa. | Apontar NFR4.9 para uma seção real de `security-design.md` (por exemplo, a seção 2 com uma frase sobre `devDependencies` exatas e instalação pelo lockfile) ou corrigir o alvo. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u4-admin/nfr-design/performance-design.md > 1. Tamanho do JavaScript por rota > Antes | A medida "antes" exige o `next build` no último commit verde antes da U4, mas o desenho não diz como obtê-la depois que a U4 já mexeu no código (por exemplo, um `git worktree` do commit anterior e `docker build --target build`). O estágio `build` existe no `apps/admin/Dockerfile`, então é viável. | Registrar que a medida "antes" é feita no início da geração de código, antes da primeira mudança em `apps/admin`, ou em um worktree do commit anterior. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Verificação manual: `apps/admin/Dockerfile` | PASS: o estágio `build` existe (`FROM deps AS build`, `pnpm build`) | O `--target build` do NFR9.8 é viável. |
| Verificação manual: `scripts/verify.sh` e `u8-admin-feedback` | PASS: `SMOKE_ADMIN_WALLET_FILE` e `ADMIN_BASE_URL` são exportados para o Playwright | A entrada do spec novo é viável pelo molde do `u8-admin-feedback`. |
| Verificação manual: `apps/admin/src/middleware.ts` | PASS: `style-src 'self' 'unsafe-inline'` e scripts com nonce | Bate com NFR3.10 e com o motivo de o admin dispensar o `get-nonce`. |
| Verificação manual: `apps/web/package.json` | PASS: os cinco pacotes do Radix existem em versão exata | A lista da Q1 usa versões que existem. |

### Summary

O desenho é implementável e coerente com as entradas: as 16 metas de NFR têm destino, e a CSP do admin, o Dockerfile e o molde do spec batem com o código. Restam só cinco pontos menores de precisão: o caminho de navegação do spec, a ordem de execução dele, as regras de ESLint que são trabalho novo, um alvo de rastreabilidade e a medida "antes".
