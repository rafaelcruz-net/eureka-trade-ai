# Desenho de desempenho: U7 `u7-account-block`

Fontes: `performance-requirements.md`, `functional-spec.md` F1 a F4, `contract-summary.md` C6, C9 e C10, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| PD-1. Leitura | uma consulta pelas chaves; o bloqueio é mais uma junção pela chave primária, sem ida nova com o cadastro ligado |
| PD-2. Cadastro desligado | a leitura e a trava de quem compra passam a acontecer, com as mesmas idas de quando ele está ligado |
| PD-3. Bloquear | chave de repetição, trava, leitura, gravação e evento; nenhuma chamada externa |
| PD-4. Desbloquear | o mesmo, mais uma leitura de todos os bots num comando, e uma gravação e um evento por bot mudado |
| PD-5. Lista | a consulta da U6 com mais uma junção pela chave; o filtro usa a mesma |
| PD-6. Resto do produto | `charts` e `real` confirmam no fim |

Nada é guardado em memória, porque o bloqueio precisa valer na leitura seguinte.
