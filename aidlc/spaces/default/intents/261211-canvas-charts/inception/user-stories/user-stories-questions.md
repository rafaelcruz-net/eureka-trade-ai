# Histórias de usuário — Gráficos do canvas — Plano e perguntas

Base: `inception/requirements-analysis/requirements.md`, `ideation/scope-definition/intent-backlog.md` (B1, B2, B3) e `ideation/rough-mockups/wireframes.md`.

## Plano

- **Pessoas:** duas pessoas.
  - O convidado do beta usa o painel e o scanner do `apps/web`.
  - O fundador usa o mesmo app e, além disso, opera os jobs, as métricas e o cenário de carga.
- **Formato:** "Como [pessoa], quero [objetivo], para [benefício]", com critérios Given/When/Then e IDs `US{grupo}.{n}` e `AC{grupo}.{n}.{m}`. As histórias seguem o INVEST.
- **Prioridade:** MoSCoW. Os três gráficos são Must [scope Q1].
- **Rastreio:** cada FR e NFR de `requirements.md` aponta para uma história ou tem o motivo de ficar para outra etapa.

## Q1. Como as histórias se dividem?

A. Por item do backlog: grupo 1 é o P&L (B1), grupo 2 o scanner (B2), grupo 3 o detalhe (B3) e grupo 4 a operação do fundador (jobs, métricas e carga); a ordem B1, B2, B3 continua valendo (recomendada: cada grupo vira uma parte entregável)
B. Por pessoa: um grupo para o convidado e outro para o fundador
C. Por camada: servidor primeiro, interface depois
X. Other (please specify)

[Answer]: A

## Q2. As regras do servidor viram histórias próprias ou critérios das histórias de tela?

O retrato horário, o fechamento da hora, a referência das 24 h e a direção da tendência são regras que o convidado não vê como tela, mas que decidem o que ele vê.

A. Critérios de aceite das histórias de tela, com os casos de FR1 a FR3 escritos em Given/When/Then, e as rotinas de fundo (jobs e limpezas) numa história do fundador no grupo 4 (recomendada: a história fica valiosa para quem usa e os casos ficam testáveis)
B. Uma história técnica para cada regra do servidor
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: as histórias se dividem por item do backlog: grupo 1 é o P&L (B1), grupo 2 o scanner (B2), grupo 3 o detalhe (B3) e grupo 4 a operação do fundador.
- Q2: as regras do servidor viram critérios Given/When/Then das histórias de tela, e os jobs e as limpezas ficam numa história do fundador no grupo 4.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
