# Desenho de escala: U1 `u1-site-skeleton`

Fontes: `scalability-requirements.md`, `performance-design.md`, `tech-stack-decisions.md` e `nfr-design-questions.md`.

## CD-1. Volume

O alvo é de 100.000 pedidos guardados, muito acima das dezenas por dia do beta. A prova está em dois lugares: o teste de integração confere, com 10.000 linhas, que a gravação, a lista e a limpeza usam os índices de PD-2; o cenário de carga começa com 100.000 pedidos e mede o tempo. Não há partição de tabela.

## CD-2. Conexões

A rota usa o conjunto de 20 conexões da API, sem reserva própria. Cada pedido segura uma conexão por uma transação de dois comandos, com tempo máximo de 2 s. A validação acontece antes de pegar a conexão.

## CD-3. Memória do limite

Cada origem guarda até 5 instantes. Com o endereço e a estrutura, são menos de 1 KB, o que dá menos de 10 MB para 10.000 origens. O teste confere o teto de origens; os 10 MB são esta conta, e o heap usado aparece no relatório de carga.

## CD-4. Tarefas agendadas

A API tem hoje uma linha de execução por tarefa agendada, com mínimo de 23 conferido na partida. A Unit acrescenta duas tarefas (limpeza e leitura do total do dia), e o mínimo passa a 25. O valor muda em todos os lugares que o definem: configuração da API, conferência de partida, composição local e a variável que o Terraform já tem. Os testes que comparam esses valores mudam junto. O número de conexões não muda: as duas tarefas são curtas e usam uma conexão cada.

## CD-5. Mais de um processo

| Peça | Com dois processos |
|---|---|
| Limite por IP | o efetivo dobra; revisto junto com a mudança |
| Limpeza | um por vez, pela trava compartilhada no banco |
| Total do dia | os dois mostram o mesmo valor; o alerta usa o maior |
| Unicidade do e-mail | garantida pelo banco |

## CD-6. Custo

Nenhum recurso novo na AWS. A API parte na mainnet sem variável nova (SD-3), com a trava desligada. A única mudança em `infra/terraform` é o valor de CD-4, sem `plan` contra a conta real nem `apply`. A conferência de NFR11.1 passa a ser: a diferença do commit não cria, remove nem redimensiona recurso.
