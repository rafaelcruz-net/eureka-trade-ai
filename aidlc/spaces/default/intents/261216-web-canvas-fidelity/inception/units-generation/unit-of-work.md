# Units de trabalho

Entradas: `inception/domain-design/components.md`, `inception/domain-design/decisions.md`, `inception/requirements-analysis/requirements.md` e `inception/user-stories/stories.md`, mais as respostas de `units-generation-questions.md`. Uma Unit por parte do escopo (Q1); todas do tipo `ui` (Q3).

| Unit ID | Directory | Parte | Kind | Complexidade | Implantação |
|---|---|---|---|---|---|
| U1 | u1-base | B1 | ui | L | embutida no `apps/web` (e as linhas de paridade no `apps/admin`) |
| U2 | u2-painel-scanner | B2 | ui | L | embutida no `apps/web` e no `apps/api` (leitura da última ordem) |
| U3 | u3-resto-paper | B3 | ui | XL | embutida no `apps/web` e no `apps/api` (comparação do P&L) |
| U4 | u4-real | B4 | ui | M | embutida no `apps/web` |

## U1 u1-base

- **Descrição**: a base visual do app e a fatia fina de ponta a ponta do intent.
- **Componentes**: WebTheme, WebUiKit, WebShell, WebPublicScreens (entrada) e CapturesSuite (filtro de telas).
- **Responsabilidades**: tirar do `globals.css` as regras de base que mudam o visual; levar ao tema as sombras, os raios, a escala tipográfica, a cor de link e as medidas do canvas, com as linhas de paridade no tema do admin; ajustar o kit, com variantes só do app; acrescentar a Plus Jakarta Sans 500 (copiada no admin, sem carregar); moldura WebNav e WebTop com o selo por tela; entrada da prancheta Entrar com a frase informativa; o guia Estilo conferido; o filtro de telas na suíte do `captures` e o texto pronto do campo `screens` do `captures.yml`; os casos novos no spec `canvas-fidelity-slice`; a contagem de casos no commit de partida.
- **Fronteira**: não muda a API; não muda o visual do admin.
- **Notas**: é a primeira Unit; prova a fatia com o `ci` verde, o run completo do `captures` (app e admin) e a comparação aprovada pelo fundador. Tirar as regras de base alcança todas as telas, por isso o run da U1 é completo.

## U2 u2-painel-scanner

- **Descrição**: o painel e o scanner no visual do canvas, com a última ordem de cada bot.
- **Componentes**: WebDashboard, WebScanner, BotsModule, LedgerModule e RealExecutionModule.
- **Responsabilidades**: painel (Main e PainelEscuro) e scanner (Scanner e ScannerEscuro), nos dois temas, com estados de carregando, vazio e erro; o topo do scanner sem "Sair" e "Enviar feedback"; o campo da última ordem na lista de bots, por modo, preenchido pelo `ledger` e pela execução REAL, no contrato `openapi-guest.yaml`, com os tipos do app gerados, os testes de contrato, o isolamento por conta e o cenário de carga do painel.
- **Fronteira**: a busca e as regras do scanner não mudam; os modos nunca se misturam.
- **Notas**: fecha com o `captures` só das telas da parte.

## U3 u3-resto-paper

- **Descrição**: as demais telas do PAPER e as telas sem login no visual do canvas, com a comparação com o período anterior no P&L.
- **Componentes**: WebBots, WebPnl, WebAccount, WebPublicScreens (convite, novo aceite, termos, privacidade, página não encontrada) e PnlModule.
- **Responsabilidades**: lista de bots, novo bot, detalhe do bot com os diálogos no padrão de WebRealModo, P&L, conta, convite, novo aceite, termos e privacidade e a página não encontrada, nos dois temas; o total do período anterior no módulo `pnl`, a partir dos retratos horários, só PAPER, em Hoje e 7 dias, com `unknown` nunca zero e testes de resultado conhecido antes do código; o parâmetro novo na rota do P&L, no contrato, com os tipos do app, os testes de contrato e o isolamento por conta.
- **Fronteira**: sem tabela nova nem mudança de retenção.
- **Notas**: fecha com o `captures` só das telas da parte.

## U4 u4-real

- **Descrição**: as telas do REAL no visual do canvas e o fechamento do intent.
- **Componentes**: WebReal e CapturesSuite (run final).
- **Responsabilidades**: carteira do bot, ativação, depósito e saque (com "Sacar" na cor principal, desvio registrado), modo e ordens, nos dois temas; o saque continua disponível nos mesmos casos de hoje; o run completo final do `captures` (app e admin) e a comparação final.
- **Fronteira**: não muda a API nem o TxSigner.
- **Notas**: fecha com o `captures` das telas do REAL e com o run completo.
