# Units Generation — Perguntas

O esqueleto deste trabalho, já decidido nas práticas, é a descoberta automática no PAPER: ela vira a primeira Unit. As perguntas abaixo decidem como o resto se divide. A ordem de entrega fica para o Planejamento de Entrega.

## Q1. [Arquitetura] Como dividir o trabalho em Units?

A. Cinco Units por capacidade: (U1) descoberta automática no PAPER, o esqueleto, com o módulo `discovery`, a seleção no `decision`, o ciclo no `bots` e as telas do assistente e do bot; (U2) exclusão de bot com desfazer, 404 auditado, P&L e leituras do bot excluído e encerrar posições PAPER; (U3) descoberta no REAL, com aceite, lista de bloqueio e editar seleção; (U4) encerrar posições e excluir bot REAL; (U5) administração do filtro padrão, metas do beta e alerta de cobertura
B. Três Units maiores: descoberta (PAPER e REAL), exclusão (PAPER e REAL) e administração
C. Seis Units, uma por proto-Unit do backlog (P1 a P6)
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Como as Units são implantadas?

A. Tudo dentro dos executáveis que já existem (API, worker, app web e app admin), sem serviço novo; cada Unit entra no tronco quando fica pronta, e a implantação na mainnet segue o portão de sempre
B. Algum serviço separado para a descoberta
X. Other (please specify)

[Answer]: A

## Q3. [Entrega] Units sem dependência entre si podem ser construídas em paralelo?

A. Sim: o grafo marca quais Units são independentes; o Planejamento de Entrega decide se usa esse paralelismo
B. Não: o grafo deve forçar uma ordem única
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Cinco Units por capacidade: U1 descoberta automática no PAPER (esqueleto); U2 exclusão com desfazer, 404 auditado, P&L e leituras do bot excluído e encerrar posições PAPER; U3 descoberta no REAL com aceite, lista de bloqueio e editar seleção; U4 encerrar posições e excluir bot REAL; U5 administração do filtro padrão, metas do beta e alerta de cobertura (Q1)
- Tudo nos executáveis atuais (API, worker, app web e app admin), sem serviço novo; cada Unit entra no tronco quando pronta e a implantação segue o portão de sempre (Q2)
- O grafo marca as Units independentes; o Planejamento de Entrega decide se usa o paralelismo (Q3)

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
