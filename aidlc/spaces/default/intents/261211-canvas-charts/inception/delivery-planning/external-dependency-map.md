# Dependências externas — Gráficos do canvas

Base: `bolt-plan.md`, `team-practices.md` (Way of Working, Testing Posture e Deployment) e `inception/contract-design/contract-summary.md`.

Neste arquivo, um Bolt é uma passada de construção sobre uma parte do trabalho que termina em algo que roda. O intent não depende de outro time, de API de terceiros nova nem de recurso AWS novo. As dependências de fora do trabalho do agente são ações do fundador e a cota do GitHub Actions.

## Itens que podem segurar um Bolt

| Item | Dono | Prazo esperado | Bolt que espera | Se atrasar |
|---|---|---|---|---|
| Linha do spec novo da fatia no `verify.sh` | fundador | minutos, com o texto pronto no fim do B1 | B1 (ponto de controle) | O ponto de controle do B1 fica aberto, e o B2 não começa |
| Texto do cenário de carga no `load-test.yml` e run do `load-test` | fundador | um run manual por Bolt, depois do ponto de controle | publicação (fora deste intent) | Não segura os Bolts; segura só a publicação na AWS |
| `timeout-minutes` do `captures.yml` de 90 para 180 e run do `captures` nos dois temas | fundador | um run de 1,5 a 2 h no fim do B3 | B3 (revisão visual) | O ponto de controle do B3 fica aberto até a revisão visual |
| Minutos do GitHub Actions (`ci`, `security`, `load-test`, `captures`) | fundador (cota do plano) | contínuo | todos | A frequência é revista com dados de consumo (`team.md`) |
| Erro 429 do Maven Central na CI | fornecedor | eventual | qualquer ponto de controle | Repete só o job que falhou e registra o defeito; o código não muda (`project.md`) |

## Fornecedores

A coleta de mercado continua no orçamento de hoje da CoinGecko, sem chamada nova (NFR6), então não há dependência nova de fornecedor.

## Assumptions & Open Questions

None.
