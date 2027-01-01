# Desenho de escala: U6 `u6-registration-care`

Fontes: `scalability-requirements.md`, `functional-spec.md` F3 e F6, `contract-summary.md` C6 e C12, `tech-stack-decisions.md` e `nfr-design-questions.md`.

| Tema | Desenho |
|---|---|
| ED-1. Volume | sem índice de texto; o teste com 1.000 contas é o limite declarado |
| ED-2. Páginas | pela hora de entrada e pelo id, os dois em ordem decrescente; conta nova entra antes da primeira página e não empurra as seguintes |
| ED-3. Motivos | índice por tenant e conta em `admin_action_reason` |
| ED-4. Processos | nada em memória além do contador de tentativas da U4, que é por processo |
