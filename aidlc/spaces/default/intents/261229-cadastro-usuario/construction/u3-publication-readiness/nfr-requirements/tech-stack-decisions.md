# Decisões de tecnologia: U3 `u3-publication-readiness`

Fontes: `technology-stack.md`, `requirements.md` NFR1, NFR8, NFR10 e NFR11, `contract-summary.md` C11 e C12 e `nfr-requirements-questions.md`.

## TS-1. v6 como pasta nova, em preparação

- **Contexto**: o texto precisa estar pronto e testado antes da resposta do advogado, sem valer.
- **Decisão**: `terms/v6/`, sem os campos de revisão e sem a marca de atual, como a v5 ficou antes de valer. As linhas de prazo entram no catálogo com "a partir da v6".
- **Consequências**: a API a ignora na subida, com um aviso no log. Uma mudança pedida pelo advogado é feita na mesma pasta enquanto não houver revisão registrada. Pôr em vigor é um commit próprio.
- **Alternativas rejeitadas**: guardar o texto só num documento, porque a comparação com o catálogo ficaria para a última hora; editar a v5, que é proibido.

## TS-2. Chaves no Secrets Manager

- **Contexto**: a API não pode usar o KMS, que é só do TxSigner.
- **Decisão**: três segredos criados sem valor, injetados pelo ECS só no contêiner da API. As duas chaves do CPF têm 30 dias para desfazer uma exclusão; a da marca, 7, como as outras.
- **Consequências**: cerca de US$ 1,20 por mês. O fundador grava os valores e guarda uma cópia das duas chaves do CPF.
- **Alternativas rejeitadas**: chave no KMS, que contraria a regra do projeto; trava do Terraform contra destruição (`prevent_destroy`), que impede os testes sem conta de limparem o que simulam.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| Prazos | o catálogo do módulo `privacy`, sem lista de pendentes | todas as linhas são "enquanto a conta existir" ou têm limpeza pronta |
| Alerta local | regra em `waitlist-alerts.yml` [Q5] | a CI já confere esse arquivo |
| Alarme na AWS | CloudWatch, no módulo de hoje | mesmo caminho dos outros |
| Runbook | um arquivo novo em `docs/runbooks/` | o do site é longo e trata de outro assunto |
| Pacotes | nenhum novo | nada pede |

## Construção e testes

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | Os testes do texto e dos prazos são escritos antes deles | ordem no resumo da Unit |
| NFR11.2 | Piso de 80% de linhas na API | JaCoCo |
| NFR11.3 | `terraform fmt`, `validate`, `test` e Checkov passam à mão, sem conta da AWS; nenhum `plan` real e nenhum `apply` | saída no resumo da Unit |
| NFR11.4 | Nenhum caso do `verify.sh` muda | contagem com `playwright test --list` |
| NFR11.5 | Os testes de lista fechada de prazos, textos, alarmes e segredos rodam antes do push | saída no resumo da Unit |
