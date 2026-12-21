# Design de segurança da U3 (u3-resto-paper)

Entradas:
- `construction/u3-resto-paper/nfr-requirements/security-requirements.md` e `performance-requirements.md`;
- `construction/u3-resto-paper/functional-design/functional-spec.md`;
- `inception/contract-design/contract-summary.md` (C2);
- as regras do projeto em `aidlc/spaces/default/memory/`;
- as respostas de `nfr-design-questions.md`.

## Tenant e pessoa (NFR8.21, NFR8.27)

- As rotas da U3 leem o tenant e a pessoa do contexto de autenticação (`auth.current()`), como hoje:
  - `GET /api/v1/pnl`;
  - `/api/v1/pnl/by-mode`;
  - `/api/v1/ledger`;
  - `/api/v1/account`.

  As consultas novas (`pointsAt`, `firstSnapshotAt`, `paperExecutionCount`) filtram por `tenant_id` e pela pessoa.
- As rotas de P&L e do ledger leem os parâmetros por `QueryParameters`. Um parâmetro fora da lista fechada, inclusive `userId` ou `tenantId`, responde 400 `VALIDATION_FAILED`.
- `createdAt` é a coluna `app_user.created_at` da própria pessoa, já lida pela rota da conta. A anonimização e a exclusão de conta não mudam.
- Testes de integração com duas contas: a comparação, a contagem, os lançamentos e a data de criação da conta B nunca aparecem para a conta A.

## Janela anterior (NFR8.22)

- `PnlWindows` ganha a leitura de `previousFrom` e `previousTo`, validada antes de qualquer consulta. O instante atual entra por parâmetro (`PnlWindows.readPrevious(QueryParameters, Instant now)`), e o controlador o passa do `Clock` injetável que a rota já usa. Cada caso inválido responde 400 `VALIDATION_FAILED` com o `reason` próprio, no formato `ProblemDetail` de hoje:
  - só um dos dois parâmetros: `PREVIOUS_WINDOW_INCOMPLETE`;
  - janela invertida ou vazia: `PREVIOUS_WINDOW_INVERTED`;
  - fim no futuro: `PREVIOUS_WINDOW_FUTURE`;
  - mais de 7 dias: `PREVIOUS_WINDOW_TOO_LONG`;
  - início há mais de 31 dias: `PREVIOUS_WINDOW_OUT_OF_RETENTION`.
- No limite da retenção vale a ordem das regras: um `previousFrom` anterior a agora − 31 dias responde 400 `PREVIOUS_WINDOW_OUT_OF_RETENTION`. Uma janela dentro dos 31 dias cuja ponta não tem retrato, por purga ou por falta do job, vem `UNKNOWN` com `MISSING_SNAPSHOT`. Uma janela que começa antes do primeiro retrato da conta vem `UNKNOWN` com `BEFORE_HISTORY`. Os três casos têm cenários de resultado conhecido, com o relógio fixo.
- A lista fechada da rota ganha os dois nomes. `U7ContractsTest` e `RouteRegistryTest` mudam junto.

## Fronteiras e modos (NFR8.24, NFR8.26)

- A comparação fica dentro do `pnl`, que lê a própria tabela `pnl_snapshot`. A contagem fica no `ledger` (`LedgerReadModel`). O símbolo vem do `marketdata` por `MarketDataQuery`, numa dependência `ledger` → `marketdata` que já existe. As regras ArchUnit de hoje barram qualquer leitura de tabela de outro módulo.
- `PnlPeriodComparison`, `PnlSnapshotTotal` e a união de `paperOrders` entram nas listas `PAPER_DOMAIN` e `PAPER_DTOS` do `NeverSumModesArchitectureTest`, por decisão do fundador (Q14 do desenho funcional). Nenhum tipo junta PAPER e REAL.
- A tela de P&L lê só o bloco PAPER de `by-mode` e não mostra o bloco REAL.

## Contrato (NFR8.23)

- `openapi-guest.yaml` recebe as mudanças, todas aditivas:
  - `previousFrom` e `previousTo` opcionais em `getPnl`;
  - `comparison` opcional em `PnlReport`, com `PnlPeriodComparison` e a união `PnlSnapshotTotal` (`KNOWN` com `amount` em texto decimal, ou `UNKNOWN` com `reason`), com `additionalProperties: false`;
  - `paperOrders` opcional no bloco PAPER;
  - `tokenSymbol` opcional em `LedgerEntry`;
  - `createdAt` obrigatório em `Account`.
- `GuestOpenApiContractTest` ganha as asserções dos esquemas novos. Os tipos do app vêm do `gen:api`, e o `check:api` confere.

## Falha e registro (NFR8.25)

- Leitura com falha ou tempo-limite: o `GuardedRead` desfaz só o savepoint, e o resultado vira `UNKNOWN`, nunca zero.
- Os contadores são `pnl_period_comparison_unknown{reason}`, `pnl_paper_orders_unknown` e `ledger_token_symbol_unknown`.
- O log é WARN, com o `correlationId` e o código. Nada de SQL, token, cabeçalho `Authorization` nem endereço de carteira no log.
- Nenhum `catch` vazio.

## Interface e admin (NFR1.2, NFR2.1, NFR6.1, NFR3.2, NFR10.2)

- O diálogo do canvas fica em `src/components/ui/canvas-dialog.tsx`, só do web, e entra na lista fechada do `parity.test.ts` do admin. Ele usa o Dialog do Radix que o kit já tem e recebe o nonce da requisição para o `<style>` do trava-rolagem, como os diálogos de hoje.
- A sombra é a variável nova `--shadow-dialog` do `theme.css`, com a mesma linha no tema do admin, sem nenhum uso no admin.
- Um teste Jest confere que o diálogo não gera o atributo `style`, e o ESLint barra `style` em todo `src/**`.
- Os cartões de opção e o controle segmentado envolvem `input` nativos, focáveis e com rótulo. O contraste é conferido nas duas paletas, e cada tela tem um h1.
- O catálogo recebe todos os textos novos (`messages.ts` das features e o catálogo principal), na varredura de termos proibidos.
- Os textos dos documentos legais, do aceite e do aviso de risco vêm da API como hoje e não mudam. O registro do aceite (`acceptedTermsVersion` e a caixa do risco) não muda.

## Casos apagados (NFR5.2)

- O resumo da Unit lista cada caso apagado pela Q12, com a contagem do `verify.sh` antes e depois.
- O resumo também aponta os testes que continuam cobrindo os riscos obrigatórios:
  - o novo aceite com as rotas da exceção;
  - as regras de exclusão do bot;
  - o isolamento entre contas;
  - REAL e PAPER sem soma.

## Assumptions & Open Questions

None.
