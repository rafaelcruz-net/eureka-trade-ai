# Desenho de desempenho: U6 `u6-registration-care`

Fontes: `performance-requirements.md`, `functional-spec.md` F1 a F4, `contract-summary.md` C3 e C6, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| PD-1. Lista | uma consulta: conta, carteira principal, cadastro e recusa, pelas chaves de hoje; pede uma linha a mais para saber se há outra página. Um teste mede com 1.000 contas e conta as consultas |
| PD-2. Máscara | até 100 CPFs decifrados por página, na memória; faz parte do tempo medido em PD-1 |
| PD-3. Próprio cadastro | uma leitura pela chave da conta, além das duas conferências de hoje |
| PD-4. Mudança e correção | repetição, trava, leitura, gravação, evento e, na correção, motivo; nenhuma chamada externa dentro da transação |
| PD-5. Tela Conta | duas leituras independentes e ao mesmo tempo; cada parte mostra o seu carregamento |
| PD-6. Resto do produto | nenhum ciclo, barreira ou filtro ganha leitura; `charts` e `real` confirmam no fim |

Não há cache: um dado corrigido aparece na leitura seguinte.
