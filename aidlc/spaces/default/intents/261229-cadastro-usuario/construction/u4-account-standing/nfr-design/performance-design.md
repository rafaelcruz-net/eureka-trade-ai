# Desenho de desempenho: U4 `u4-account-standing`

Fontes: `performance-requirements.md`, `functional-spec.md` F1, F3, F4, F5, F8 e F9, `contract-summary.md` C2, C4 e C9, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| PD-1. Leitura | uma linha da conta com dois encontros pela chave primária. Um teste mede com 10.000 contas |
| PD-2. Trava de rotas | uma consulta por requisição nas rotas fechadas; nenhuma nas liberadas nem com o cadastro desligado. Um teste conta as consultas |
| PD-3. Ciclo | uma leitura com trava no começo e uma simples na barreira, só em compra |
| PD-4. Ordem REAL | uma leitura em cada passo de SD-5, na transação que o passo já abre; a assinatura abre uma curta. Automática: ciclo 2, reserva 2, assinatura 1, envio 2: 7 idas. Com a pessoa: ciclo 2, reserva 2, abrir 1, tomar 2, enviar 2: 9 idas. Um teste conta por caminho |
| PD-5. Painel ao vivo | uma leitura por canal e por rodada com algo a enviar |
| PD-6. Completar o cadastro | as mesmas gravações da entrada, mais a trava da conta; teste com 20 pessoas |
| PD-7. Posições | as leituras que o fechamento e o P&L já fazem; teste com 20 leituras |
| PD-8. Carga | `charts` passa a gravar o cadastro das contas que cria, com o comando que `registration.mjs` já tem |

## Diferença do requisito

O NFR7.6 dizia 5 e 6 idas ao banco no REAL. São 7 e 9, porque travar e ler precisam ser dois comandos (RD-2). As idas ficam espalhadas por transações diferentes, com segundos entre elas, e são buscas pela chave. No PAPER continuam 2.

Não há cache.
