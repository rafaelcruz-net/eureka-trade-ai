# Plano de Bolts — Reestilização v2

Base: `delivery-planning-questions.md` (Q1 a Q5), `inception/units-generation/unit-of-work.md`, `unit-of-work-dependency.md` e `unit-of-work-story-map.md`, `inception/user-stories/stories.md`, `inception/requirements-analysis/requirements.md`, `inception/refined-mockups/mockups.md`, `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` e `inception/practices-discovery/team-practices.md` (Way of Working, Walking Skeleton, Deployment).

Um **Bolt** é uma passada de construção sobre uma parte do trabalho, que termina em algo que roda e que o fundador aprova. Aqui cada Bolt é uma Unit (Q2), e os Bolts rodam um de cada vez (Q3).

Práticas que valem para todos os Bolts (`team-practices.md`):
- os commits vão direto em `main`, sem branch nem worktree por Bolt, e os pontos de controle usam só um commit com a CI verde;
- a verificação de cada ponto de controle é `bash scripts/verify-checkpoint.sh`, que roda o `verify.sh` local e, se a máquina não aguentar, aceita o run verde do `ci` do mesmo commit;
- o intent não implanta nada.

## Ordem

| # | Bolt | Unit | Esqueleto | Histórias |
|---|---|---|---|---|
| 1 | Base do tema e fatia | U1 `u1-theme-base` | sim | US1.1 a US1.7 |
| 2 | Telas do PAPER | U2 `u2-paper-screens` | não | US2.1 a US2.3 |
| 3 | Telas do REAL | U3 `u3-real-screens` | não | US3.1 |
| 4 | `apps/admin` | U4 `u4-admin` | não | US4.1 a US4.3 |
| 5 | Gráficos do canvas | U5 `u5-canvas-charts` | não | US5.1 |

A ordem respeita o grafo: U2 a U5 dependem só da U1, e a U1 vem primeiro. A ordem entre U2, U3, U4 e U5 é uma escolha de valor (`risk-and-sequencing-rationale.md`).

## Bolt 1 — Base do tema e fatia (U1, esqueleto)

O **esqueleto** é a menor fatia que funciona de ponta a ponta, construída primeiro para provar que as peças se conectam antes do resto.

- **O que prova:** navegador → web (as duas paletas, o script do tema com o nonce, o botão "Tema escuro", as fontes, o selo, o kit e a moldura) → API → banco, com o adaptador de mercado simulado, nas telas entrar, painel e scanner.
- **Pronto quando:**
  - o teste de contraste passa nas duas paletas, inclusive os seis selos;
  - os testes do `ThemeRuntime` passam (claro por padrão, valor inválido ou bloqueado cai no claro, a troca guarda a escolha, o nonce, e o teste de guarda da `react/no-danger`);
  - W1, W2 e W3 seguem o canvas nos dois temas, com os estados no guia de estilo;
  - o Jest do web fica com 80% ou mais;
  - todos os specs do `verify.sh` seguem verdes sem mudança;
  - o spec novo de primeira pintura e CSP passa;
  - nada rola para o lado em 360 px;
  - a CI está verde no commit;
  - o fundador aprovou as capturas do web nos dois temas.
- **Hipótese:** as cores do canvas passam no contraste nas duas paletas, e o script com o nonce aplica o escuro na primeira pintura sem violar a CSP nem piscar. Se uma das duas falhar, o ajuste fica no tema ou no script, antes de qualquer outra tela mudar.
- **Demonstração:** abrir o painel, clicar em "Tema escuro", recarregar e ver o escuro desde o primeiro instante; o console do navegador sem violação de CSP; as capturas de entrar, painel e scanner nos dois temas.
- **Pré-requisitos:** o fundador acrescenta o spec novo ao `verify.sh` e sobe o `timeout-minutes` do `captures.yml` para 180 (`external-dependency-map.md`).

## Bolt 2 — Telas do PAPER (U2)

- **Pronto quando:**
  - W4 a W14 seguem o canvas ou o guia de estilo nos dois temas;
  - os estados do bot usam o selo, com `data-status` e `data-deleted` sem mudança;
  - os blocos Simulado e Real ficam separados, sem total;
  - os specs seguem verdes sem mudança e nada rola para o lado em 360 px;
  - a CI está verde e o fundador aprovou as capturas.
- **Hipótese:** a base da U1 cobre as telas dos convidados sem componente novo; o que faltar vira ajuste no kit.
- **Demonstração:** o caminho do convidado (convite, entrar, painel, scanner, novo bot, bot, resultado) nos dois temas.

## Bolt 3 — Telas do REAL (U3)

- **Pronto quando:**
  - W15, W16 e W18 a W20 seguem o canvas nos dois temas, com o selo REAL;
  - os valores seguem só pelo `money.ts`, em SOL;
  - o saque continua disponível com o kill switch acionado;
  - W17 continua redirecionando;
  - os specs do REAL seguem verdes sem mudança;
  - a CI está verde e o fundador aprovou as capturas.
- **Hipótese:** o violeta do REAL e as regras das pastas do REAL convivem com o kit sem exceção nova.
- **Demonstração:** a carteira do bot, o depósito e saque e as ordens nos dois temas.

## Bolt 4 — `apps/admin` (U4)

- **Pronto quando:**
  - o tema, o script e o kit estão copiados com a cor grafite;
  - os testes de paridade com o web passam;
  - o layout do admin lê o `x-nonce` e o script aplica o escuro na primeira pintura;
  - a entrada, o acesso restrito e A1 a A17 seguem o canvas nos dois temas;
  - o CSS antigo do admin saiu;
  - os testes do admin seguem verdes e o Jest fica com 80% ou mais;
  - a CI está verde e o fundador aprovou as capturas do admin.
- **Hipótese:** as cópias do web funcionam no admin só com a troca da cor de marca.
- **Demonstração:** o estado do sistema, os convites e o kill switch REAL nos dois temas.

## Bolt 5 — Gráficos do canvas (U5, desejável)

- **Pronto quando:**
  - o desenho funcional listou quais séries a API de hoje entrega;
  - os gráficos com série aparecem nos dois temas, com o `unknown` como `unknown` e sem estilo inline;
  - os demais estão na lista de um intent futuro;
  - os specs seguem verdes e a CI está verde.
- **Hipótese:** pelo menos um dos dois gráficos tem a série que precisa na API de hoje; se nenhum tiver, o Bolt termina só com a lista.
- **Demonstração:** o painel e o scanner com os gráficos que entraram.

## Assumptions & Open Questions

None.
