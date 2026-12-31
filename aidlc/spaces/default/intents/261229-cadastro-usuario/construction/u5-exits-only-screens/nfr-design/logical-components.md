# Componentes lógicos: U5 `u5-exits-only-screens`

Fontes: `security-design.md`, `performance-design.md`, `tech-stack-decisions.md`, `security-requirements.md`, `performance-requirements.md`, `functional-spec.md`, `frontend-components.md` e `contract-summary.md` C2 e C4.

## Inventário

| Componente | Onde (`apps/web/src`) | O que muda | Desenho |
|---|---|---|---|
| Situação | `features/standing`, `features/auth` | nova; a sessão a guarda | SD-1 |
| Tratamento da recusa | `lib/api` | segundo tratamento, ao lado do novo aceite | SD-2 |
| `StandingSwitch` | `features/standing` e cada página | nova | SD-3 |
| Página do cadastro | `app/cadastro`, `features/registration` | nova; formulário ganha o modo de quem já tem conta | SD-4 |
| Moldura de só saídas | `components/shell`, `features/standing` | menu, topo e faixa | SD-5, PD-2 |
| Telas 11, 19, 20, 21 e 22 | `features/bots`, `features/real`, `features/account` | novas, sobre peças extraídas | SD-5, PD-5 |
| Venda para assinar | `features/real` | procura periódica | SD-5, PD-3 |
| Canal ao vivo | `features/live`, `features/dashboard` | não abre no modo só saídas; para nos dois códigos | SD-2 |
| Novo aceite | `features/reacceptance` | espera a releitura | SD-1 |
| Páginas sem cache | `middleware.ts` | mais uma | SD-4 |
| Capturas | `e2e-captures` | telas novas na lista | NFR11.6 |
| Spec | `e2e/registration-pending` | novo | NFR11.3 |

## Fronteiras

- `features/standing` não conhece bot, ordem nem saque; as telas é que a consultam.
- As telas de saída não usam a leitura dos dados da conta, a liberação do REAL nem o canal ao vivo.
- Os valores do REAL continuam formatados só por `features/real/money.ts`.

## O que cai junto

| Falha | Alcance |
|---|---|
| Leitura da situação | aviso no topo; as telas de hoje e o saque seguem |
| Carteira do bot | carteira some do topo; saque e ordens continuam no menu |
| Procura de vendas | o aviso não aparece; "Ver ordens" e "Vender tudo e sacar" seguem |
| Envio do cadastro | o formulário fica como estava |

## Onde cada requisito é atendido

| Requisito | Desenho |
|---|---|
| NFR2.1 | SD-4 |
| NFR3.1 | SD-4 |
| NFR3.2 | SD-4 |
| NFR3.3 | SD-4 isPrivatePage |
| NFR4.1 | SD-4 texto neutro |
| NFR4.2 | SD-1, PD-2 |
| NFR4.3 | SD-6 |
| NFR4.4 | SD-3 |
| NFR5.1 | SD-5 menu e lista |
| NFR5.2 | SD-1, SD-5 |
| NFR5.3 | SD-5 |
| NFR5.4 | SD-5 escolha da venda |
| NFR5.5 | SD-2, SD-3 |
| NFR5.6 | SD-5, SD-6 |
| NFR6.1 | SD-4 |
| NFR6.2 | SD-4 |
| NFR7.1 | SD-1, PD-1 |
| NFR7.2 | PD-1 |
| NFR7.3 | PD-2 |
| NFR7.4 | PD-3 |
| NFR7.5 | PD-4 |
| NFR7.6 | PD-5 |
| NFR8.1 | SD-1 |
| NFR9.1 | SD-7 |
| NFR9.2 | SD-7 formulário de hoje |
| NFR9.3 | SD-7 |
| NFR9.4 | SD-7 cores do tema |
| NFR9.5 | SD-7 TableScroll |
| NFR9.6 | SD-7 |
| NFR11.1 | ordem do plano de código |
| NFR11.2 | Jest de hoje |
| NFR11.3 | spec novo, specs de hoje sem mudança |
| NFR11.4 | ajudante de CPF e example.test |
| NFR11.5 | carteira e conta novas por execução |
| NFR11.6 | lista de capturas |

Esta parte só tem telas. Por isso não existem `scalability-requirements.md`, `reliability-requirements.md` nem `observability-requirements.md`: o servidor que ela usa foi desenhado na U4.
