# Instruções dos testes de desempenho — Fidelidade ao canvas

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- O `performance-requirements.md` de cada Unit. Os arquivos `scalability-requirements.md` e `reliability-requirements.md` da U2.
- O `code-summary.md` da U2: o texto pronto do `load-test.yml` e do `ci.yml`.
- `inception/requirements-analysis/requirements.md` (NFR4, NFR5, NFR6, NFR7).
- `team.md`: "Desempenho", "Portão de carga da busca de token", "Capturas nos dois temas" e "Fidelidade ao canvas e publicação". `project.md`: Testing Posture (GC e heap no relatório) e Walking Skeleton (2026-12-14).

## Portão de carga da busca de token

A busca muda a rota da lista do scanner, que é uma leitura pesada do servidor. Por isso **a publicação** só sai com um run verde do cenário `charts`, ampliado com a busca, no mesmo SHA (`team.md`; inception NFR5 e NFR7). As outras Units não acionam o portão:
- U1, U4 e U5 são só de visual nos apps web;
- U3 copia o `selectionKind` do agregado já carregado, sem consulta nova (Q19).

| Meta | Valor | Onde é conferida |
|---|---|---|
| p95 da lista sem busca, com busca, com o prefixo `CH`, com o prefixo `PR` e da leitura do painel (`limit=4`) | ≤ 1 s cada | portões do `scripts/load/charts.mjs` (U2-NFR5.3) |
| Memória de pico de `api` e `worker` | < 900 MB | portão de memória do `charts.mjs` (U2-NFR5.4) |
| Universo medido | ≥ 5 100 tokens, ≥ 100 com `CH` e ≥ 5 000 com `PR`; abaixo disso, a medida é inválida | sonda do universo antes da medida |
| Pausas do GC e heap usado | registrados, sem portão | relatório do run (`project.md`) |
| Pessoas ao mesmo tempo | 20 | acima disso, uma medida nova de capacidade (U2-NFR5.8; fora deste intent) |

### Pré-requisitos (do fundador)

1. Pôr a opção `charts` no `.github/workflows/load-test.yml`, com o limite de 180 minutos. O texto pronto está em `construction/u2-scanner-painel/code-generation/code-summary.md`, "Texto pronto para o fundador", seção 1. Hoje o arquivo não tem a opção.
2. Pôr no job `frontend` do `ci.yml` o passo `node --test 'scripts/load/*.test.mjs'` (mesmo resumo, seção 2). Hoje nenhum job o roda.

### Como rodar

Os testes puros do cenário, sem servidor e sem rede, em menos de 1 s:

```
node --test 'scripts/load/*.test.mjs'
```

O run do portão, com o `main` no SHA final do intent:

```
gh workflow run load-test.yml --ref main -f scenario=charts
```

O run esperado leva de 100 a 140 minutos (sementes das séries, 60 s de aquecimento e 10 minutos de carga) e gasta minutos do Actions da cota do fundador. Esse mesmo run serve também ao intent `261211-canvas-charts`, que retoma depois sobre o SHA final deste.

## Metas de carga da página e do teclado

| Meta | Como conferir |
|---|---|
| Fontes de cada app ≤ 107 520 bytes em WOFF2 (U1-NFR13.1) | `font-guard.test.ts` dos dois apps |
| A fonte nova não bloqueia a primeira pintura nem pede rede fora do site (U1-NFR13.2) | `layout.test.tsx`; spec da fatia sem violação de CSP |
| Tema escolhido na primeira pintura, sem piscar (U1-NFR12.1) | specs `theme-first-paint` e `canvas-fidelity-slice` |
| Uma leitura da lista por envio da busca; nenhuma por tecla (U2-NFR6.2) | teste Jest que conta `listTokens` |
| Nenhuma tela lê ou grava a mais do que no commit de partida (NFR13.2 e NFR13.3 das U3, U4 e U5) | testes Jest com a API simulada contando as chamadas |
| Limite de 60 leituras por minuto do grupo `scanner` sem mudança (U2-NFR6.1) | `ScannerRateLimitFilterTest` sem mudança |

## Capturas nos dois temas: tempo do run

| Meta | Como conferir |
|---|---|
| Um só run do `captures` com todas as telas dos dois apps, nos dois temas, em 1280 px e 360 px, nos três motores, dentro de 180 minutos (U1-NFR4.2; inception NFR4) | duração do run do workflow `captures` |
| Nenhuma página rola para o lado em 360 px no tema escuro (NFR11.1 de cada Unit) | as fotos de 360 px do mesmo run |

O `timeout-minutes` do `captures.yml` já está em 180 desde o commit `9c55737`. Pela decisão do fundador de 2026-12-14 (`project.md`), o run acontece uma vez só, no fim do intent, depois da U5:

```
gh workflow run captures --ref main
```

Se o run passar de 180 minutos, o tempo medido volta ao fundador, que decide como dividir o run.

## Assumptions & Open Questions

None.
