# Requisitos de segurança da U3 (u3-resto-paper)

Entradas:
- `construction/u3-resto-paper/functional-design/functional-spec.md`, `rules.md` e `frontend-components.md`;
- `inception/requirements-analysis/requirements.md` (NFR1, NFR2, NFR3, NFR5, NFR6, NFR8, NFR10);
- `inception/contract-design/contract-summary.md` (C2);
- as regras do projeto em `aidlc/spaces/default/memory/`;
- as respostas de `nfr-requirements-questions.md`.

| ID | Requisito | Como se confere |
|---|---|---|
| NFR8.21 | O tenant e a pessoa vêm do contexto de autenticação na comparação, na contagem de ordens, no símbolo do ledger e na data de criação da conta; nenhum parâmetro da requisição escolhe a conta; nas rotas de leitura com lista fechada de parâmetros (`GET /api/v1/pnl`, `/api/v1/pnl/by-mode` e `/api/v1/ledger`, que usam `QueryParameters`), um `userId` ou `tenantId` na consulta é recusado com 400 `VALIDATION_FAILED`, como qualquer parâmetro fora da lista | testes de integração com duas contas: a comparação, a contagem, o ledger e a conta de outra pessoa nunca aparecem |
| NFR8.22 | A janela anterior é validada antes de qualquer leitura do banco: só um dos dois parâmetros, janela invertida, futura, maior que 7 dias ou fora dos 31 dias de retratos responde 400 `VALIDATION_FAILED` em `ProblemDetail`, sem valor de P&L; a lista fechada de parâmetros aceitos de `GET /api/v1/pnl` ganha `previousFrom` e `previousTo`, e as listas antigas que a rota alcança (`U7ContractsTest`, `RouteRegistryTest`) mudam junto | testes da rota com cada caso inválido; testes de lista fechada |
| NFR8.23 | As mudanças de contrato são aditivas no `openapi-guest.yaml`: os parâmetros novos são opcionais, `comparison`, `paperOrders` e `tokenSymbol` são opcionais e `createdAt` entra na conta; os tipos do app são gerados de novo, nunca escritos à mão | `GuestOpenApiContractTest` e `check:api` |
| NFR8.24 | `PnlPeriodComparison`, `PnlSnapshotTotal` e a contagem `paperOrders` entram nas listas PAPER do `NeverSumModesArchitectureTest`, por decisão do fundador (Q14 do desenho funcional); nenhum código soma PAPER e REAL, em rota, tela ou teste; a tela de P&L fica só PAPER | `NeverSumModesArchitectureTest` e testes da tela |
| NFR8.25 | Retrato ausente ou `unknown`, símbolo desconhecido ou leitura com falha viram `UNKNOWN` ("desconhecido"), nunca zero; a falha vai para o log com o `correlationId`, sem segredo, token de sessão nem endereço de carteira | testes de resultado conhecido e da rota em falha; varredura de log de hoje |
| NFR8.26 | Os módulos leem só pelas interfaces públicas: a contagem pelo `LedgerReadModel`, o símbolo pela interface do módulo de dados de mercado e os retratos dentro do próprio `pnl`; nenhum módulo lê tabela de outro | regras ArchUnit dos módulos `pnl` e `ledger` |
| NFR8.27 | A data de criação da conta só aparece para a própria pessoa e não muda a anonimização nem a exclusão de conta (o campo já existe e é tratado por elas) | teste da rota da conta e testes de anonimização de hoje |
| NFR1.2 | A CSP estrita do `apps/web` não muda; nada usa estilo inline; cores e sombras só do tema, inclusive a sombra nova do diálogo | ESLint (`react/forbid-dom-props` e `react/forbid-component-props`); teste Jest do diálogo do canvas, que confere que nenhum elemento renderizado tem o atributo `style`; o spec `canvas-fidelity-slice` não muda |
| NFR2.1 | O visual do `apps/admin` não muda: o diálogo do canvas é um arquivo só do web, na lista fechada do `parity.test.ts`; a variável nova da sombra entra com a mesma linha no tema do admin, sem nenhum uso nele, e nenhuma variável que o admin usa muda de valor | `parity.test.ts` e `theme.test.ts` |
| NFR6.1 | A lista fechada de arquivos do kit que existem só no web, no `parity.test.ts` do admin, ganha os arquivos novos da U3, por decisão registrada (Q9 do intent) | `parity.test.ts` |
| NFR3.2 | Contraste de 4,5:1 no texto e 3:1 no anel de foco nas duas paletas; um h1 por tela; os cartões de opção e o controle segmentado usam controles nativos focáveis pelo teclado; cor nunca é o único sinal (ganho e perda levam o sinal no texto) | teste de contraste e testes das telas |
| NFR10.2 | Todo texto novo vem do catálogo e passa pela varredura de termos proibidos; o texto dos termos, da privacidade e do aviso de risco e o registro do aceite não mudam (só o visual) | `prohibited-terms.test.ts`; specs do convite, do novo aceite e dos documentos legais |
| NFR5.2 | Os casos apagados por decisão do fundador (Q12 do desenho funcional) são listados caso a caso no resumo da Unit, com a contagem do `verify.sh` antes e depois; os testes obrigatórios por risco continuam verdes, entre eles o novo aceite (as rotas da exceção respondem sem ele e as demais com 403), as regras de exclusão do bot e o isolamento entre contas | resumo da Unit; testes de hoje |

## Ameaças consideradas

- Vazar a comparação, a contagem, o ledger ou a data de criação de outra conta: evitado por NFR8.21 e NFR8.26.
- Usar a janela anterior para ler retratos fora do prazo de retenção ou forçar leituras longas: evitado por NFR8.22.
- Somar PAPER e REAL na tela de P&L: evitado por NFR8.24.
- Mostrar zero quando falta retrato e induzir o convidado a erro: evitado por NFR8.25.
- Mudar o aceite jurídico ao refazer o convite e o novo aceite: evitado por NFR10.2.
- Mudar o admin ao criar a variante do diálogo: evitado por NFR2.1 e NFR6.1.

## Assumptions & Open Questions

None.
