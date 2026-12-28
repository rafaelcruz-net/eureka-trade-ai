# Portões de qualidade: intent `261221-site-comercial`

Fontes: `build-and-test-summary.md`, `test-results.md`, os `code-summary.md` das seis partes, `team.md` e `project.md`.

## Em todo commit

A CI roda depois do push, porque os commits entram direto em `main`. Um portão vermelho se corrige no commit seguinte, antes de qualquer outra mudança.

| Portão | Critério | Onde | No `af86ab7` |
|---|---|---|---|
| Lint, formatação e tipos | nenhum erro | `frontend`, `admin`, `site`, `backend`, `txsigner` | verde |
| Testes | nenhuma falha | todos os jobs do `ci` | verde |
| Cobertura | 80% de linhas em cada app e serviço | `backend`, `frontend`, `admin`, `site`, `txsigner` | de 92,86% a 94,9%; TxSigner aprovado no limite |
| CSP e peso do site | nenhum script sem hash, nada de terceiro, peso dentro do limite | `site`, no build | verde |
| Contrato | contrato e tipos gerados iguais | `contract`, `admin` | verde |
| Regras de alerta | arquivos válidos | `backend` | verde, com `site-visits-alerts` |
| Testes da publicação do site | nenhuma falha | `frontend` | verde |
| Ponta a ponta | 131 casos, nenhum perdido | `smoke` e `e2e` | verde |
| Acessibilidade do site | nenhuma violação, nos dois temas | `smoke`, no Chromium | verde |
| Segredos | nenhum achado | `security` | verde |
| Análise de código e dependências | nenhum achado Crítico ou Alto | `security` | verde |

Um commit só serve como ponto de controle ou publicação com `ci` e `security` verdes. Nenhum piso pode baixar para um run passar.

## Antes de publicar

Publicar está fora deste intent. Cada item é um "sim" ou um "não".

| Portão | Situação |
|---|---|
| `ci` e `security` verdes no SHA publicado | verdes no `af86ab7`. Se o SHA for outro, conferir de novo |
| Carga `waitlist` verde no mesmo SHA, para a API | verde no `95a1da2`. Repetir no SHA publicado, porque o `main` já está no `af86ab7` |
| Carga `charts` verde no mesmo SHA, porque a API leva a busca de token de outro intent | pendente |
| Comparação visual aprovada pelo fundador | aprovada em 2026-12-25 |
| Política v5 aprovada pelo advogado | aprovada; vale desde 2026-12-22 |
| API com as rotas novas na mainnet | pendente |
| Trava do pedido de convite ligada, em implantação separada | pendente |
| Terraform do site aplicado e Environment `mainnet` criado | pendente |
| Aprovação do fundador no `site-publish` | na hora da publicação |
| Smoke do site verde depois da publicação | na hora da publicação |

Se o smoke falhar, a publicação não terminou: volta-se à saída do build do SHA anterior, como em `docs/runbooks/site-publication.md`.

## Depois de publicar

Quatro metas só têm prova em produção:

| Meta | Prova |
|---|---|
| U5-NFR1.5 e U5-NFR1.6: cabeçalhos e respostas do CloudFront | `scripts/site/smoke.mjs` contra o endereço real |
| U1-NFR8.1 e U6-NFR8.1: 99,5% das chamadas sem erro 5xx | 30 dias de uso |
