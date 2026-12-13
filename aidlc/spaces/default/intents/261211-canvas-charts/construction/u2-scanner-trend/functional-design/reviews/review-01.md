## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-13T03:36:39Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261211-canvas-charts/construction/u2-scanner-trend/functional-design/rules.md > BR1.2, BR1.3 e functional-spec.md > F1 passos 2 e 3 | O desenho diz que o preço atual é o "preço resolvido do scanner" (ResolvedField, já escolhido entre fontes com a divergência), mas o cálculo roda dentro do `marketdata` (`change24h(tokens, now)` do C6), cuja assinatura não recebe o preço atual. Ficam abertas duas coisas: (a) de onde o `marketdata` tira o preço atual (se o recalcula, a variação pode divergir do preço mostrado na mesma linha); (b) de qual fonte sai a referência. BR1.3 pega a amostra mais antiga de qualquer fonte habilitada, e `observation_sample` guarda uma amostra por fonte e por balde de 5 min. Com mais de uma fonte, preço atual de uma fonte e referência de outra geram uma variação falsa dentro da tolerância de divergência. Quem implementa vai ter que adivinhar. | Decidir e escrever em BR1.2/BR1.3 e no F1 como o preço atual chega ao cálculo (o scanner passa o preço resolvido e a fonte dele, ou o `marketdata` o resolve com o mesmo `FieldResolver`). Escrever também de qual fonte vem a referência (a mesma fonte do preço atual, ou o preço resolvido da coleta, como diz FR2.2). Se a assinatura do C6 mudar, registrar a mudança. Acrescentar um exemplo de cálculo e um teste com duas fontes divergentes. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u2-scanner-trend/functional-design/functional-spec.md > Exemplos de cálculo, caso "Um ponto" e frontend-components.md > Sparkline | O exemplo diz "desenho de um ponto" para uma tendência com um só ponto (é o caso do banco vazio do `verify.sh`, Q2). Mas a geometria é uma linha (`d` do caminho), e uma linha de um ponto não aparece. Não está dito o que o SVG desenha (um ponto, um traço curto ou nada), nem como isso se conta na conferência "célula nunca vazia". | Definir o desenho de um ponto na `Sparkline` (por exemplo, um círculo pequeno na cor da direção) e o `data-state` da célula nesse caso, e cobrir com teste Jest. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u2-scanner-trend/functional-design/rules.md > BR1.5, BR1.6 e entities.md > PriceChange.ratio | A razão é arredondada a 8 casas (meio para o par), mas o contrato C2 a chama de "exata". O percentual é arredondado de novo a 2 casas (duplo arredondamento). Uma variação diferente de zero que arredonda para 0,00000000 cai em "zero exato" da BR1.6 (sem seta), enquanto a regra de que ela mantém a seta do sinal só aparece em Assumptions do functional-spec.md, não em BR1.6, que é a fonte da verdade. | Trazer a regra da seta (sinal da razão) para BR1.6 e dizer como se trata a razão que arredonda para zero. Dizer se o percentual sai da razão de 8 casas ou do cálculo original. Registrar que o "exato" do C2 vale como 8 casas. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u2-scanner-trend/functional-design/rules.md > BR1.1 | "Fonte habilitada e fora do estado de falha" é o estado de agora, aplicado a amostras de até 24 h atrás. Uma fonte que falhou há pouco apagaria do passado amostras que eram boas, e uma que se recuperou traria amostras da época da falha. O texto não diz se vale o estado na hora da amostra ou o de agora. | Fixar o critério (por exemplo, só a amostra KNOWN de fonte habilitada agora) e dizer o efeito na referência e na tendência. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261211-canvas-charts/construction/u2-scanner-trend/functional-design/rules.md > BR3.1 e BR4.2 | A pergunta aberta do C3 (100 tokens, cerca de 5 KB na URL, passando pelo balanceador e pelo proxy do Next.js, com recuo para dois lotes de 50 se cortar) não está em nenhuma regra nem em Assumptions. O cenário de carga (BR5.2) não diz que confere esse limite. | Acrescentar a BR5.2 a conferência do tamanho da URL de 100 tokens e, em BR4.2, a regra do recuo em dois lotes (resposta atrasada descartada por lote). | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| required-sections / upstream-coverage / traceability (leitura manual de `traceability.json`) | PASS | Os 16 ACs da Unit (AC2.1.1 a AC2.3.3, AC4.3.1 a AC4.3.3) aparecem em `stories.md` e têm alvo de BR; as regras sem AC estão em `reverse` com justificativa. |
| linter / type-check | Não rodados | Não se aplicam a artefatos em Markdown e JSON desta etapa; nenhum código foi gerado. |
| Verificação no código existente | `observation_sample` tem índice `(chain, mint, field, observed_at)`, a limpeza apaga só o que passou de 24 h (comparação estrita, de hora em hora) e o scanner mantém os mesmos itens na atualização de 15 s | A janela da referência e a leitura por token são viáveis; a releitura de 5 min não deixa token sem tendência. |

### Summary

O desenho é implementável e coerente com a retenção, o índice e a tela de hoje. A lacuna relevante é a origem do preço atual e da fonte da referência, que o contrato C6 não resolve (1 Major), mais pontas menores de especificação. READY com 1 Major (limite de 2).
