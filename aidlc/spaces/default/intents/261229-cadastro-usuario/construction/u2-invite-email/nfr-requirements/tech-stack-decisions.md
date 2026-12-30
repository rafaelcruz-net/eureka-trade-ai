# Decisões de tecnologia: U2 `u2-invite-email`

Fontes: `technology-stack.md`, `requirements.md` NFR2, NFR9 e NFR11, `functional-spec.md`, `rules.md` BR3.2 e BR5, `contract-summary.md` C5 e `nfr-requirements-questions.md`.

## TS-1. Limpeza no modelo da lista de espera

- **Contexto**: o e-mail do convite vencido precisa sair em até 24 horas (FR1.3).
- **Decisão**: uma tarefa horária própria no módulo `identity`, com trava entre processos, lotes e métricas, como a da lista de espera [Q2].
- **Consequências**: nenhuma migração nem evento de auditoria. Falha da limpeza aparece por métrica e alerta, não na página de saúde.
- **Alternativas rejeitadas**: a execução comum das limpezas de login e sessão, que pede uma migração só para aceitar o nome novo e grava 24 eventos por dia; apagar só quando alguém abre a lista, que não garante o prazo.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| API | Java e Spring Boot de hoje, módulo `identity` | ADR-001 |
| Banco | a coluna criada na U1 | sem migração |
| Marca do corpo | `RequestDigest` com chave, da U1 | ADR-009 |
| Tela | kit do admin como está | paridade; o visual do kit não muda |
| Conferência na tela | a mesma regra simples de formato, sem pacote | o servidor decide |
| Testes | JUnit, Testcontainers, Jest, Playwright e `promtool` de hoje | padrão do projeto |

## Construção e testes

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | O diálogo funciona só pelo teclado, com rótulo visível, erro ligado ao campo, foco no primeiro campo e no primeiro erro, e volta do foco a quem o abriu | Jest e spec |
| NFR9.2 | Só cores do tema, com contraste de pelo menos 4,5:1 nos dois temas | teste de contraste de hoje |
| NFR9.3 | A tela de convites e o diálogo não rolam para o lado em 360 px; a tabela rola na própria região | spec |
| NFR11.1 | BR1 a BR4 têm o teste escrito antes do código; telas e rotas, depois | ordem no resumo da Unit |
| NFR11.2 | Piso de 80% de linhas na API e no `apps/admin` | JaCoCo e Jest |
| NFR11.3 | Nenhum caso do `verify.sh` se perde e o arquivo não muda | contagem com `playwright test --list` |
| NFR11.4 | Só e-mails inventados, em `example.test` ou `example.com` | revisão |
| NFR11.5 | Os testes de lista fechada rodam antes do push: rotas, contratos, retenção e agendador | saída no resumo da Unit |
