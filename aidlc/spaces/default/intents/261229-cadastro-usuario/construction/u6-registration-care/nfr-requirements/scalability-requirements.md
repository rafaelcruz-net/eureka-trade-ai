# Requisitos de escala: U6 `u6-registration-care`

Fontes: `requirements.md` NFR7, `functional-spec.md` F3 e F6, `rules.md` BR4.1 e BR5.3, `contract-summary.md` C6 e C12, `technology-stack.md` e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.7 | Volume | 20 pessoas no beta; a lista aceita 1.000 contas sem índice de texto [Q1] | teste de NFR7.1 |
| NFR7.8 | Páginas | 50 por página, no máximo 100; a página seguinte não repete nem pula conta quando entra uma nova | teste com conta criada entre duas páginas |
| NFR7.9 | Motivos | os de uma conta são achados sem ler a tabela inteira | teste confere que o índice por tenant e conta existe na migração |

Acima de 1.000 contas, medir de novo antes de abrir mais convites.
