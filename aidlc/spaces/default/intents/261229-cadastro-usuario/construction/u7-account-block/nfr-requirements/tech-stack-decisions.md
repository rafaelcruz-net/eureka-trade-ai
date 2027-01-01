# Decisões de tecnologia: U7 `u7-account-block`

Fontes: `technology-stack.md`, `requirements.md` NFR5, NFR8 e NFR11, `functional-spec.md`, `rules.md` BR3.1 a BR3.3 e BR5.1, `contract-summary.md` C9, C10 e C12 e `nfr-requirements-questions.md`.

## TS-1. Tabela própria para o bloqueio

- **Contexto**: o bloqueio precisa valer com o cadastro desligado, guardar quem, quando e por quê, e sair inteiro no desbloqueio e na exclusão.
- **Decisão**: tabela `account_block`, do módulo `identity`, com uma linha por conta bloqueada, como no contrato C12.
- **Consequências**: a leitura da situação ganha uma junção pela chave. A versão anterior não vê o bloqueio.
- **Alternativas rejeitadas**: o estado `DISABLED` da conta, que encerra a sessão e corta o saque; uma coluna na conta, que deixaria o motivo junto de quem nunca foi bloqueado.

## TS-2. Situação lida a cada vez

- **Contexto**: o bloqueio vale na próxima ação e antes da próxima compra.
- **Decisão**: ler do banco em toda requisição fechada e em todo ponto de compra, sem memória, com o cadastro ligado ou desligado [Q1].
- **Consequências**: uma leitura por chave a mais com ele desligado; uma falha de leitura fecha.
- **Alternativas rejeitadas**: memória de poucos segundos, que deixaria passar uma compra; aviso entre processos, que se perde.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| Linguagem e estrutura | Java, Spring Boot, Next.js de hoje | nenhum pacote novo |
| Banco | migração `0043`, só de expansão | NFR8.7 |
| Diálogos do admin | o kit de hoje | a regra do projeto não deixa mudar o visual do admin |
| Página da pessoa | as peças da U5 | uma lista só de saídas |

## Construção e testes

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | BR1 a BR5 têm o teste escrito antes do código | ordem no resumo da Unit |
| NFR11.2 | Piso de 80% de linhas na API, no `apps/web` e no `apps/admin` | JaCoCo e Jest |
| NFR11.3 | Nenhum caso do `verify.sh` se perde | contagem com `playwright test --list` |
| NFR11.4 | Só pessoas inventadas, em `example.test`, com o CPF do ajudante de teste | revisão |
| NFR11.5 | Os testes de lista fechada rodam antes do push: rotas, contratos, retenção, migrações, termos proibidos, paridade dos apps e fronteiras | saída no resumo da Unit |
