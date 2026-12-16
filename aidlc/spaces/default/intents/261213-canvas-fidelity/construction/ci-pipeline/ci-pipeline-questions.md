# CI Pipeline — Perguntas

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- `construction/build-and-test/build-and-test-summary.md`, `test-results.md` e `security-test-instructions.md`, com as metas LOAD-NODETEST-CI e GUARD-BUNDLE e a decisão "Accept failure" do fundador.
- O `u2-scanner-painel/infrastructure-design/cicd-pipeline.md`, seção 2, e os `code-summary.md` das U2 a U5, onde está a pendência do `node --test`.
- `.github/workflows/ci.yml` (job `frontend`, linhas 70 a 87), `apps/web/package.json` (`build`, `check:bundle`), `apps/web/scripts/guest-bundle-test.mjs` e o log do `ci` 49656009821.
- `ci-config.md` e `quality-gates.md` desta pasta.

## Já decidido, sem pergunta

- **Ferramenta:** GitHub Actions.
- **Tronco:** `main`, com commits direto; vermelho se corrige no commit seguinte.
- **Prova do ponto de controle:** só o run verde do `ci` do commit.
- **Dono dos workflows:** só o fundador altera `.github/workflows/`. O AI-DLC entrega texto pronto e não edita nada.
- **Artefatos:** nenhum repositório novo; as imagens continuam marcadas com o SHA.
- **Opção `charts` no `load-test.yml`:** não é pergunta. Sem ela, o portão de carga da busca, que o `team.md` e o `project.md` exigem para a publicação, não pode rodar. O texto pronto (a) está em `ci-config.md`, conferido contra o arquivo de hoje.
- **`captures.yml`:** o limite de 180 minutos já está aplicado. Falta só o run do fim do intent, que é ação do fundador.

Restam duas decisões.

## Q1. [Pipeline] Os testes `node:test` dos cenários de carga entram no job `frontend` do `ci.yml`?

O alvo LOAD-NODETEST-CI e o NFR5.1 pedem esses testes "verdes na CI". Hoje eles só rodam na máquina local: 149 de 149, 0,41 s.

A. Sim. O fundador cola o texto (b) do `ci-config.md`, um passo `node --test 'scripts/load/*.test.mjs'` depois do Jest no job `frontend`:
   - menos de 1 s por run;
   - nenhuma ação nova nem permissão nova;
   - nenhum `loadtest` no `ci.yml`.

   A lógica de semeadura, de mistura e de medida inválida do `charts` passa a quebrar a CI quando muda. Com isso fecha o LOAD-NODETEST-CI.
B. Não. Os testes continuam fora da CI, como nos intents anteriores. A prova do NFR5.1 fica sendo a saída local registrada, e o LOAD-NODETEST-CI segue `Unverified` na lista do fundador.
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] O `check:bundle` (bundle de convidado sem código administrativo, ADR-009) entra no job `frontend` do `ci.yml`?

O AC1.6.13 pede o `guest-bundle-test.mjs` verde "quando a CI roda", mas nenhum job o roda. O último verde é local, na U4. O `check:bundle` só funciona depois de um `next build`. Pelo build do web no `smoke` (66 s), o custo estimado é:
- 1 a 1,5 min a mais no job `frontend`;
- nenhum minuto a mais no tempo total do `ci`, que é ditado pelo `backend` (35 min);
- cerca de 1 a 1,5 minuto de Actions a mais por run.

Essa decisão é de segurança (um controle do ADR-009 rodando ou não em todo commit), então fica sem resposta para o fundador decidir.

A. Sim. O fundador cola o texto (c) do `ci-config.md`: `pnpm --dir apps/web build` e `pnpm --dir apps/web check:bundle` num passo, depois do Jest. Fecha o GUARD-BUNDLE. *(recomendada: o controle passa a valer em todo commit por cerca de 1 minuto de Actions, sem atrasar o run)*
B. Não. O controle continua manual: o fundador roda o comando numa máquina Linux antes da publicação e registra a saída. O AC1.6.13 passa a dizer "antes da publicação" em vez de "quando a CI roda", e o GUARD-BUNDLE segue `Unverified` até essa execução.
X. Other (please specify)

[Answer]: A (decisão do fundador em 2026-12-15: colar o texto (c) no job `frontend` do `ci.yml`)

## Assumptions & Open Questions

- A Q2 foi respondida pelo fundador em 2026-12-15 com A: o texto (c) entra no job `frontend` do `ci.yml` pelas mãos dele, e o GUARD-BUNDLE passa a ter prova na CI depois da colagem.
