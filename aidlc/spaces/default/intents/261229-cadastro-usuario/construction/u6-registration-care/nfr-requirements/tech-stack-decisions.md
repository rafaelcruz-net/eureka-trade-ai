# Decisões de tecnologia: U6 `u6-registration-care`

Fontes: `technology-stack.md`, `requirements.md` NFR7, NFR8 e NFR11, `functional-spec.md`, `rules.md` BR4.1, BR4.4 e BR5.3, `contract-summary.md` C6, C8 e C12 e `nfr-requirements-questions.md`.

## TS-1. Busca com o que o PostgreSQL já oferece

- **Contexto**: o admin acha uma pessoa por parte do nome ou do e-mail.
- **Decisão**: comparação de texto sem diferença de maiúsculas, na mesma consulta da lista, sem extensão nem índice novo [Q1].
- **Consequências**: a busca lê todas as contas; medida com 1.000. A diferença de acentos continua valendo.
- **Alternativas rejeitadas**: extensão de busca por trechos, que muda o banco para um ganho que 20 pessoas não sentem; busca no navegador, que levaria todas as pessoas para lá.

## TS-2. Tabela própria para o motivo

- **Contexto**: o motivo é texto livre, precisa sair na exclusão e não pode ir para a auditoria, que não é apagada.
- **Decisão**: a tabela `admin_action_reason`, do módulo `administration`, com uma operação pública de apagar que a exclusão chama.
- **Consequências**: `privacy` passa a conhecer a interface pública de `administration`. Não há dependência no sentido contrário.
- **Alternativas rejeitadas**: guardar na auditoria, que ficaria para sempre; guardar no cadastro, que só teria o último motivo e não serviria ao desbloqueio.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| Linguagem e estrutura | Java, Spring Boot, Next.js de hoje | nenhum pacote novo |
| Banco | migração `0042`, só de expansão | NFR8.7 |
| Telas do admin | o kit de hoje, no modelo da "Lista de espera" | a regra do projeto não deixa mudar o visual do admin |
| Tela Conta | as peças do formulário da U5 | uma regra só para os campos |

## Construção e testes

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | BR1 a BR3 e BR5 têm o teste escrito antes do código | ordem no resumo da Unit |
| NFR11.2 | Piso de 80% de linhas na API, no `apps/web` e no `apps/admin` | JaCoCo e Jest |
| NFR11.3 | Nenhum caso do `verify.sh` se perde | contagem com `playwright test --list` |
| NFR11.4 | Só pessoas inventadas, em `example.test`, com o CPF do ajudante de teste | revisão |
| NFR11.5 | Os testes de lista fechada rodam antes do push: rotas, contratos, retenção, migrações, termos proibidos, paridade dos apps e fronteiras | saída no resumo da Unit |
