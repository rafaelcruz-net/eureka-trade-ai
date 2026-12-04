# NFR Requirements U3 (u3-real-discovery) — Perguntas

Contexto conferido no código:

- **Cenários de carga.** O cenário `real` (`scripts/load/real.mjs`) roda 21 carteiras com 3 bots REAL cada no validador local. O cenário `u5` mede o ciclo da descoberta do PAPER com os limites `DISCOVERY_LIMITS` da U1: no máximo 1,2 vez o p95 comparado, pelo menos 500 ciclos por grupo.
- **Lista de bloqueio.** Fica na tabela da migração `0018-real-risk.sql`. A interface atual a devolve inteira. Hoje ela é mantida à mão pelo administrador.
- **Implantação.** A U3 toca o REAL, então implantar na mainnet exige um run verde do `load-test` do mesmo SHA (`team.md`, Desempenho).
- **Auditoria.** Na U2, as recusas de domínio usam `publishOncePerHour`, no máximo uma por hora para a mesma pessoa, bot e motivo.

## Q1. [Desempenho] Como provamos que o ciclo de um bot REAL em descoberta não fica mais lento (NFR4)?

A. No cenário `real`, um dos 3 bots de cada carteira passa a estar em descoberta, e o cenário semeia uma lista de bloqueio de 50 mints, parte deles passando no filtro. Os limites atuais do cenário continuam valendo. O p95 do ciclo REAL em descoberta fica em no máximo 1,2 vez o do ciclo REAL com regra própria, como na U1. Na implantação, o run verde do `load-test` `real` do mesmo SHA é exigido.
B. Sem carga nova: só os testes de integração do ciclo e o cenário `u5` do PAPER.
X. Other (please specify)

[Answer]: A

## Q2. [Escalabilidade] Até que tamanho da lista de bloqueio a leitura do ciclo precisa caber no prazo de 1 s?

A. Até 1.000 mints. Um teste de integração com 1.000 mints bloqueados e a semente de candidatos do cenário confere o plano da consulta e registra o tempo, sem portão de tempo. Acima disso, a leitura continua correta, mas o caso é tratado como capacidade a rever.
B. Sem limite definido.
X. Other (please specify)

[Answer]: A

## Q3. [Observabilidade] O que a U3 publica e alerta?

A. As métricas da descoberta da U1 (tokens selecionados por ciclo e ciclos com zero tokens) ganham a etiqueta do modo, PAPER ou REAL. Entram três contadores novos:
- ciclos com `BLOCKLIST_UNAVAILABLE`;
- aceites gravados por origem;
- recusas por falta do aceite.

Nenhum alerta novo na U3. O alerta de 24 horas sem token, da U5, passa a cobrir também o bot REAL em descoberta.
B. Além disso, um alerta quando houver ciclos com `BLOCKLIST_UNAVAILABLE` por mais de 10 minutos seguidos.
X. Other (please specify)

[Answer]: A

## Q4. [Segurança] Como evitamos que recusas repetidas por falta do aceite encham a auditoria?

A. A recusa `REAL_DISCOVERY_ACCEPTANCE_MISSING` usa o mesmo limite da U2: no máximo uma por hora para a mesma pessoa, bot e rota. As demais só contam na métrica. O aceite gravado é sempre auditado, sem limite.
B. Gravar toda recusa, sem limite.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
