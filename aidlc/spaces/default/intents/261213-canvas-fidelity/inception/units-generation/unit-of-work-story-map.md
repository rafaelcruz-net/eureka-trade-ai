# Mapa de histórias por Unit — Fidelidade ao canvas

Respostas Q1 a Q3 com A e resumo confirmado em 2026-12-14 [Q1].

Base: `inception/user-stories/stories.md` (19 histórias) e `unit-of-work.md` desta pasta [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1]: a pergunta de divisão de `units-generation-questions.md`, nesta pasta.

## Mapa

| História | Unit ID | Directory | Requisitos |
|---|---|---|---|
| US1.1 | U1 | u1-base-comum | FR3, NFR13 |
| US1.2 | U1 | u1-base-comum | FR4.1 a FR4.5 |
| US1.3 | U1 | u1-base-comum | FR5, NFR1 |
| US1.4 | U1 | u1-base-comum | FR6.1 a FR6.4 |
| US1.5 | U1 | u1-base-comum | NFR1.2, NFR3, NFR4 |
| US1.6 | U1; U2; U3; U4; U5 | u1-base-comum; u2-scanner-painel; u3-resto-paper; u4-real-web; u5-admin | FR1, FR2, NFR1.1, NFR2 |
| US2.1 | U2 | u2-scanner-painel | FR7, FR8 |
| US2.2 | U2 | u2-scanner-painel | FR9 |
| US2.3 | U2 | u2-scanner-painel | FR10 |
| US2.4 | U2 | u2-scanner-painel | FR11 |
| US2.5 | U2 | u2-scanner-painel | NFR5, NFR7 |
| US3.1 | U3 | u3-resto-paper | FR12, FR13, FR14 |
| US3.2 | U3 | u3-resto-paper | FR15 |
| US3.3 | U3 | u3-resto-paper | FR16, FR17, FR18 |
| US4.1 | U4 | u4-real-web | FR19, FR4.4 |
| US5.1 | U5 | u5-admin | FR20, FR21 |
| US5.2 | U5 | u5-admin | FR22 |
| US5.3 | U5 | u5-admin | FR22 |
| US5.4 | U5 | u5-admin | FR23 |

## Histórias que cruzam Units

- **US1.6** (fechar cada parte com a régua e as provas comuns): cada Unit fecha a sua parte com a comparação lado a lado das pranchetas dela, o run do `captures` nos dois temas, a contagem dos casos do `verify.sh` contra a referência do commit de partida e a lista dos ajustes de teste no resumo da Unit. A U1 cria a régua; as outras a aplicam.
- **US2.2 e US3.1:** o botão da U2 abre o assistente que já existe; a U3 muda o layout do assistente e mantém o mesmo link de entrada.

## Ordem dentro de cada Unit

- **U1:** tema e fontes → kit (`PageHeading`, `NavItem`) → catálogos e varredura → moldura do web e do admin → entrada → "desconhecido" no scanner → spec da fatia → capturas.
- **U2:** `TokenSearch` e consulta → parser, `ScannerQuery` e contrato → tipos do web → tela do scanner com a busca e "Mais filtros" → detalhe com o botão → painel → captura do detalhe → cenário de carga e texto do `load-test.yml`.
- **U3:** lista de bots → assistente → detalhe do bot → P&L → conta, convite e novo aceite → termos e privacidade.
- **U4:** visão geral → ativação → depósito e saque → modo → ordens.
- **U5:** entrada → Estado → Feedback → Pedidos e Pedido → Tokens bloqueados → Kill switch REAL e Divergências com as abas → termos públicos.

## Conferência da cobertura

As 19 histórias têm pelo menos uma Unit, e cada uma das 5 Units tem pelo menos uma história. A US1.6 é a única que nomeia mais de uma Unit; no `traceability.json`, que aceita um só alvo por história, ela aponta para a U1, que cria a régua, e as outras quatro Units a aplicam como está na linha acima.

## Assumptions & Open Questions

None.
