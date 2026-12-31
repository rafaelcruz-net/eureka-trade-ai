# Decisões de tecnologia: U4 `u4-account-standing`

Fontes: `technology-stack.md`, `requirements.md` NFR7, NFR8 e NFR11, `functional-spec.md`, `rules.md` BR3.1, BR4.3 e BR5.8, `contract-summary.md` C4, C8, C9 e C12 e `nfr-requirements-questions.md`.

## TS-1. Situação lida no banco a cada uso

- **Contexto**: a recusa precisa valer na próxima ação e na próxima compra, em dois processos.
- **Decisão**: uma consulta única no módulo `identity`, sem memória entre leituras, com uma variante que segura a linha da conta para quem compra [Q1].
- **Consequências**: uma leitura a mais por requisição, medida nos cenários de hoje.
- **Alternativas rejeitadas**: memória curta, que deixa comprar depois da recusa; situação dentro do token, que só muda quando ele é renovado; coluna de situação na conta, que pode discordar do cadastro.

## TS-2. Trava num filtro próprio

- **Contexto**: ADR-005 pede um lugar só para abrir e fechar rotas.
- **Decisão**: um filtro logo depois do novo aceite, com a lista em código e um teste que a compara com o registro de rotas.
- **Consequências**: rota nova nasce fechada e a CI exige a decisão.
- **Alternativas rejeitadas**: marcar cada controlador, que esquece rota; juntar com o filtro do aceite, que mistura duas regras e as suas listas.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| Linguagem e estrutura | Java e Spring Boot de hoje | nenhum pacote novo |
| Banco | migração `0041`, só de expansão | NFR8.7 |
| Limite por conta | a janela em memória da U1, generalizada | uma regra só |
| Contagem das contas | tarefa a cada minuto na API | modelo dos pedidos de titular |
| App web | tipos gerados e o texto do motivo novo, sem tela | o contrato muda, e a CI compara |

## Construção e testes

| ID | Requisito | Como se confere |
|---|---|---|
| NFR11.1 | BR1 a BR5 e BR7.1 têm o teste escrito antes do código, na ordem: situação e recusa, trava de rotas, compras e assinatura, painel ao vivo | ordem no resumo da Unit |
| NFR11.2 | Piso de 80% de linhas na API e no `apps/web` | JaCoCo e Jest |
| NFR11.3 | Nenhum caso do `verify.sh` se perde, e o arquivo não muda | contagem com `playwright test --list` |
| NFR11.4 | Só pessoas inventadas, em `example.test`, com o CPF do ajudante de teste | revisão |
| NFR11.5 | Os testes de lista fechada rodam antes do push: rotas, contratos, retenção, migrações, motivos, agendador e fronteiras | saída no resumo da Unit |

NFR9 (acessibilidade e tela pequena) não tem trabalho aqui: as telas são da U5.
