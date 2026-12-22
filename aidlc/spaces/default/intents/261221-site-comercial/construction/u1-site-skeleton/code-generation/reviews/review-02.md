## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-22T02:45:49Z
**Iteration:** 2
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Critical | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/textos-prontos/ci.yml.md > 2. Job novo `site` | O job `site` entregue vai falhar na CI. Ele instala só os pacotes de `apps/site`, mas `apps/site/src/lib/theme/theme-script-guard.test.ts` importa `apps/web/src/lib/theme/ThemeScript.tsx`, que tem JSX e precisa de `react/jsx-runtime` a partir de `apps/web`. Reproduzido num contêiner Linux sem `apps/web/node_modules`: o Jest termina com 1 suíte falhando (`Cannot find module 'react/jsx-runtime' from '../web/src/lib/theme/ThemeScript.tsx'`) e o `tsc --noEmit` dá `TS2875` no mesmo arquivo. Na máquina local passa só porque `apps/web/node_modules` existe. Com o texto aplicado, o `ci` do commit fica vermelho, o `e2e` não roda e o ponto de controle do esqueleto não fecha. | Fazer o teste comparar o texto do script sem importar o módulo JSX do app (ler o arquivo como texto, como a paridade do tema já faz, ou mover a constante para um arquivo sem JSX no lado do site). Conferir Jest e `tsc` do site numa cópia sem `apps/web/node_modules` e corrigir a linha "Site, lint, tipos, formatação e build" do resumo. | Resolved (reviewer) |
| R-02 | Major | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-generation-plan.md > Step 18: Página e formulário | O erro de e-mail inválido não é anunciado por leitor de tela. `interaction-spec.md` pede "`aria-describedby` no campo e anúncio", mas em `apps/site/src/features/invite/InviteForm.tsx` o parágrafo `invite-email-error` não está em região viva. Quem envia com Enter já está com o foco no campo, então `field.focus()` não faz nada e nada é lido. No clique, o foco vai ao campo antes de a descrição existir na página. Os testes conferem a descrição e o foco, não o anúncio. | Anunciar o erro (por exemplo, uma região `role="status"` que já exista antes da mensagem, como a da falha, ou `role="alert"`), sem anunciar duas vezes, e acrescentar o teste que confere a região. | Resolved (reviewer) |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md > Resultados | O Step 25 manda rodar o `WorkflowsTest` e a conferência de sintaxe do `verify.sh` numa cópia com os textos aplicados. O resumo não registra o resultado de nenhum dos dois. | Registrar os dois resultados, ou dizer que não rodaram e por quê. | Resolved (reviewer) |
| R-04 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md > Testes escritos e não executados | O comando de verificação registrado (o run verde do `ci` do commit) não rodou, porque nada foi commitado. O caso do pedido real no navegador (navegador, CORS, API e banco) nunca passou em lugar nenhum. Nesta revisão também não rodou, porque o ambiente completo está fora do que ela pode subir. | Nada a mudar no código por este item: conferir o run do `ci`, com o spec `site-waitlist`, antes de aprovar o ponto de controle. | Unresolved |
| R-05 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-summary.md > Desvios do plano e do desenho | A rota não tem limite por e-mail, só o de 5 por minuto por IP. A retirada foi decidida no desenho funcional, porque o limite revelava quem já tinha pedido, mas a regra do time em `aidlc/spaces/default/memory/team.md` (Pedido de convite: testes obrigatórios por risco) ainda exige que o limite por e-mail recuse com 429. O resumo não registra essa diferença, e quem comparar a entrega com a regra vai achar que falta um teste. | Registrar o desvio no resumo, com a decisão que o permite, e propor a correção da regra do time para que as próximas partes não a cobrem de novo. | New |

> R-01 Reviewer note: O teste lê `apps/web/src/lib/theme/ThemeScript.tsx` como texto e falha quando não acha a constante. Os seis comandos do job `site` (instalação, lint, formatação, tipos, Jest com cobertura e build) passaram num contêiner Linux, sobre uma cópia sem nenhum `node_modules` do repositório: 12 suítes, 306 testes, 91,51% das linhas.

> R-02 Reviewer note: O erro entra numa região `role="status"` que já está na página, e um segundo envio inválido põe um elemento novo na região. Há testes para o envio com Enter e para a repetição, e o spec do navegador continua passando com a região vazia sempre presente. Nenhum leitor de tela de verdade foi usado, como o resumo diz.

> R-03 Reviewer note: O resumo registra os resultados. `WorkflowsTest` (16 de 16) e `ComposeFilesTest` (30 de 30) passam na árvore atual. O `bash -n` sobre o `verify.sh` com o texto aplicado não foi repetido aqui.

> R-04 Reviewer note: O run do `ci` do commit ainda não existe, e o caso do pedido real no navegador continua sem ter passado em lugar nenhum (falha aqui só porque não há API). Conferir o run, com o spec `site-waitlist`, antes de aprovar o ponto de controle.

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| `apps/site` na máquina local: `tsc --noEmit`, Jest com cobertura, ESLint, Prettier | PASS: 12 suítes, 306 testes, 91,51% das linhas | Confirma os números do resumo depois das mudanças. |
| Comandos do job `site` num contêiner Linux descartável, sobre uma cópia de `apps/site`, `apps/web/src`, das fixtures da API e do `.nvmrc` | PASS nos seis; scripts 72.219 de 100.000 bytes, estilos 4.905 de 20.000, fontes 113.420 de 122.880 | O job não depende mais dos pacotes do `apps/web`. |
| Spec `e2e/site-waitlist` no Chromium, contra o build atual servido por `apps/site/scripts/server.ts`, sem API | 8 passaram, 1 falhou (o pedido real, sem API) | Os estados do formulário, o axe nos dois temas, a largura e o teclado se mantêm com a mudança do aviso. |
| `mvnw -o test` de `ComposeFilesTest` e `WorkflowsTest` | PASS: 46 testes, 0 falhas, 0 erros | Com os workflows ainda sem os textos aplicados. |
| Comando de verificação registrado (run verde do `ci` do commit) | Não rodou: nada foi commitado | Fica para o ponto de controle (R-04). |

A suíte completa da API, o piso de cobertura da API, o `verify.sh`, o ambiente completo e o cenário de carga não rodaram nesta revisão.

### Summary

Os dois pontos que impediam a aprovação estão corrigidos e foram conferidos por execução, e as mudanças não trouxeram problema novo. Restam dois pontos menores: o run do `ci`, que só existe depois do commit, e o registro no resumo da retirada do limite por e-mail.
