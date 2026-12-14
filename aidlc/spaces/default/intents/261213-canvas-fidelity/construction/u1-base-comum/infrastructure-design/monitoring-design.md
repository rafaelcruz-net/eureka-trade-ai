# Monitoramento — U1 `u1-base-comum`

Base: `construction/u1-base-comum/nfr-requirements/` e `nfr-design/`, `team.md` (Deployment) e as regras de hoje em `infra/observability/` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Decisão

A U1 não cria métrica, log, alarme nem painel [scope]. Ela não tem código de servidor, rota nem job, e o navegador não manda telemetria (os apps não têm coleta de métricas no cliente). As regras de `infra/observability/` e o CloudWatch não mudam.

## Sinais que já cobrem a U1

| Sinal | Onde | O que mostra |
|---|---|---|
| Run do `ci` do commit | GitHub Actions | lint, tipos, Jest com o piso, `verify.sh` com o spec da fatia: o sinal que fecha o ponto de controle |
| Coleta de violações de CSP no spec da fatia | `apps/web/e2e/canvas-fidelity-slice/` | qualquer violação de CSP no web, nos dois temas |
| Duração do run do `captures` | GitHub Actions | tempo do run nos dois temas com o admin, contra o limite de 180 minutos (NFR4.2) |
| Saúde dos contêineres `web` e `admin` | verificação de saúde de hoje no `verify.sh` | o app sobe e responde com a fonte nova |

Depois da publicação, fora deste intent, as telas continuam cobertas pelos sinais de disponibilidade dos apps que a implantação já tem.

## Assumptions & Open Questions

None.
