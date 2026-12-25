# Componentes lógicos: U6 `u6-visits-conversion`

Fontes: `security-design.md`, `performance-design.md`, `scalability-design.md`, `reliability-design.md`, `observability-design.md`, `tech-stack-decisions.md`, `functional-spec.md` e `contract-summary.md` C2, C4, C5 e C10.

## Inventário

| Componente | Onde | O que faz | Desenho |
|---|---|---|---|
| Chamada da contagem | `apps/site`, `features/visits` | uma chamada por abertura | PD-3, RD-1, SD-8 |
| Janelas por origem | `shared.web` | janela deslizante e leitura do IP, comuns às duas rotas | SD-2 |
| Entrada da rota | módulo `sitevisits`, camada web | caminho, limite, corpo, métrica e log | SD-1, OD-1, OD-2 |
| Controlador da contagem | módulo `sitevisits`, camada web | separa robô de visita e responde `204` | SD-4 |
| Regra de robôs | módulo `sitevisits`, domínio | decide pelo cabeçalho | SD-4 |
| Serviço da contagem | módulo `sitevisits`, domínio | vaga, dia UTC e soma | SD-5, PD-1 |
| Totais por dia | `com.memetrade.sitevisits.api` | leitura para a administração | PD-2 |
| Resumo | módulo de administração | períodos, somas e conversão | SD-6, PD-2 |
| CORS da rota | módulo de identidade | só a origem do site | SD-3 |
| Bloco do resumo | `apps/admin`, tela "Lista de espera" | tabela, carregamento e erro | SD-10 |
| Alertas e alarmes | `infra/observability` e `infra/terraform` | duas regras e dois alarmes | OD-3 |
| Cenário de carga | `scripts/load` | mede as duas rotas | PD-4 |

## Fronteiras

- `sitevisits` usa só a parte comum e as interfaces públicas dos outros módulos.
- A administração lê visitas e pedidos por interfaces públicas, nunca pelas tabelas.
- O `waitlist` e o `sitevisits` não se conhecem.

## O que cai junto

| Falha | Alcance |
|---|---|
| Contagem com falha | a visita se perde; página e formulário continuam |
| Enxurrada na contagem | até 5 conexões; as outras rotas mantêm 15 |
| Resumo com falha | só o bloco; a lista continua |
| Banco fora do ar | toda a API, como hoje |

## Recursos compartilhados

| Recurso | Uso novo |
|---|---|
| Conexões do banco da API (20) | no máximo 5 |
| Memória da API | menos de 20 MB para o limite |
| Linhas de execução das tarefas | nenhuma |
