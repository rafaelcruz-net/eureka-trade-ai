# Desenho não funcional — U2 `u2-scanner-painel` — Perguntas

Base: `construction/u2-scanner-painel/nfr-requirements/` (Q1, Q2 e Q4 com A; Q3 com B, decisão do fundador), `construction/u2-scanner-painel/functional-design/` (`functional-spec.md`, `rules.md`, `entities.md`; Q4 e Q7 decididas pelo fundador), `inception/contract-design/contract-summary.md` (C1, C2, C6) e o código de hoje (`ScannerScreen.tsx`, `lib/api/client.ts`, `route-registry.yml`) [desc] [scope].

Quase todos os requisitos da U2 já têm controle definido. A leitura do código mostrou dois pontos que os requisitos não fixam e que mudam o desenho da tela do scanner. Nenhum dos dois é de dinheiro, segurança de fundos ou questão jurídica; por isso a resposta recomendada já está preenchida, e o fundador pode trocá-la no portão.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Assumptions & Open Questions

- As duas perguntas abaixo têm a resposta recomendada preenchida (A); o desenho dos demais arquivos desta pasta segue essa resposta.

## Q1. [Confiabilidade] O que a tela do scanner faz depois de um 429 na lista?

Contexto conferido no código: o NFR6.4 diz que um 429 na lista "respeita o `Retry-After`, como hoje". Hoje, porém, a `ScannerScreen` trata o 429 como erro genérico (`kind: 'error'`) e a releitura silenciosa de 15 s (`setInterval` com `refreshMs = 15_000`) continua rodando, então a tela pode pedir de novo antes do prazo do `Retry-After`. O cliente (`client.ts`) nunca repete um 429 sozinho; o problema é só o relógio da tela.

A. A tela guarda o fim do prazo (`Retry-After`, ou 60 s quando o cabeçalho falta) e a releitura silenciosa pula as voltas até lá; "Tentar de novo", "Aplicar" e "Próxima página" continuam disponíveis, porque são ações da pessoa (uma leitura por clique). O texto de erro é o de hoje; nenhum texto novo (recomendada).
B. Além de A, desabilitar "Tentar de novo" e "Aplicar" até o fim do prazo, com um texto novo de espera.
C. Manter como hoje (a releitura de 15 s pode repetir antes do prazo).
X. Other (please specify)

[Answer]: A

## Q2. [Desempenho] A releitura silenciosa de 15 s da lista leva a busca?

Contexto conferido no código: a `ScannerScreen` relê a primeira página a cada 15 s, em silêncio, com o mesmo `query`. O cenário `charts` modela exatamente essa releitura ("a lista é lida a cada 15 s, a sua releitura"), e a mistura do NFR5.5 põe a busca em metade dessas leituras. A BR2.2 diz "uma leitura da lista por envio; digitar não lê nada" e não fala da releitura.

A. A releitura silenciosa continua e leva o termo do estado da tela, como leva os filtros; ela não é "busca enquanto se digita" nem repetição de falha. Assim a lista com busca continua atualizando, e a carga medida no `charts` é a carga real (recomendada).
B. A releitura silenciosa para enquanto há busca ativa (a lista com busca fica parada até a pessoa enviar de novo).
X. Other (please specify)

[Answer]: A
