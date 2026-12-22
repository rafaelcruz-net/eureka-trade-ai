# Componentes lógicos: U1 `u1-site-skeleton`

Fontes: `security-design.md`, `performance-design.md`, `reliability-design.md`, `observability-design.md`, `tech-stack-decisions.md`, `contract-summary.md` C1, C5, C8 e C9 e `functional-spec.md`.

## Inventário

| Componente | Onde | O que faz | Desenho |
|---|---|---|---|
| Página do site | `apps/site`, saída estática | topo, chamada, formulário e tema | PD-4, SD-10, SD-11, RD-1 |
| Passo de build da CSP | `apps/site/scripts` | gera e confere o `csp.json`; confere os pesos | SD-8, PD-5 |
| Servidor local da página | `apps/site/scripts`, dentro do serviço `site` | serve o build com os cabeçalhos | SD-9 |
| Entrada da rota | módulo `waitlist`, camada web | caminho, trava, limite, tamanho e contagem | SD-1, SD-2, OD-1 |
| Controlador do pedido | módulo `waitlist`, camada web | confere o corpo e devolve o recibo | SD-4, SD-6 |
| Serviço do pedido | módulo `waitlist`, domínio | normaliza, decide o prazo e grava | PD-1, RD-3, SD-7 |
| Interfaces da lista e dos totais | `com.memetrade.waitlist.api` | leitura e apagamento para a U3 e a U6 | RD-5 |
| Limpeza | módulo `waitlist`, infraestrutura | apaga os vencidos e declara o prazo | PD-3, RD-4 |
| Leitura do total do dia | módulo `waitlist`, infraestrutura | atualiza a métrica | OD-2 |
| CORS da rota | módulo de identidade, ao lado das políticas de hoje | aceita só a origem do site | SD-3 |
| Linha de retenção | módulo de privacidade | linha 23, marcada "próxima versão" | SD-7 |
| Alertas | `infra/observability` | quatro regras e o teste delas | OD-5 |
| Cenário de carga | `scripts/load` e `scripts/load-test.sh` | mede a rota | PD-6 |
| Semeador de carga | módulo `waitlist`, só no perfil de carga | cria os 100.000 pedidos | PD-6 |
| Serviço `site` | `docker-compose.yml` | sobe a página no ambiente local e na CI | SD-15 |
| Interfaces comuns | `shared.web` | origem da chamada e descarga dos limites | SD-2 |
| Spec da fatia | `apps/web/e2e/site-waitlist` | prova a página e o pedido no navegador | SD-12, SD-13 |

## Fronteiras

- O domínio do `waitlist` não depende da web nem do banco. Uma regra do ArchUnit cobre o módulo novo.
- O `waitlist` não lê tabela de outro módulo, e nenhum módulo lê as dele. A privacidade só conhece o nome da limpeza.
- O site e a API só se falam pelo contrato C1.

## O que cai junto

| Falha | Alcance |
|---|---|
| Página fora do ar | só o site; o app e a API continuam |
| Rota do pedido com falha | o formulário mostra a falha; o resto da API continua |
| Abuso da rota | contido pelo limite; a trava desliga só ela |
| Limpeza parada | alerta em 3 horas; a lista já esconde os vencidos |
| Banco fora do ar | toda a API, como hoje |

## Recursos compartilhados

| Recurso | Uso novo |
|---|---|
| Conexões do banco da API (20) | uma por pedido, por pouco tempo |
| Linhas de execução das tarefas | duas a mais: 23 para 25 |
| Memória da API | menos de 10 MB para o limite |
| Tabela de travas do ShedLock | uma linha |
