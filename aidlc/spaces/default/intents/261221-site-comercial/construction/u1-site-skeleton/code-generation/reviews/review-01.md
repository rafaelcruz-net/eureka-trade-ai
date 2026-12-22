## Review

**Verdict:** NOT-READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-22T02:34:34Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Critical | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/textos-prontos/ci.yml.md > 2. Job novo `site` | O job `site` entregue vai falhar na CI. Ele instala só os pacotes de `apps/site`, mas `apps/site/src/lib/theme/theme-script-guard.test.ts` importa `apps/web/src/lib/theme/ThemeScript.tsx`, que tem JSX e precisa de `react/jsx-runtime` a partir de `apps/web`. Reproduzido num contêiner Linux sem `apps/web/node_modules`: o Jest termina com 1 suíte falhando (`Cannot find module 'react/jsx-runtime' from '../web/src/lib/theme/ThemeScript.tsx'`) e o `tsc --noEmit` dá `TS2875` no mesmo arquivo. Na máquina local passa só porque `apps/web/node_modules` existe. Com o texto aplicado, o `ci` do commit fica vermelho, o `e2e` não roda e o ponto de controle do esqueleto não fecha. | Fazer o teste comparar o texto do script sem importar o módulo JSX do app (ler o arquivo como texto, como a paridade do tema já faz, ou mover a constante para um arquivo sem JSX no lado do site). Conferir Jest e `tsc` do site numa cópia sem `apps/web/node_modules` e corrigir a linha "Site, lint, tipos, formatação e build" do resumo. | New |
| R-02 | Major | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-generation-plan.md > Step 18: Página e formulário | O erro de e-mail inválido não é anunciado por leitor de tela. `interaction-spec.md` pede "`aria-describedby` no campo e anúncio", mas em `apps/site/src/features/invite/InviteForm.tsx` o parágrafo `invite-email-error` não está em região viva. Quem envia com Enter já está com o foco no campo, então `field.focus()` não faz nada e nada é lido. No clique, o foco vai ao campo antes de a descrição existir na página. Os testes conferem a descrição e o foco, não o anúncio. | Anunciar o erro (por exemplo, uma região `role="status"` que já exista antes da mensagem, como a da falha, ou `role="alert"`), sem anunciar duas vezes, e acrescentar o teste que confere a região. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md > Resultados | O Step 25 manda rodar o `WorkflowsTest` e a conferência de sintaxe do `verify.sh` numa cópia com os textos aplicados. O resumo não registra o resultado de nenhum dos dois. | Registrar os dois resultados, ou dizer que não rodaram e por quê. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md > Testes escritos e não executados | O comando de verificação registrado (o run verde do `ci` do commit) não rodou, porque nada foi commitado. O caso do pedido real no navegador (navegador, CORS, API e banco) nunca passou em lugar nenhum. Nesta revisão também não rodou, porque o ambiente completo está fora do que ela pode subir. | Nada a mudar no código por este item: conferir o run do `ci`, com o spec `site-waitlist`, antes de aprovar o ponto de controle. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Testes da API da Unit (`mvnw test` com o filtro das instruções, mais `WaitlistArchitectureTest`, `AdminGuestRoutesIT`, `TermsReacceptanceRoutesIT`, `AuthenticationFilterTest`, `LoginLimiterEvictionJobTest`) | PASS: 33 classes, 314 testes, 0 falhas, 0 erros | Confirma o comportamento da rota, da limpeza, da retenção e das listas fechadas. A suíte completa e o piso de cobertura da API não foram repetidos. |
| `apps/site`: Jest com cobertura, ESLint, `tsc`, Prettier, build (máquina local) | PASS: 303 testes, 91,46% das linhas; pesos 72.199, 4.905 e 113.420 bytes | Confirma os números do resumo, só com `apps/web/node_modules` presente. |
| `apps/site`: Jest e `tsc` num contêiner Linux sem `apps/web/node_modules`, como o job `site` | FAIL: 1 suíte de 12; `TS2875` | É o achado Crítico. ESLint e build passam nessa condição. |
| `node --test scripts/load/load-test-waitlist.test.mjs` | PASS: 10 casos | Lógica do cenário. A carga não rodou. |
| `promtool test rules` das regras da lista de espera | PASS | As regras disparam como descrito. |
| Imagem `apps/site/Dockerfile` (build e execução com raiz só de leitura e 128 MB) | PASS: `200` com a CSP por hash; `/csp.json` dá `404` | O servidor da fatia sobe sem `package.json` na imagem final. |
| Trechos "Procure" dos textos prontos contra os arquivos atuais | PASS: cada trecho aparece uma vez | Os textos se aplicam como escritos. |

### Summary

A rota, o armazenamento, a retenção e a CSP do site se sustentam nos testes repetidos aqui. O que impede a aprovação é o job `site` entregue para a CI, que falha num checkout limpo; além dele, falta o anúncio do erro do campo.
