# Requisitos de desempenho: U2 `u2-invite-email`

Fontes: `requirements.md` NFR7, `functional-spec.md` F1 a F6, `rules.md`, `contract-summary.md` C5, `technology-stack.md` e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.1 | Lista de convites | p95 de até 2 s com 20 leituras ao mesmo tempo, o limite de hoje | `AdminReadLatencyIT`, com e-mail nos convites |
| NFR7.2 | Rodada da limpeza | até 5 s com 10.000 convites, 1.000 deles vencidos com e-mail | teste com PostgreSQL real |
| NFR7.3 | Rotas do convidado | nenhuma leitura nova | revisão do código |

A emissão e a revogação ganham só uma leitura ou um campo a mais e não têm alvo próprio.

Não há cenário de carga próprio [Q3]. A publicação continua pedindo `u3`, `charts` e `real` verdes no mesmo SHA.
