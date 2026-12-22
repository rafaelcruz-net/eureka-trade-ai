## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-22T23:01:32Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u4-full-page/functional-design/functional-spec.md > F2. Ir a uma seção ou ao formulário | O destino `#convite` passa para o bloco que contém o formulário, mas o `InviteForm` de hoje põe esse mesmo `id` no formulário e na mensagem de recebido: sem tirar os dois, a página fica com `id` repetido. O movimento de foco também está preso a um só link (`data-testid="site-ask-invite"`, achado com `querySelector`), então o "Pedir convite" da chamada final não ganha o foco só por existir, e repetir o `data-testid` quebra os localizadores do spec. | Dizer que o `InviteForm` deixa de ter o `id` `convite` e como o link da chamada final é ligado ao mesmo foco (um `data-testid` próprio ou um atributo comum aos dois links). | New |
| R-02 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u4-full-page/functional-design/functional-spec.md > Como se confere | O caso de teclado do `site-waitlist` roda em 1280 px e espera a marca e, em seguida, o botão de tema. Com os links de seção no topo, essa ordem quebra, e o desenho não diz que o caso muda. Além disso, o spec só aceita requisições ao site e à API, e abrir os três destinos no app nessa mesma página faz essa conferência falhar. | Registrar que a ordem do Tab do spec passa a incluir os quatro links de seção e as perguntas, e que os destinos no app são abertos numa página à parte, fora da conferência de origem do site. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u4-full-page/functional-design/frontend-components.md > AppPreview | A tabela da prévia não tem largura mínima. No canvas as colunas são proporcionais e encolhem, então a região pode nunca rolar e o texto se apertar ou se sobrepor em 320 px. | Fixar a largura mínima da tabela (ou a regra de quebra das colunas) que define quando a região rola. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261221-site-comercial/construction/u4-full-page/functional-design/functional-spec.md > Como se confere (contraste) | A lista de pares novos ("faixa de segurança, etiquetas e fundos") não cita três usos de texto do canvas: o número 4 dos passos (`--primary-foreground` sobre `--badge-real-fg`), o rótulo de seção em `--primary` sobre `--background` e os textos da prévia sobre `--site-chip` (`--muted-foreground`, `--gain`, `--loss`). | Incluir esses pares no teste de contraste do site, nas duas paletas. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Sensores do estágio e builds | Não executados | O pedido desta revisão excluiu builds. A conferência foi feita à mão. |
| Conferência manual da rastreabilidade | OK | Os 17 critérios de US1.1 e US1.3 a US1.6 estão em `traceability.json`, e os dois arquivos de destino existem. |
| Conferência manual no código | OK | `/termos` é montada no servidor e tem o `id` `legal-risk-heading`, então o link com âncora funciona. O `--hero` do app tem os dois valores do canvas. O arquivo da CSP não muda de forma. |

### Summary

Nenhum achado crítico ou maior: dá para implementar a partir destes arquivos com o canvas. Os quatro achados menores são pontos de integração com o que a U1 já entregou e detalhes da prévia e dos testes, e podem ser resolvidos no plano de geração de código.
