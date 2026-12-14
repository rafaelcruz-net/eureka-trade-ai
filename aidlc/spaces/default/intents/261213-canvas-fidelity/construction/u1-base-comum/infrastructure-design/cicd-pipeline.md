# Pipeline de CI — U1 `u1-base-comum`

Base: `construction/u1-base-comum/nfr-requirements/` (NFR1.1 a NFR1.4, NFR2.1, NFR3.1, NFR3.2, NFR4.1, NFR4.2, NFR12.6, NFR13.1 a NFR13.5, NFR14.1 a NFR14.4, NFR15.1 a NFR15.3), `nfr-design/` (`security-design.md`, `performance-design.md`), `team.md` (Way of Working: cobertura da CI, workflow `captures`, pendências da CI do intent; Walking Skeleton: verificação dos pontos de controle) e os arquivos de hoje, `.github/workflows/ci.yml`, `.github/workflows/captures.yml` e `scripts/verify.sh` (linhas 161 e 162) [desc] [scope].

A U1 não cria workflow nem muda nenhum. O AI-DLC nunca edita `.github/workflows/` nem as linhas de spec do `verify.sh`, que são do fundador (`team.md`, Way of Working). Abaixo, o que já prova a U1 e o texto pronto das duas mudanças do fundador.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Jobs do `ci` que provam a U1

O workflow `ci` roda em todo push para `main`. A U1 é provada pelos jobs que já existem, sem mudança:

| Job | Passos (`ci.yml`) | O que prova na U1 |
|---|---|---|
| `frontend` | `pnpm --dir apps/web lint`, `format:check`, `typecheck`, `exec jest --coverage` (piso de 80%) | ESLint sem `style` (NFR12.3); `PageHeading`, `NavItem`, moldura, entrada e guarda de um h1; `font-guard.test.ts` com a lista, a soma de bytes, o `OFL.txt` e o SHA-256 (NFR13.1, NFR13.4, NFR13.5); varredura de termos com o módulo puro, o guarda e o termo plantado (NFR14); teste da CSP inteira (NFR12.2); cobertura (NFR2.1) |
| `admin` | `pnpm --dir apps/admin lint`, `format:check`, `typecheck`, `exec jest --coverage`, `check:api` | o mesmo do lado do admin: `AdminLayout` sem `style` (NFR12.7), paridade do kit e do módulo puro, varredura que lê o JSON do web pelo caminho, CSP do admin sem mudança |
| `contract` | OpenAPI gerado igual ao versionado; tipos do frontend iguais ao `schema.d.ts` | que a U1 não mudou nenhum contrato da API |
| `smoke` | `bash scripts/verify.sh` (Playwright no Chromium) | todos os specs do `verify.sh`, inclusive o spec novo da fatia depois que o fundador acrescenta a linha (NFR3.1, NFR12.6); os textos ajustados nos specs (NFR1.4) |
| `e2e` | só no push para `main`, depois dos seis jobs; roda o `verify.sh` de novo | a mesma suíte uma segunda vez |
| `backend`, `txsigner` | `mvnw verify` | que nada do servidor mudou |

O workflow `security` (Gitleaks, CodeQL, Dependency-Check, `pnpm audit`) continua valendo (NFR15.2).

## Prova do ponto de controle

A prova é o run verde do `ci` do commit da U1, com os jobs `smoke` e `e2e` (NFR3.2). O `bash scripts/verify-checkpoint.sh` confere três coisas e devolve código diferente de zero se qualquer uma falhar: a árvore está limpa fora dos registros do AI-DLC, o commit está no remoto, e o run do `ci` desse SHA terminou verde (ele espera o run quando ainda está rodando). Nenhum `verify.sh` roda na máquina local. O Jest antes do push é permitido (NFR1.3). Uma falha 429 do Maven Central se resolve repetindo só o job que falhou.

**Regra da linha da fatia.** O `verify-checkpoint.sh` confere o run verde do `ci`, mas não confere quais specs o `verify.sh` roda. Por isso o ponto de controle da U1 só é provado num commit cujo `scripts/verify.sh` já tem a linha `e2e/canvas-fidelity-slice`. Se a linha do fundador entrar num commit posterior ao do código, a prova é o run verde do `ci` desse commit posterior. O passo do ponto de controle tem uma conferência explícita, rodada no commit do ponto de controle antes do `verify-checkpoint.sh`:

```bash
git grep -q 'e2e/canvas-fidelity-slice' HEAD -- scripts/verify.sh && echo 'linha da fatia presente'
```

