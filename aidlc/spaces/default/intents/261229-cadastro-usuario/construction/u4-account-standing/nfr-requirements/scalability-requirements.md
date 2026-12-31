# Requisitos de escala: U4 `u4-account-standing`

Fontes: `requirements.md` NFR7, `functional-spec.md` F3, F4 e F8, `rules.md` BR5.8 e BR7.3, `contract-summary.md` C9 e C11, `technology-stack.md` e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.7 | Volume | 20 pessoas no beta; o desenho aceita 10.000 contas sem índice novo | teste de NFR7.2 |
| NFR7.8 | Vários bots da mesma pessoa | os ciclos não esperam uns pelos outros por causa da trava da conta | teste com dois ciclos ao mesmo tempo |
| NFR7.9 | Agendador | uma linha de execução a mais, de 26 para 27, igual no mínimo da API, na configuração, na composição e no código da infraestrutura | testes de configuração de hoje |
| NFR7.10 | Memória do limite | até 10.000 contas no contador; a mais antiga sai primeiro | teste do limite |
