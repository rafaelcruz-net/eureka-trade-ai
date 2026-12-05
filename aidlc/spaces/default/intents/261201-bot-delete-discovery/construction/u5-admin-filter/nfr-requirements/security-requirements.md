# Requisitos de segurança — U5 `u5-admin-filter`

Base: `construction/u5-admin-filter/functional-design/functional-spec.md` e `rules.md` (BR1.1, BR1.8, BR3.1, BR3.2, BR4.5, BR5.2), `inception/requirements-analysis/requirements.md` (NFR3, NFR9), `inception/contract-design/contract-summary.md` (C5, C10), `codekb/eureka-trader-ai/technology-stack.md` e `nfr-requirements-questions.md` (Q3).

A U5 abre a primeira rota que muda o comportamento de compra de todos os bots em descoberta, PAPER e REAL: o filtro padrão. Os requisitos abaixo limitam essa mudança ao administrador, sempre acima dos mínimos e sempre auditada.

## Autorização

- **NFR3.1** Toda rota nova (`/api/v1/admin/discovery/**` e `/api/v1/admin/beta-goals`) exige o papel ADMIN duas vezes: na regra de rota do admin e no controlador (`AdminAccess.requireAdministrator`), como as rotas de admin de hoje (Q3). Sem sessão: 401. Outro papel: 403 `FORBIDDEN_ROLE`, com um único `REQUEST_FORBIDDEN` auditado (BR1.1). Teste de integração para cada rota com BETA_USER, sem sessão e com ADMIN; é o teste obrigatório por risco "a mudança do filtro padrão é auditada e só o papel ADMIN consegue fazê-la" (team.md).
- **NFR3.2** O autor da versão (`createdBy`) e da auditoria vem do principal autenticado, nunca do corpo. Teste: um corpo com campo `actor` ou `createdBy` é ignorado e o autor gravado é o do token.
- **NFR3.3** Nenhuma assinatura de carteira nova é pedida para mudar o filtro (Q3). As travas são os mínimos conferidos no servidor (BR1.3), a confirmação de contagem no servidor (BR2.3) e a versão base (BR1.5); nenhuma delas pode ser desligada pelo cliente.

## Integridade da mudança

- **NFR3.4** Os mínimos fixos (liquidez e volume ≥ 10.000, holders ≥ 50, idade ≥ 10 minutos, risco ≤ limite MÉDIO dos pesos ativos) são conferidos no servidor em toda criação, independentemente da validação da tela (BR1.3). Teste com cada campo um passo abaixo do mínimo e exatamente no mínimo.
- **NFR3.5** Uma versão nunca é alterada nem apagada por nenhum caminho de código (BR1.7). Teste: o repositório do `discovery` não tem UPDATE nem DELETE em `default_filter_version` (ArchUnit ou varredura do SQL), e o histórico depois de três criações traz as três mais a versão 1 iguais ao que foram gravadas.
- **NFR3.6** A criação é idempotente pelo mecanismo comum do `identity` (BR1.8). A mesma chave com o mesmo corpo devolve a mesma resposta, sem segunda versão nem segunda auditoria; a mesma chave com corpo diferente é recusada pelo mecanismo comum com 409 `IDEMPOTENCY_CONFLICT`. Uma recusa de domínio não fica gravada na chave, e a tela gera uma chave nova a cada envio depois de um 409 `AFFECTED_COUNT_CHANGED`. Teste do ciclo completo: 409 `AFFECTED_COUNT_CHANGED` e confirmação com os números novos e chave nova, que cria a versão.

## Auditoria

- **NFR3.7** A versão criada é auditada na mesma transação da gravação (BR3.1): se a auditoria não grava, a versão não existe (503). Teste com a saída de auditoria falhando.
- **NFR3.8** As recusas de domínio (BR1.2, BR1.3, BR1.5, BR1.6, BR2.3) são auditadas em transação própria, depois do desfazer da transação da recusa, seguindo o padrão já usado nas recusas de criação de bot REAL, para o registro não sumir com o rollback (BR3.2). Teste: cada recusa deixa exatamente um `DEFAULT_FILTER_VERSION_REFUSED` e nenhuma versão.

## Dados pessoais

- **NFR3.9** A consulta das metas só devolve o identificador curto da conta (8 caracteres do tenantId), instantes e contagens; nunca endereço de carteira, nome ou outro dado pessoal (BR4.5). Teste: a resposta serializada não contém nenhum endereço de carteira das contas de teste.
- **NFR3.10** Contas anonimizadas não aparecem nas metas: o fato de criação some com a conta, e a leitura do primeiro login ignora contas anonimizadas. Teste: depois de anonimizar uma conta de convidado, ela sai da tabela e dos indicadores.
- **NFR3.11** Logs da U5 nunca trazem endereço de carteira, token de sessão, cabeçalho `Authorization` nem a chave da CoinGecko (project.md, Forbidden).

## Amostra da CoinGecko

- **NFR3.12** O comando de gravação lê a chave da CoinGecko do `.env` de quem roda e nunca a escreve na amostra, no log nem na saída (BR5.2). O arquivo da amostra passa pela varredura de segredos (Gitleaks) no pré-commit e na CI. Teste: o teste da amostra falha se o arquivo contém o nome do cabeçalho da chave ou um valor com o formato de chave.

## Isolamento entre contas

- **NFR3.13** As leituras novas fora de uma conta (`DiscoveryUsage.countUsingDefaultFilter`, `creationFacts`, `FirstLogin.guestFirstLogins`, `PaperFirstOrder.firstOrderAt`) são de agregação do administrador, como as contagens do painel do admin que já existem (`IdentityCounts`, `ActiveBots`), e só podem ser chamadas pelo `administration`. Elas nunca servem uma rota de usuário. Uma regra ArchUnit restringe os chamadores dessas interfaces ao `administration` (team.md, Fronteiras de módulos). Teste: ArchUnit com uma amostra que viola a regra.
- **NFR3.14** O 409 `IDEMPOTENCY_CONFLICT` da NFR3.6 corrige a BR1.8 do Functional Design, que falava em 422; o contrato C5 ganha esse código.
