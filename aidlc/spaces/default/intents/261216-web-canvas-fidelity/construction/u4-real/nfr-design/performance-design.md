# Desenho de desempenho da U4 (u4-real)

Entradas:
- `construction/u4-real/nfr-requirements/performance-requirements.md` (NFR4.6, NFR4.7, NFR8.28);
- `construction/u4-real/functional-design/functional-spec.md` e `frontend-components.md`;
- as respostas de `nfr-design-questions.md`.

A U4 não muda rota, consulta, cache nem job. O desempenho do servidor fica como está, e o desenho trata só do que o app pede e de como as telas se adaptam à largura.

## Lista fechada de leituras por tela (NFR8.28)

A tabela foi escrita a partir do código de hoje (`RealArea.tsx`, `ActivationScreen.tsx`, `DepositWithdrawScreen.tsx`, `OverviewScreen.tsx`, `OrdersScreen.tsx`, `ConditionalsTab.tsx`), uma linha por tela e por estado.

| Tela e estado | Leituras ao abrir, em ordem | Condição de cada leitura |
|---|---|---|
| `RealArea` sem `withdrawal` (`/real`, `/real/modo`, `/real/ordens`) | `release`; depois `wallet` | `wallet` só depois que `release` termina sem erro (`release.load.kind === 'ready'`), em qualquer estado da liberação |
| `/real`, carteira lida | mais `pnl` | `pnl` só com a carteira lida (o `PnlPart` é filho da `RealArea`) |
| `/real/modo`, carteira lida | nenhuma além da `RealArea` | — |
| `/real/ordens`, carteira lida, aba "Ordens" | mais `orders` (20 por página) | uma vez ao montar a lista |
| `/real/ordens`, aba "Condicionais" aberta | mais a lista das condicionais | só quando a aba é aberta (a aba existe sempre; nada é lido com ela fechada) |
| `/real/ativacao`, liberação não `ACTIVE` | `release` | `wallet` não é lida |
| `/real/ativacao`, liberação `ACTIVE` | `release`; depois `wallet` | `wallet` só com `release` `ACTIVE`; 404 leva ao passo dos termos ou ao consentimento, e a carteira lida leva a `/real` |
| `/real/ativacao`, passo dos termos | mais o documento legal atual (`getCurrentLegalDocuments`) | só no passo dos termos; o consentimento não lê o documento |
| `/real/deposito-saque` (`RealArea` com `withdrawal`) | `wallet` e, em paralelo, a sonda `getRealRelease()` pela API quieta | a sonda roda a cada montagem da tela e só decide o aviso de termos pendentes; a `RealArea` não lê a liberação (`release` fica `null` no contexto) |

Leituras por ação, sem mudança:
- teto: `PATCH`, ou `challenges` (`RAISE_CAP`) e `PATCH`;
- modo: `challenges` (`RAISE_MODE`) só ao subir, e `PUT mode`;
- ativação: o aceite dos termos, `challenges` (`ACTIVATE`) e a ativação;
- saque: o pedido e o acompanhamento por `withdrawal(id)` até o estado final;
- venda total: `withdrawals()` antes, a liquidação e o acompanhamento por `withdrawals()` e `pnl()`;
- ordens: "Carregar mais" com o cursor;
- condicionais: o cancelamento;
- exportação: as rotas de exportação.

Os testes Jest de cada tela conferem as leituras ao abrir nos estados da tabela, com a API simulada: quais chamadas foram feitas e, onde a ordem importa, a ordem. Duas asserções de ordem são explícitas:
- no saque, a `RealArea` nunca lê a liberação, e a única leitura da liberação é a sonda pela API quieta;
- fora do saque, a carteira só é lida depois da liberação.

Uma leitura nova ao abrir faz o teste falhar. A troca de visual não acrescenta leitura nenhuma.

## Larguras (NFR4.6, NFR4.7)

- Os cartões ficam em grade `auto-fit`, como as pranchetas, e se empilham abaixo de 768 px.
- O total do saldo tem 32 px abaixo de 768 px e 44 px acima.
- Os blocos do saque continuam na grade `auto-fit` de hoje (`grid-cols-[repeat(auto-fit,minmax(min(100%,8.5rem),1fr))]`). Com dois blocos, a grade dá duas colunas na largura das pranchetas, como WebRealSaque, e uma coluna em 360 px. Duas colunas fixas não cabem em 360 px: sobram cerca de 110 px de texto por bloco, e o valor em Mono 15 px com 9 casas ("0,000000000 SOL") ocupa cerca de 130 px e quebraria no meio do número. Só o padding (12 px) e o rótulo (12 px) da prancheta mudam.
- Nenhum valor em SOL quebra no meio do número: o valor fica com `whitespace-nowrap` dentro do bloco, e a grade dá a largura. O teste Jest de classes confere isso, e o run do `captures` em 360 px mostra.
- A tabela das ordens tem largura mínima e rola na própria região (`TableScroll`). Abaixo de 768 px aparecem os cartões.
- Os grids usam `minmax(0, 1fr)`, como na correção da U3, para nenhum filho forçar a largura da página.

## Assumptions & Open Questions

None.
