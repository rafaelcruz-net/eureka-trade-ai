# Decisões de pilha — U5 `u5-admin-filter`

Base: `codekb/eureka-trader-ai/technology-stack.md`, `construction/u5-admin-filter/functional-design/functional-spec.md` (seções 2, 3 e 7) e `rules.md`, `inception/requirements-analysis/requirements.md` (NFR6, NFR8, NFR9), `inception/contract-design/contract-summary.md` (C5).

A U5 não acrescenta tecnologia. Cada parte usa o que já existe:

| Parte | Escolha | Por quê |
|---|---|---|
| Rotas do admin | Spring Boot 3.5 Web MVC no módulo `administration` | o módulo já concentra as rotas do administrador (ADR-007) |
| Banco | PostgreSQL 17 com `JdbcClient`, tabelas existentes | a U5 não cria tabela (NFR10.1) |
| Idempotência | mecanismo comum do `identity` (`IdempotencyGuard`) | regra do projeto: o mecanismo comum em toda Unit nova (project.md, Corrections) |
| Auditoria | `audit.api` com a saída transacional; recusas em transação própria | padrão das recusas de criação de bot REAL (NFR3.8) |
| Contrato | `openapi-admin.yaml`, tipos do app admin gerados, `check:api` | NFR9 e team.md (Contrato entre frontend e backend) |
| Tela | Next.js 15 no `apps/admin`, componentes e `TableScroll` existentes | NFR6 e project.md (360 px) |
| Valores | `BigDecimal` para liquidez, volume e parcelas; inteiros para holders, idade e risco | project.md (NEVER ponto flutuante) |
| Gravação da amostra | script `bash` em `scripts/` que chama a rotina de listagem do coletor da CoinGecko já existente | sem cliente HTTP novo; o leitor usado no teste é o mesmo do coletor |

## Testes

- **NFR8.1** A U5 segue a ordem test-after: nenhuma das suas regras está na lista de testes antes do código (team.md, Testing Posture). Os testes obrigatórios por risco que tocam a U5 entram e ficam verdes:
  - a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la;
  - separação entre REAL e PAPER, na contagem e nas metas (NFR2.1).
- **NFR8.2** Ferramentas: JUnit 5, Testcontainers e ArchUnit no backend; Jest com Testing Library no `apps/admin` com o piso de 80%; Playwright para um spec de ponta a ponta do admin, que muda o filtro e confere o histórico. Esse spec muda o estado do filtro que os specs do app web usam, então roda por último, com prefixo `zz-` (project.md, Testing Posture), e o seu fim cria uma versão com os valores da versão 1 para os specs seguintes não dependerem dele.

## Acessibilidade e contrato

- **NFR6.1** Telas M9 e das metas: h1, rótulo visível em cada campo, foco visível, diálogo com foco preso e Esc, status em texto (nunca só por cor), estados de carregando, erro e vazio distintos e, em 360 px, tabelas dentro de `TableScroll` sem rolar a página para o lado (BR6.5). O spec de ponta a ponta confere a largura de 360 px das duas telas.
- **NFR9.1** O `openapi-admin.yaml` ganha as quatro rotas da seção 7 do functional-spec, com os códigos de erro novos e o `IDEMPOTENCY_CONFLICT` (NFR3.14). Os tipos do app admin são gerados do contrato.

## Separação dos modos

- **NFR2.1** A contagem de afetados devolve PAPER e REAL separados, e nenhuma resposta, tela ou log da U5 soma os dois. O indicador de 24 horas conta só bots PAPER. Teste: a resposta não tem campo de total, e a tela mostra as duas contagens em linhas separadas.

## Metas

- **NFR11.1** As metas são calculadas na consulta, a partir de `bot_creation_fact`, `app_user.created_at` dos convidados e `paper_order`, sem tabela nova (BR4.1 a BR4.6). "Bot criado" é o bot que saiu do rascunho, porque o fato de criação é gravado nesse momento. Um rascunho nunca validado ou apagado de verdade não conta, e a nota da tela diz isso.
- **NFR11.2** Conta como "primeira ordem PAPER" a primeira ordem PAPER executada do bot. Uma ordem recusada pelos controles de risco ou não executada não conta.
