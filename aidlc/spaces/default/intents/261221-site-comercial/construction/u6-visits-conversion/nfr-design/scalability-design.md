# Desenho de escala: U6 `u6-visits-conversion`

Fontes: `scalability-requirements.md`, `performance-design.md`, `security-design.md`, `contract-summary.md` C10 e `nfr-design-questions.md`.

## CD-1. Volume

O alvo é de 10 visitas por segundo, provado por PD-4. A tabela cresce uma linha por dia. Um teste de integração manda 50 chamadas ao mesmo tempo num dia ainda sem linha e confere o total de 50.

## CD-2. Conexões

O conjunto de 20 conexões não muda. A contagem usa no máximo 5 (SD-5), por um comando curto. Nenhuma tarefa agendada nova entra, e o mínimo de 25 linhas de execução não muda.

## CD-3. Memória do limite

Uma origem cheia guarda 60 instantes. A cerca de 24 bytes por instante, mais a estrutura e o endereço, são menos de 2 KB, o que dá menos de 20 MB para 10.000 origens. Testes conferem os dois tetos; os 20 MB são esta conta.

## CD-4. Mais de um processo

| Peça | Com dois processos |
|---|---|
| Total do dia | certo: o banco soma |
| Limite por IP e teto de gravações | os efetivos dobram; revistos junto com a mudança |
| Métrica | os alertas somam os processos |

## CD-5. Custo

Nenhum recurso novo além de dois alarmes no CloudWatch e da métrica com sete resultados. A estimativa é de US$ 2,30 por mês: sete métricas a US$ 0,30 e dois alarmes a US$ 0,10. Os preços unitários vêm da memória do projeto e o fundador confere a conta, junto com a da U5.
