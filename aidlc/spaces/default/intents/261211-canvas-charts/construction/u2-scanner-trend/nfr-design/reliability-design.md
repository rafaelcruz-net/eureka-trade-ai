# Desenho de confiabilidade — U2 `u2-scanner-trend`

Base:
- `nfr-requirements/reliability-requirements.md` (NFR1.11 a NFR1.13, NFR2.3, NFR2.4, NFR12.1 a NFR12.3) e `tech-stack-decisions.md` (NFR12.4, NFR12.5);
- `functional-design/functional-spec.md` (F1 a F3, estados da coluna "Tendência") e `rules.md` (BR1.1 a BR1.5, BR2.1 a BR2.4, BR4.2, BR4.3, BR5.1);
- `inception/contract-design/contract-summary.md` (C2, C3: `503 SERVICE_UNAVAILABLE`);
- `nfr-design-questions.md` (as decisões e a confirmação do resumo);
- no código: o `DiscoverySelectionReader` (transação própria só de leitura com `set local statement_timeout` vindo de uma propriedade), o `RealEligibilityReader` (o SQLState `57014` tratado como falha técnica) e a `RuntimeSettingsGuard` (intervalo de duração validado na subida, como a janela do desfazer).

A Unit não tem job nem passada. A confiabilidade aqui é a das duas leituras e da tela.

## Tempo máximo da tendência (NFR1.12)

- **Propriedade:** `memetrade.marketdata.trend-read-timeout`, padrão `2s` em `application.yml`, no módulo que roda a consulta, no padrão de `memetrade.discovery.selection-read-timeout`.
- **Validação na subida:** a `RuntimeSettingsGuard` aceita de `1s` a `5s`. Valor ausente mantém o padrão; valor mal formado ou fora do intervalo recusa a subida da API com uma mensagem que nomeia a propriedade. Testes cobrem valor ausente, mal formado, abaixo de 1 s e acima de 5 s.
- **Transação:** o leitor do `marketdata.infra` abre uma transação própria (`REQUIRES_NEW`), só de leitura, `READ_COMMITTED`, e roda `set local statement_timeout = <ms>` antes da consulta. O `set local` termina com a transação, então a conexão volta ao pool sem o limite.
- **Estouro:** o SQLState `57014` (e qualquer outra falha do banco na tendência) sai do `marketdata` como uma exceção técnica da interface pública (por exemplo, `PriceHistoryUnavailable` no `marketdata.api`), com a causa encadeada. O `scanner` a converte em `503 SERVICE_UNAVAILABLE` em `ProblemDetail`, com `correlationId`, sem SQL nem mensagem do banco.
- **Sem repetição no servidor:** a rota não repete a consulta. O valor de 2 s fica acima do p95 de 1 s, para cortar só a consulta anormal.
- **Teste:** um teste de integração força a consulta a passar do limite (por exemplo, com `pg_sleep` num leitor de teste e o limite mínimo) e confere o `503` e que a conexão volta ao pool (o pool ativo volta ao número de antes).

## A lista nunca espera a tendência (NFR1.11, NFR1.13)

- **Pedidos separados:** a lista e a tendência são dois pedidos. A tabela aparece com a coluna "24h" pronta e a "Tendência" em `loading`.
- **Falha da tendência:** um erro, uma lentidão ou um `429` da tendência muda só a coluna "Tendência": cada célula mostra "—" (`data-state="error"`) e o aviso "Não foi possível carregar a tendência." com "Tentar de novo" aparece acima da tabela. A lista e a atualização de 15 s continuam iguais.
- **Repetição só pela pessoa:** o botão repete só a leitura da tendência e tira o aviso quando ela dá certo. Não há repetição automática nem no servidor nem na tela, além da releitura normal de 5 min.
- **Testes Jest:** a tendência pendente, a tendência falhando (com a lista intacta e o relógio de 15 s seguindo) e o "Tentar de novo".

## Uma falha técnica nunca vira `unknown` (NFR2.3)

- **Lista:** a leitura da lista continua sem tempo máximo, e uma falha do banco continua sendo `503`, como hoje. Uma falha da consulta da referência da variação também derruba a lista inteira em `503`; ela nunca vira `UNKNOWN` numa linha.
- **Tendência:** a falha aparece como "—" e aviso, nunca como o selo do `unknown`.
- **`unknown` só para dado ausente:** os motivos `NO_CURRENT_PRICE`, `NO_REFERENCE` e `NON_POSITIVE_REFERENCE` saem do tipo selado `PriceChange.Unknown`, avaliados nessa ordem (BR1.5), e nunca viram zero. Na tendência, um token sem ponto sai com `points` vazio e `INSUFFICIENT`, mostrado no selo neutro, sem linha plana (BR2.4).
- **Testes:** integração da lista com o banco falhando (`503`) e Jest dos estados `error` e `none` da célula.

## Um único `agora` por pedido (NFR2.4)

- **Lista:** o `ScannerService` lê o relógio injetável uma vez e usa o mesmo instante para montar as linhas, resolver o frescor do preço e chamar `change24h`.
- **Tendência:** o controlador lê o relógio uma vez, passa o instante a `trends` e devolve esse instante em `asOf`.
- **Teste:** unidade com relógio fixo; o domínio do `marketdata` nunca chama `now()` (ArchUnit de hoje).

## Testes que o desenho pede (NFR12.1 a NFR12.5)

- **Antes do código (NFR12.1):** os testes das regras da variação e da tendência (BR1.1 a BR1.5, BR2.1, BR2.2), com os exemplos de cálculo do `functional-spec.md`, são escritos antes das classes do `MarketPriceHistory`; a geração de código registra essa ordem nos commits.
- **Determinismo (NFR12.2):** relógio injetável, seeds fixas, nenhuma rede real; integração com PostgreSQL no Testcontainers e as migrações da aplicação; cada teste grava as próprias amostras com mints sintéticos, sem depender de estado compartilhado nem da ordem.
- **Piso (NFR12.3):** 80% de linhas no backend e no `apps/web`, sem exclusão nova.
- **Spec do scanner (NFR12.4):** o `u1-walking-skeleton/smoke.spec.ts`, que já roda no `verify.sh`, ganha as conferências dos cabeçalhos "24h" e "Tendência", da variação `unknown` no selo neutro e da célula da tendência nunca vazia; as linhas do `verify.sh` não mudam. Os ajustes de fixtures, `fakeApi` e testes que montam linhas são listados no resumo da Unit.
- **Listas fechadas (NFR12.5):** `RouteRegistryTest`, `U7ContractsTest`, os testes de contrato do OpenAPI e a regra ArchUnit da lista pública do `marketdata` rodam antes do push.

## Saúde

- A Unit não acrescenta indicador de saúde: não há job, e as leituras falham por requisição com `503`. A prontidão da API continua a de hoje.

## Recuperação

- **Backup:** a Unit não grava dado; as amostras seguem o backup do banco de hoje.
- **Perda de amostras:** se a coleta parar, as horas sem amostra ficam sem ponto e a variação vira `UNKNOWN(NO_REFERENCE)` ou `UNKNOWN(NO_CURRENT_PRICE)`; nada é preenchido depois.
- **Rollback:** sem migração nesta Unit, voltar a imagem basta. Se a ordem de correção de NFR1.7 trouxer o índice parcial, ele entra por migração aditiva, e o rollback continua voltando só a imagem; o índice fica.

## Assumptions & Open Questions

None.
