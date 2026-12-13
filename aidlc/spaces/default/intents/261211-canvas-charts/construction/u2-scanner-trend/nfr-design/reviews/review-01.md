## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-13T12:01:38Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u2-scanner-trend/nfr-design/security-design.md > Cadeia da rota da tendência, item 4 (limite do scanner) | O `ScannerRateLimitFilter` de hoje devolve o mesmo nome de rota (`scanner`) para a lista e para a tendência, e conta `scanner_rate_limited_total{route}` e registra o log com esse nome. O desenho diz que o `rate_limited` de `scanner_trend_reads_total` é contado no filtro, mas não diz como o filtro distingue um `429` da tendência de um `429` da lista. Sem isso, o contador da tendência pode contar `429` da lista, ou ficar sem contar. | Registrar no desenho que o filtro decide o rótulo pelo caminho normalizado (por exemplo, `route()` devolve também o caminho, ou a contagem da tendência usa a igualdade com `/api/v1/scanner/trends`), mantendo o grupo `scanner` do limitador comum. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u2-scanner-trend/nfr-design/security-design.md > Cadeia da rota da tendência (passos 2 a 4) | A cadeia lista correlação, autenticação, novo aceite dos termos e limite, mas o Javadoc do filtro atual cita uma regra de papel entre a autenticação e o limite. O desenho não diz se a rota nova passa por essa regra (e com qual resultado para o papel ADMIN), embora o texto afirme que as duas rotas se comportam igual. | Confirmar no desenho que a regra de papel da lista vale igual para a tendência, e cobrir isso no teste de integração das respostas (`401`, `403`, `200`). | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections, upstream-coverage, linter, type-check, traceability | Não executadas por este revisor (os sensores rodam no portão de aprovação) | Verifiquei à mão: o `security-design.md` tem `## Assumptions & Open Questions`, cobre NFR4.1 a NFR4.5, NFR11.1 a NFR11.3 e NFR13.1 e cita as fontes. Sem achado bloqueante por isso. |

**Verificações no código**

- `FilterOrder`: AUTENTICAÇÃO (+10), novo aceite dos termos (+16) e limite (+17) estão na ordem descrita. Um `401` e um `403` de termos nunca gastam o limite, como o desenho afirma.
- O limitador usa a chave `userId` mais o nome da rota; mapear a tendência para `scanner` divide de fato o mesmo balde de 60 por minuto.
- O padrão Base58 de 32 a 44 caracteres existe no código (`ConditionalController`, `SelectionValidator` e outros).
- `route-registry.yml` tem `GET /api/v1/scanner/tokens` como `GLOBAL`; a regra de `negativeTest` só para `CLIENT` e `ADMIN` confere com o cabeçalho do arquivo.
- A carga de 15 s na lista e 5 min na tendência cabe no limite de 60 por minuto.

### Summary

O desenho de segurança é implementável sem adivinhação: a cadeia de filtros, a validação antes do banco, a rota `GLOBAL`, a fronteira de módulos e as regras de CSP batem com o código existente e com os requisitos. Restam só dois pontos menores, sobre o rótulo da métrica de `429` da tendência e a regra de papel, que não bloqueiam.
