# Desenho de desempenho: U2 `u2-invite-email`

Fontes: `performance-requirements.md`, `functional-spec.md` F4 e F6, `contract-summary.md` C5, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| PD-1. Lista | a mesma consulta de hoje, que já lê a coluna do e-mail. `AdminReadLatencyIT` passa a gravar e-mail nos convites |
| PD-2. Limpeza | um comando por lote, com leitura da tabela inteira. Com 10.000 linhas pequenas isso cabe com folga em 5 s; um teste com PostgreSQL real mede |
| PD-3. Repetição | uma leitura a mais pela chave primária, só na resposta repetida |
| PD-4. Convidado | nenhuma consulta nova |

Não há cache nem cenário de carga.
