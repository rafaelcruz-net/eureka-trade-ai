# Desenho de infraestrutura — U1 `u1-base-comum` — Perguntas

Base: `construction/u1-base-comum/nfr-requirements/`, `nfr-design/` e `team.md` (Way of Working e Deployment) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Assumptions & Open Questions

None.

## Sem perguntas

A U1 não cria recurso AWS, não muda imagem, composição, CSP nem workflow, e não implanta nada (`team.md`, Deployment) [scope]. Os dois passos do fundador já estão decididos: subir o limite do `captures.yml` para 180 e acrescentar a linha do spec da fatia no `verify.sh` (`team.md`, pendências da CI do intent `261213-canvas-fidelity`). O texto pronto dos dois está em `cicd-pipeline.md`. Nenhuma escolha fica em aberto.
