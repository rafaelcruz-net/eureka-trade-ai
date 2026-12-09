# Conferência à mão nos navegadores — intent `261206-frontend-redesign`

Conferência nos navegadores (AC5.1.8, AC5.2.3, NFR8.1 a NFR8.4). O que conferir em cada tela está no `code-summary.md` de cada Unit: seção 7 na U1 e seção 9 na U2, na U3 e na U4. As capturas de tela saem de `apps/web/e2e-captures` (roteiro no `README.md` da pasta).

As colunas têm duas origens:

- **Firefox (CI)** e **Safari — WebKit (CI)**: preenchidas a partir do run do workflow manual `captures` no GitHub Actions (arquivo `.github/workflows/captures.yml`, texto pronto em `captures-workflow.yml` nesta pasta). É uma evidência no nível do motor de renderização: o Playwright roda as telas no Firefox e no WebKit (o motor do Safari) em Linux e, em cada motor, confere que o `data-testid` da tela pronta aparece, que a página não rola para o lado em 360 px e que um botão focado pelo teclado mostra o contorno de foco (no scanner e no estado do admin). Uma célula leva `ok` quando o teste do motor passou para a tela e a captura em `screenshots/firefox/` ou `screenshots/webkit/` da Unit foi olhada; senão, o resumo do problema. Não é o Safari do macOS nem um aparelho de verdade.
- **Chrome Android** e **Safari iPhone**: continuam com o fundador, num aparelho de verdade, depois que o app estiver publicado na AWS (mainnet). Até lá ficam em branco.

Em cada célula, `ok` ou um resumo do problema; detalhes em "Observações". Run do `captures` (link e commit): https://github.com/rafaelcruz-net/eureka-trade-ai/actions/runs/48359093598, commit `04b582f` (o `ci` 48339913209 do mesmo commit passou nos sete jobs). As capturas dos dois motores, em 1280 e 360 px, foram olhadas em 09/12/2026 e estão iguais às do Chromium: tela pronta, sem rolagem lateral da página, tabelas largas rolando dentro da própria região. Data da conferência nos aparelhos: ____. Commit conferido nos aparelhos: ____.

As duas falhas do run anterior (48189022439) foram corrigidas antes deste: D-U2-3 (`/scanner` duplicado no Firefox) e D-BT-3 (sessão perdida no WebKit por causa do cookie `Secure` em `http://localhost`), em `test-results.md`.

## U1 — `u1-web-foundation`

| Tela | Firefox (CI) | Safari — WebKit (CI) | Chrome Android | Safari iPhone | Observações |
| --- | --- | --- | --- | --- | --- |
| W1 `/entrar` | ok | ok | | | |
| W2 `/` (painel) | ok | ok | | | |
| W3 `/scanner` | ok | ok | | | também os estados `unknown`, vazio e erro; o contorno de foco do botão "Aplicar filtros" passou nos dois motores |
| Menu em painel lateral (abaixo de 1280 px) | ok | ok | | | captura `W02-painel-menu-360` |

## U2 — `u2-web-paper-screens`

| Tela | Firefox (CI) | Safari — WebKit (CI) | Chrome Android | Safari iPhone | Observações |
| --- | --- | --- | --- | --- | --- |
| W4 `/bots` | ok | ok | | | |
| W5 `/bots/new` | ok | ok | | | |
| W6 `/bots/new/[botId]` | sem captura | sem captura | | | a conta do smoke não tem rascunho e a suíte de capturas só lê; a tela é coberta pelos specs de ponta a ponta no Chromium |
| W7 `/bots/[botId]` | ok | ok | | | |
| W8 `/pnl` | ok | ok | | | |
| W9 `/conta` | ok | ok | | | |
| W10 `/convite` | ok | ok | | | |
| W11 `/convite/[codigo]` | ok | ok | | | capturada com um código inexistente: mostra o estado "Convite não encontrado" |
| W12 `/novo-aceite` | ok | ok | | | |
| W13 `/termos` | ok | ok | | | |
| W14 `/privacidade` | ok | ok | | | |

## U3 — `u3-web-real-screens`

| Tela | Firefox (CI) | Safari — WebKit (CI) | Chrome Android | Safari iPhone | Observações |
| --- | --- | --- | --- | --- | --- |
| W15 `/real` | ok | ok | | | |
| W16 `/real/ativacao` | ok | ok | | | com a carteira do bot ativa, vai para `/real` (BR1.2) |
| W17 `/real/carteira` | ok | ok | | | com a carteira do bot ativa, vai para `/real` (BR3.5) |
| W18 `/real/deposito-saque` | ok | ok | | | |
| W19 `/real/modo` | ok | ok | | | |
| W20 `/real/ordens` | ok | ok | | | tabela em 1280 px e cartões em 360 px |
| `/` (painel) | ok | ok | | | |
| `/scanner` | ok | ok | | | |
| `/bots` | ok | ok | | | |
| `/conta` | ok | ok | | | |

## U4 — `u4-admin`

| Tela | Firefox (CI) | Safari — WebKit (CI) | Chrome Android | Safari iPhone | Observações |
| --- | --- | --- | --- | --- | --- |
| A1 `/` (estado) | ok | ok | | | também o menu em 360 px; o contorno de foco do botão "Atualizar" passou nos dois motores |
| A2 `/convites` | ok | ok | | | |
| A3 `/feedback` | ok | ok | | | |
| A4 `/filtro-padrao` | ok | ok | | | |
| A5 `/metas` | ok | ok | | | |
| A6 `/kill-switch` | ok | ok | | | |
| A7 `/pedidos` | ok | ok | | | |
| A8 `/pedidos/novo` | ok | ok | | | |
| A9 `/pedidos/[id]` | ok | ok | | | |
| A10 `/real` | ok | ok | | | |
| A11 `/real/usuarios/[id]` | ok | ok | | | |
| A12 `/real/divergencias` | ok | ok | | | |
| A13 `/real/kill-switch` | ok | ok | | | |
| A14 `/real/restauracao` | ok | ok | | | |
| A15 `/real/tokens` | ok | ok | | | |
| A16 `/termos` | ok | ok | | | |
| A17 `/privacidade` | ok | ok | | | |
