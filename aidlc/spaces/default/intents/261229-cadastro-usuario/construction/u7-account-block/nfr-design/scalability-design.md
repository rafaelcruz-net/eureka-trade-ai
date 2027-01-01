# Desenho de escala: U7 `u7-account-block`

Fontes: `scalability-requirements.md`, `functional-spec.md` F1 e F4, `contract-summary.md` C9 e C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| ED-1. Volume | uma linha por conta bloqueada, achada pela chave; sem índice novo |
| ED-2. Processos | o banco é a única fonte; API e worker leem a cada vez, sem aviso entre eles |
| ED-3. Medida | leitura da situação com 10.000 contas; lista com 1.000 |
