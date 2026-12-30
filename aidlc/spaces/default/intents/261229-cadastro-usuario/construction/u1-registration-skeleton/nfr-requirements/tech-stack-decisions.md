# Decisões de tecnologia: U1 `u1-registration-skeleton`

Fontes: `technology-stack.md`, `requirements.md` NFR1, NFR9 e NFR11, `functional-spec.md`, `rules.md` BR1, BR3 e BR7, `contract-summary.md` C11, `team.md` ("Cadastro na API", "Formulário do cadastro no app") e `nfr-requirements-questions.md`.

## TS-1. Cifra e marca com o que o Java já tem

- **Contexto**: o CPF precisa de cifra com autenticação e de uma marca comparável (NFR1).
- **Decisão**: AES-256-GCM e HMAC-SHA-256 da biblioteca padrão do Java, numa peça só do módulo `identity` [Q1].
- **Consequências**: nenhum pacote novo. A chave fica na configuração do processo. Trocar a chave exige um plano próprio de recifragem.
- **Alternativas rejeitadas**: pacote de criptografia, que é mais uma dependência para o mesmo resultado; cifra no banco, que levaria a chave a ele e ao log; KMS, que é só do TxSigner.

## Demais escolhas

| Assunto | Escolha | Motivo |
|---|---|---|
| API | Java e Spring Boot de hoje, módulo `identity` | ADR-001 |
| Banco | PostgreSQL e Liquibase de hoje, migração `0040` | padrão do projeto |
| Limites | código em memória, no padrão dos limites de hoje | sem serviço novo |
| Países | arquivo do projeto com os códigos ISO 3166-1, um na API e um no app, comparados por teste | sem pacote novo |
| CPF e data na tela | conferência própria, sem máscara nem pacote | regra do time |
| Tela | kit de hoje (`CanvasField`, `CanvasInput`, `<select>` nativo) | paridade e specs |
| Testes | JUnit, Testcontainers, ArchUnit, Jest e Playwright de hoje | padrão do projeto |

## Construção e testes

| ID | Requisito | Como se confere |
|---|---|---|
| NFR9.1 | As telas 1 a 7 e 18 funcionam só pelo teclado, com rótulo visível, erro ligado ao campo e foco no primeiro erro | Jest e spec |
| NFR9.2 | Contraste de pelo menos 4,5:1 nos dois temas, só com cores do tema | teste de contraste de hoje |
| NFR9.3 | Sem rolagem lateral em 360 px, nos dois temas | spec |
| NFR11.1 | As regras BR1 a BR6 têm o teste escrito antes do código; telas, controladores e migração, depois | ordem no resumo da Unit |
| NFR11.2 | Piso de 80% de linhas na API e no `apps/web` | JaCoCo e Jest |
| NFR11.3 | Nenhum caso do `verify.sh` se perde; a referência é medida no commit de partida | contagem com `playwright test --list` |
| NFR11.4 | Só pessoas inventadas, segundo BR8.2 | revisão; `example.test` nos dados |
| NFR11.5 | Os testes de lista fechada de `team.md` ("Listas fechadas que o cadastro alcança") rodam antes do push | saída dos testes no resumo da Unit |
