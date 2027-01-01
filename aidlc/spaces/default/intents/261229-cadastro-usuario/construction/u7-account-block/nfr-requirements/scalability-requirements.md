# Requisitos de escala: U7 `u7-account-block`

Fontes: `requirements.md` NFR7, `functional-spec.md` F1 e F4, `rules.md` BR1.4 e BR3.2, `contract-summary.md` C9 e C12, `technology-stack.md` e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.7 | Volume | 20 pessoas no beta; a lista é medida com 1.000 contas, e a leitura da situação, com 10.000 | testes de NFR7.1 e NFR7.5 |
| NFR7.8 | Bloqueios | no máximo um por conta, achado pela chave da conta | teste da migração |
| NFR7.9 | Processos | o bloqueio feito numa API vale em todas e no worker na leitura seguinte | teste com duas instâncias da leitura |

Acima de 1.000 contas, medir de novo antes de abrir mais convites.
