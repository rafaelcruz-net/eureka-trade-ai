# Conferência à mão nos navegadores — intent `261206-frontend-redesign`

Conferência nos navegadores (AC5.1.8, AC5.2.3, NFR8.1 a NFR8.4). O que conferir em cada tela está no `code-summary.md` de cada Unit: seção 7 na U1 e seção 9 na U2, na U3 e na U4. As capturas de tela saem de `apps/web/e2e-captures` (roteiro no `README.md` da pasta).

As colunas têm duas origens:

- **Firefox (CI)** e **Safari — WebKit (CI)**: preenchidas a partir do run do workflow manual `captures` no GitHub Actions (arquivo `.github/workflows/captures.yml`, texto pronto em `captures-workflow.yml` nesta pasta). É uma evidência no nível do motor de renderização: o Playwright roda as telas no Firefox e no WebKit (o motor do Safari) em Linux e, em cada motor, confere que o `data-testid` da tela pronta aparece, que a página não rola para o lado em 360 px e que um botão focado pelo teclado mostra o contorno de foco (no scanner e no estado do admin). Uma célula leva `ok` quando o teste do motor passou para a tela e a captura em `screenshots/firefox/` ou `screenshots/webkit/` da Unit foi olhada; senão, o resumo do problema. Não é o Safari do macOS nem um aparelho de verdade.
- **Chrome Android** e **Safari iPhone**: continuam com o fundador, num aparelho de verdade, depois que o app estiver publicado na AWS (mainnet). Até lá ficam em branco.

Em cada célula, `ok` ou um resumo do problema; detalhes em "Observações". Run do `captures` (link e commit): ____. Data da conferência nos aparelhos: ____. Commit conferido nos aparelhos: ____.

## U1 — `u1-web-foundation`

| Tela | Firefox (CI) | Safari — WebKit (CI) | Chrome Android | Safari iPhone | Observações |
| --- | --- | --- | --- | --- | --- |
| W1 `/entrar` | | | | | |
| W2 `/` (painel) | | | | | |
| W3 `/scanner` | | | | | |
| Menu em painel lateral (abaixo de 1280 px) | | | | | |

## U2 — `u2-web-paper-screens`

| Tela | Firefox (CI) | Safari — WebKit (CI) | Chrome Android | Safari iPhone | Observações |
| --- | --- | --- | --- | --- | --- |
| W4 `/bots` | | | | | |
| W5 `/bots/new` | | | | | |
| W6 `/bots/new/[botId]` | | | | | |
| W7 `/bots/[botId]` | | | | | |
| W8 `/pnl` | | | | | |
| W9 `/conta` | | | | | |
| W10 `/convite` | | | | | |
| W11 `/convite/[codigo]` | | | | | |
| W12 `/novo-aceite` | | | | | |
| W13 `/termos` | | | | | |
| W14 `/privacidade` | | | | | |

## U3 — `u3-web-real-screens`

| Tela | Firefox (CI) | Safari — WebKit (CI) | Chrome Android | Safari iPhone | Observações |
| --- | --- | --- | --- | --- | --- |
| W15 `/real` | | | | | |
| W16 `/real/ativacao` | | | | | |
| W17 `/real/carteira` | | | | | |
| W18 `/real/deposito-saque` | | | | | |
| W19 `/real/modo` | | | | | |
| W20 `/real/ordens` | | | | | |
| `/` (painel) | | | | | |
| `/scanner` | | | | | |
| `/bots` | | | | | |
| `/conta` | | | | | |

## U4 — `u4-admin`

| Tela | Firefox (CI) | Safari — WebKit (CI) | Chrome Android | Safari iPhone | Observações |
| --- | --- | --- | --- | --- | --- |
| A1 `/` (estado) | | | | | |
| A2 `/convites` | | | | | |
| A3 `/feedback` | | | | | |
| A4 `/filtro-padrao` | | | | | |
| A5 `/metas` | | | | | |
| A6 `/kill-switch` | | | | | |
| A7 `/pedidos` | | | | | |
| A8 `/pedidos/novo` | | | | | |
| A9 `/pedidos/[id]` | | | | | |
| A10 `/real` | | | | | |
| A11 `/real/usuarios/[id]` | | | | | |
| A12 `/real/divergencias` | | | | | |
| A13 `/real/kill-switch` | | | | | |
| A14 `/real/restauracao` | | | | | |
| A15 `/real/tokens` | | | | | |
| A16 `/termos` | | | | | |
| A17 `/privacidade` | | | | | |
