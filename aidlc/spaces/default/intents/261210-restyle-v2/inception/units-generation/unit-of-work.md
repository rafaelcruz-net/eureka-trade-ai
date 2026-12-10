# Units de trabalho — Reestilização v2

Base: `inception/domain-design/components.md` e `decisions.md` (ADR-001 a ADR-004), `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md`, `units-generation-questions.md` (Q1 a Q4, plano aprovado) e a fatia do esqueleto deste intent em `team.md` (Walking Skeleton).

Todas as Units são do tipo `ui` e ficam embutidas nos apps de hoje; nenhuma cria serviço, rota, contrato ou implantação nova (Q3). A ordem de entrega fica para o planejamento de entrega.

## Units

| Unit ID | Diretório | Nome | Tipo | Implantação | Tamanho | Componentes |
|---|---|---|---|---|---|---|
| U1 | `u1-theme-base` | Base do tema e fatia de ponta a ponta (web) | `ui` | embutida no `apps/web` | L | ThemeTokens, ThemeRuntime, UiKit, WebShell (cópias do web); WebPaperScreens só em W1 a W3 |
| U2 | `u2-paper-screens` | Telas do PAPER | `ui` | embutida no `apps/web` | M | WebPaperScreens (W4 a W14) |
| U3 | `u3-real-screens` | Telas do REAL | `ui` | embutida no `apps/web` | M | WebRealScreens (W15, W16, W18 a W20) |
| U4 | `u4-admin` | `apps/admin` completo | `ui` | embutida no `apps/admin` | L | ThemeTokens, ThemeRuntime, UiKit (cópias do admin), AdminShell, AdminScreens (A1 a A17) |
| U5 | `u5-canvas-charts` | Gráficos do canvas | `ui` | embutida no `apps/web` | S | CanvasCharts |

## U1 — `u1-theme-base`

- **Descrição:** a fatia do esqueleto afirmada em `team.md`. Põe a base do tema no `apps/web` e passa entrar, painel e scanner ao visual do canvas: navegador → web → API → banco, com o adaptador de mercado simulado.
- **Responsabilidades:**
  - as duas paletas no `theme.css` do web, com o leitor de contraste lendo as duas;
  - o `ThemeRuntime` (script com o nonce, leitura e gravação da escolha, teste de guarda e exceção da `react/no-danger` só para o script);
  - o botão "Tema escuro" na moldura e nas telas sem sessão;
  - a Plus Jakarta Sans (com o mock de `next/font` no `jest.setup.ts` e o `theme.test.ts`);
  - o selo de seis variantes e o kit no estilo do canvas;
  - a moldura (menu de 232 px, topo, painel abaixo de 1280 px, aviso de computador);
  - as telas W1, W2 e W3 com os estados no guia de estilo;
  - o spec novo, só de leitura, de primeira pintura e CSP, que o fundador acrescenta ao `verify.sh`.
- **Histórias:** US1.1 a US1.7.
- **Fronteiras:** não toca no `apps/admin`. Não muda texto, `data-testid` nem a estrutura que os specs leem.
- **Notas:** concentra os riscos R-01 (contraste) e R-02 (CSP e piscar). O primeiro run do `captures` nos dois temas depende do fundador subir o `timeout-minutes` para 180.

## U2 — `u2-paper-screens`

- **Descrição:** passa ao visual novo as telas do PAPER do convidado: bots (W4 a W7), resultado (W8), conta (W9), convite (W10, W11), novo aceite (W12), termos e privacidade (W13, W14).
- **Responsabilidades:** cada tela pela prancheta ou pelo guia de estilo, nos dois temas; os estados do bot nas variantes do selo, com `data-status` e `data-deleted` sem mudança; os blocos Simulado e Real separados no resultado; nada rolando para o lado em 360 px.
- **Histórias:** US2.1, US2.2, US2.3.
- **Fronteiras:** usa o tema, o kit e a moldura da U1; não toca nas pastas do REAL.

## U3 — `u3-real-screens`

- **Descrição:** passa ao visual novo as telas do REAL do convidado: visão geral (W15), ativação (W16), depósito e saque (W18), modo (W19) e ordens (W20). A rota W17 continua só redirecionando.
- **Responsabilidades:** cada tela pela prancheta nos dois temas, com o selo REAL. Os valores continuam só pelo `money.ts`, em SOL. O saque continua disponível com o kill switch acionado ou o REAL desligado.
- **Histórias:** US3.1.
- **Fronteiras:** só as pastas `features/real/` e `app/real/`, com as regras do ESLint delas (sem `localStorage`). Não usa nada da U2.

## U4 — `u4-admin`

- **Descrição:** leva ao `apps/admin` o mesmo tema, o kit e o script da U1, com a marca grafite, e passa ao visual novo a entrada, o acesso restrito e as telas A1 a A17.
- **Responsabilidades:**
  - a cópia do `theme.css` com a cor grafite e o teste de paridade com o web;
  - a cópia do `ThemeRuntime`, com o layout do admin passando a ler o `x-nonce` e o teste de guarda;
  - a cópia do kit e do selo;
  - o `AdminShell` com o botão "Tema escuro";
  - as telas, com as abas do REAL e o `data-state` do estado do sistema como elemento próprio;
  - a saída do CSS antigo do admin.
- **Histórias:** US4.1, US4.2, US4.3.
- **Fronteiras:** não muda a CSP do admin além do que precisa para o script com o nonce; o `'unsafe-inline'` de hoje vai para as pendências do fundador. Não toca no `apps/web`.

## U5 — `u5-canvas-charts`

- **Descrição:** o gráfico do P&L no painel e a tendência no scanner, só onde a API de hoje entrega a série.
- **Responsabilidades:** conferir no desenho funcional quais séries a API já entrega; desenhar só esses gráficos, com o `unknown` como `unknown` e sem estilo inline; listar os demais para um intent futuro.
- **Histórias:** US5.1.
- **Fronteiras:** sem rota nem contrato novo. Se nenhum gráfico tiver série, a Unit termina só com a lista.

## Assumptions & Open Questions

None.