O resultado (o SHA, a saída da conferência e o número do run do `ci`) fica no resumo da Unit. Sem a linha, o ponto de controle não fecha. O `verify-checkpoint.sh` não muda: a conferência fica documentada no passo do ponto de controle e no resumo, sem guarda nova no script.

A contagem de casos (NFR1.1) é feita com `playwright test --list` sobre as pastas do `verify.sh`, sem rodar os specs, e vai para o resumo da Unit junto com a causa de 110 × 125 (NFR1.2).

## Workflow `captures`

| Item | Hoje | Na U1 |
|---|---|---|
| Disparo | `workflow_dispatch` (manual) | o mesmo, um run no fim da U1 |
| Limite | `timeout-minutes: 90` | 180, mudança do fundador (NFR4.1) |
| Suíte | `apps/web/e2e-captures/` pelo `run-captures.sh`, nos três motores, em 1280 e 360 px | ganha o admin nos dois temas e a entrada do admin, num só run (NFR4.2); a mudança é na suíte, não no workflow |
| Resultado | PNG e `captures.json` como artefato | duração do run no resumo da Unit; acima de 180 minutos, a divisão volta ao fundador |
| Pasta das fotos | `captures.spec.ts` grava em `RECORD`, que é o `CAPTURES_RECORD_DIR` ou, sem ele, a pasta fixa do intent `261206-frontend-redesign` (`.../construction/<unit>/code-generation/screenshots/<motor>/`); o passo "Collect the screenshots" do `captures.yml` lê só essa pasta | a U1 deixa o `RECORD` como está, e as fotos da U1 continuam caindo na pasta do intent antigo, dentro do artefato do run. Mudar a pasta exigiria editar o passo do workflow, que é do fundador. O resumo da Unit registra o número do run e o nome do artefato, e a comparação lado a lado usa as fotos desse artefato |

A mudança da suíte na U1 é no código de `captures.spec.ts`: o álbum `u4-admin`, hoje só no tema claro (`themesOf`), passa aos dois temas, e entra a captura da entrada do admin. O workflow não muda.

## Texto pronto para o fundador

### 1. `scripts/verify.sh` — linha do spec da fatia

O spec `canvas-fidelity-slice` é só de leitura e não muda a conta do smoke, então entra antes dos `zz-`, logo depois de `e2e/theme-first-paint`. Na linha 162, troque:

```text
    e2e/reacceptance e2e/data-requests e2e/anonymization e2e/real-bot-wallet e2e/real-swap e2e/real-ops e2e/real-ui e2e/real-v1-exports e2e/real-v2-exits e2e/u3-real-csp e2e/theme-first-paint e2e/zz-paper-real-unico e2e/zz-pnl-chart e2e/zz-discovery-paper e2e/zz-bot-deletion e2e/zz-real-discovery e2e/zz-real-close-delete e2e/zz-u2-screen-width
```

por:

```text
    e2e/reacceptance e2e/data-requests e2e/anonymization e2e/real-bot-wallet e2e/real-swap e2e/real-ops e2e/real-ui e2e/real-v1-exports e2e/real-v2-exits e2e/u3-real-csp e2e/theme-first-paint e2e/canvas-fidelity-slice e2e/zz-paper-real-unico e2e/zz-pnl-chart e2e/zz-discovery-paper e2e/zz-bot-deletion e2e/zz-real-discovery e2e/zz-real-close-delete e2e/zz-u2-screen-width
```

**Ordem obrigatória:**
1. O commit da geração de código, que cria `apps/web/e2e/canvas-fidelity-slice/`, vai primeiro para o remoto.
2. Só depois o fundador acrescenta a linha ao `verify.sh`, no mesmo commit ou num commit seguinte.

A ordem inversa é proibida: com a linha e sem a pasta, o Playwright falha ao não achar o caminho, e o `smoke` fica vermelho. Enquanto a linha não entra, o spec existe mas não roda no `ci`, e o ponto de controle da U1 não fecha (BR7.1; regra da linha da fatia, acima).

### 2. `.github/workflows/captures.yml` — limite do job

Na linha 23, troque:

```yaml
    timeout-minutes: 90
```

por:

```yaml
    timeout-minutes: 180
```

Faça a troca antes do run do `captures` da U1 (NFR4.1).

## O que não muda

- Nenhum job novo, nenhuma ação nova, nenhuma permissão nova, nenhum segredo.
- O `load-test` não roda para a U1, porque ela é só visual (NFR7 é da U2).
- Implantação: nenhuma; este intent `mvp` não tem fase de operação.

## Assumptions & Open Questions

None.
