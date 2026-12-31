# Desenho de escala: U4 `u4-account-standing`

Fontes: `scalability-requirements.md`, `functional-spec.md` F4 e F8, `contract-summary.md` C9 e C11, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| ED-1. Tabelas | `registration_refusal` com a conta como chave; nenhum índice a mais |
| ED-2. Ciclos juntos | a trava dos compradores é compartilhada, então dois bots da mesma pessoa não se esperam |
| ED-3. Agendador | 27 linhas de execução no mínimo da API, em `application.yml`, em `docker-compose.yml` e em `infra/terraform/main.tf`, com os testes que fixam o valor |
| ED-4. Contador por conta | até 10.000 contas; sai a de tentativa mais antiga, como na U1 |
| ED-5. Processos | a situação vem sempre do banco, então vale em todos. O contador é por processo, como o da U1 |
