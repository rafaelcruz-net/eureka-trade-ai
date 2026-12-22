## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-22T15:30:26Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | docs/api/u1-legal-documents.md > Pôr a v5 em vigor, passo 2 (e apps/api/src/main/resources/application.yml > memetrade.real.required-terms-version) | Nenhum teste confere que a versão exigida pelo REAL acompanha a versão marcada como atual. Os testes de integração do REAL gravam o aceite direto no banco, e nenhum teste lê o valor do `application.yml`. Se quem puser a v5 em vigor esquecer essa linha e não mexer nesses testes, a suíte passa e o REAL continua exigindo a v4: quem entrou depois e só aceitou a v5 é recusado no REAL, e quem aceitou a v4 opera sem aceitar a v5. | Acrescentar um teste que leia `memetrade.real.required-terms-version` do `application.yml` e exija o mesmo valor da única versão com `current=true` no catálogo real (hoje, v4). | New |
| R-02 | Minor | docs/api/u1-legal-documents.md > Pôr a v5 em vigor, passo 2, item "nos testes que fixam a versão atual" | "v5 no lugar da v4" não basta. Em `TermsV5ActivationTest`, `approvedV5()` exige achar `current=true` na v4 e `current=false` na v5, então os testes que usam essa cópia falham, e três testes do catálogo real afirmam que a v5 não tem revisão; a constante `V5_EFFECTIVE` também muda. Já `AbstractRealIT`, `RealRoutesIT`, `SigningSessionServerTimeIT` e `AbstractRealCloseRoutesIT` usam o relógio real e precisam aceitar a v5 além da v3 e da v4: trocar a v4 pela v5 quebra essas classes se a suíte rodar entre 2027-01-01 e a data da v5, porque a versão atual nesse intervalo é a v4. | Listar no passo 2 os arquivos e o que fazer em cada um: reescrever `TermsV5ActivationTest` para a v5 aprovada, ajustar `TermsV4ActivationTest`, `TermsV3ContentTest` e `RetentionConformanceTest`, e acrescentar o aceite da v5 nas classes do REAL sem retirar o da v3 e o da v4. | New |
| R-03 | Minor | docs/api/u1-legal-documents.md > Pôr a v5 em vigor, passos 2 e 3 | O passo 3 diz para implantar só na data da v5 ou depois, mas as mudanças entram direto em `main`. Se a mudança com `required-terms-version: v5` for commitada antes da data, qualquer implantação de um commit posterior (por exemplo, uma correção urgente) sobe com a v4 em vigor e o REAL exigindo a v5, que ainda não pode ser aceita: o REAL recusa todos. Nada no código impede isso. | Escrever no passo 2 que essa mudança só é commitada na data da v5 ou depois dela, ou que nenhuma implantação de `main` sai entre o commit e a data. | New |
| R-04 | Minor | apps/api/src/test/java/com/memetrade/identity/infra/TermsV5ContentTest.java > everyNewPassageIsInItsSectionInTheOrderOfTheDocument e withoutTheNewPassagesThePolicyEqualsTheOneOfV4 | Os testes conferem a seção e a ordem dos trechos novos entre si, mas não a posição dentro da seção. Mover os três parágrafos de "Dados que tratamos e finalidade" para depois de "Registros de segurança e trilha de auditoria", ou os de "Retenção" para o começo, continua passando. O texto atual está na posição do desenho. | Conferir a posição: os três parágrafos logo antes de "Registros de segurança e trilha de auditoria", os de "Base legal" e "Retenção" no fim da seção, e o provedor de e-mail no fim da lista de operadores. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Comando de testes da Unit (`unit-test-instructions.md`, `mvnw ... -Dtest=... test`) | PASS: saída 0; 167 testes nas 16 classes, sem falha nem erro | Confere o número do `code-summary.md` |
| Suíte completa da API (`verify`) | Não executada nesta revisão | O despacho informa que já passou; os números de cobertura do `code-summary.md` não foram conferidos aqui |
| Comparação dos trechos de `texto-para-o-advogado.md` com `terms/v5` | PASS | Todos os trechos estão na v5, linha por linha, sem a marca de confirmação; termos, resumo dos termos e aviso de risco iguais aos da v4 |
| Conferência de `infra/terraform` contra os prazos da política | PASS | Registros do balanceador, da rede e dos servidores por 90 dias e cópias diárias por 30 dias, como o texto diz |

**Pontos atacados que se sustentaram**

- A v5 sem revisão não entra no histórico: não é listada, não é servida por versão nem pode ser aceita, em nenhuma data.
- A tabela de retenção é montada na partida para a mesma versão do texto (22 linhas até a v4, 23 da v5 em diante), e as versões antigas mostram a própria tabela.
- `terms/v1` a `terms/v4` não mudaram.

### Summary

A Unit está pronta: a v5 não vaza para o app e a tabela de prazos segue a versão em vigor. O principal a pesar é que, na hora de pôr a v5 em vigor, nada automático obriga o REAL a passar a exigir a v5.
