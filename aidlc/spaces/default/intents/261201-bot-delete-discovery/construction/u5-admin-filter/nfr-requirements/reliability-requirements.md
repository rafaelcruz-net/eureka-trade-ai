# Requisitos de confiabilidade — U5 `u5-admin-filter`

Base: `construction/u5-admin-filter/functional-design/functional-spec.md` (F2 a F7) e `rules.md` (BR1.4, BR1.5, BR2.2, BR3.1, BR5.1), `inception/requirements-analysis/requirements.md` (NFR1, NFR7, NFR10), `inception/contract-design/contract-summary.md` (C5), `codekb/eureka-trader-ai/technology-stack.md`.

## Falhas e degradação

- **NFR10.1** A U5 não cria tabela, coluna nem migração de dados. Se a NFR4.10 pedir um índice, ele é só acréscimo, criado sem travar escrita (`CREATE INDEX CONCURRENTLY`, ou o equivalente do Liquibase) e com o rollback que apaga só o índice (expand-contract, team.md Deployment).
- **NFR10.2** Pesos de risco ilegíveis, contagem de afetados ilegível ou falha da auditoria impedem a criação da versão: a resposta é 503 com o código estável, e nada fica gravado pela metade (BR1.4, BR2.2, BR3.1). Teste para cada uma das três falhas.
- **NFR10.3** Uma falha ao ler o filtro no ciclo continua com o comportamento da U1 (`FILTER_UNAVAILABLE`, o ciclo só avalia saídas). A U5 não muda esse caminho.
- **NFR10.4** A tela do admin trata 409 `FILTER_VERSION_CONFLICT` recarregando a vigente sem perder o que foi digitado, e 409 `AFFECTED_COUNT_CHANGED` mostrando a confirmação de novo (BR6.2, BR6.3). Nenhum erro é repetido sozinho pela tela; a pessoa decide reenviar, e o reenvio usa uma chave nova (NFR3.6).

## Integridade

- **NFR1.1** A U5 só lê o ledger (`paper_order`) e nunca faz UPDATE nem DELETE em lançamento, ordem ou posição. Teste: a regra ArchUnit do `ledger` mantém a leitura nova sem escrita.
- **NFR10.5** A versão nova e a sua auditoria são gravadas numa só transação; um ciclo que começa durante a gravação lê a versão anterior ou a nova inteira, nunca uma versão pela metade.

## Rollback

- **NFR10.6** Voltar a imagem da API para antes da U5 remove só as rotas novas. As versões criadas continuam no banco e continuam valendo para o ciclo, que já as lê desde a U1. Para voltar o filtro, o administrador cria uma versão nova com os valores antigos; uma versão nunca é apagada.

## Determinismo

- **NFR7.1** A consulta das metas recebe "agora" do relógio injetável (PENDING e a janela dependem dele). Os testes usam relógio fixo e dados semeados, sem depender da ordem de execução.
- **NFR7.2** O teste da amostra da CoinGecko usa só o arquivo gravado, sem rede, e roda igual no Linux da CI e no Windows local (BR5.1).
