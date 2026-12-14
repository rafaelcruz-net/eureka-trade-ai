# Especificação de infraestrutura — U1 `u1-base-comum`

Base: `construction/u1-base-comum/nfr-requirements/` e `nfr-design/` (`logical-components.md`), `team.md` (Deployment: "Fidelidade ao canvas e publicação") e os arquivos de hoje (`docker-compose.yml`, os Dockerfiles dos apps, `infra/terraform/`) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Resumo

A U1 não cria nem muda infraestrutura [scope]. Este intent `mvp` não implanta nada, e a publicação na AWS espera o fim do intent e segue o fluxo do `team.md` (Deployment).

| Área | Na U1 |
|---|---|
| Recurso AWS | nenhum; nenhuma linha em `infra/terraform/` |
| Imagens | as mesmas imagens dos dois apps web; o Dockerfile não muda; o build não acessa a rede por causa das fontes |
| Composição local | o `docker-compose.yml` e o ambiente do `verify.sh` não mudam |
| Fontes | servidas pelo próprio app, a partir de `src/app/fonts/` (arquivo WOFF2 da JetBrains Mono 500 a mais), pelo `next/font/local`; a CSP `font-src 'self'` não muda |
| CSP | os middlewares dos dois apps não mudam (web estrita; admin com `style-src 'self' 'unsafe-inline'`) |
| Rede, banco, filas, cache, CDN, DNS | nada muda |
| Ambientes | local (Docker Compose) e CI; a mainnet não recebe a U1 neste intent |

## Recursos e tamanho

A U1 acrescenta cerca de 22 KB de fonte por app à imagem e ao que o navegador baixa. O orçamento total é de 107 520 bytes de fontes por app (NFR13.1). CPU e memória das tarefas não mudam.

## Rollback

Não há implantação neste intent. No ambiente local e na CI, voltar a U1 é reverter o commit, sem migração nem dado a desfazer.

## Assumptions & Open Questions

None.
