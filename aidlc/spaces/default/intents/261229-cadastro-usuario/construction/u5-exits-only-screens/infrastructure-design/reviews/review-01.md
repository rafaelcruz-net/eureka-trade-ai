## Review
**Reviewer:** aidlc-architecture-reviewer-agent
**Iteration:** 1
**Verdict:** READY
**Verdict Dictated:** no

O desenho dá para construir. A conta do spec novo funciona como descrita: a liberação do REAL pode ser gravada como o `RealTestSeeder` faz, a carteira do bot ganha outro endereço no `kms-sim`, nada referencia `user_registration` (apagar a linha só deixa a conta pendente) e a conta do smoke não muda. O texto do `verify.sh` está completo nas três mudanças, e nada precisa mudar no `ci.yml`, nas composições nem no runbook. O ponto a corrigir é a ordem real de execução do spec e o limite de login. Nenhum spec nem o `verify.sh` foi executado nesta revisão.

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u5-exits-only-screens/infrastructure-design/cicd-pipeline.md > Texto pronto para o `verify.sh` (e infrastructure-specification.md > Conta do spec novo) | O Playwright roda os arquivos em ordem alfabética, não na ordem da lista. `e2e/registration-pending` roda logo depois de `real-v2-exits` e antes de `site-waitlist`, `theme-first-paint` e `u1` a `u9`, e não depois de `user-registration`. O login é limitado a 10 por minuto por IP (o overlay de teste não muda o limite), e os specs do `u1` entram sem esperar um 429. O login a mais do spec novo nesse ponto pode deixar os specs de hoje vermelhos. O desenho não trata o limite de login. | Escrever a posição real do spec. O spec deve entrar com `signInWithinLoginLimit` e, no fim, deixar uma janela de login livre (`LOGIN_WINDOW_MS`), como o `real-bot-wallet`. Registrar também que ele passa a rodar depois do `real-v2-exits`, cujo cabeçalho diz ser o último spec do REAL. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u5-exits-only-screens/infrastructure-design/infrastructure-specification.md > Conta do spec novo | "Uma conta com aceite" não diz quais. O ambiente de teste pede a versão vigente do catálogo de teste (v2; sem ela a conta cai no novo aceite) e o REAL pede `required-terms-version` (v5). | Dizer que o spec grava os dois aceites (v2 e v5), além de tenant, usuário, carteira, cadastro e liberação `ACTIVE` na rede `LOCALNET`. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u5-exits-only-screens/infrastructure-design/cicd-pipeline.md > O que roda à mão antes do commit | A suíte de capturas roda depois dos specs, e o spec novo termina com o cadastro concluído, então não sobra conta pendente. O desenho não diz como as telas de só saída serão fotografadas (NFR11.6). | Registrar que as capturas dessas telas simulam na suíte a resposta da situação (e da carteira), sem mudar o `verify.sh`. | New |
