# Requisitos de desempenho — U5 `u5-admin-filter`

Base: `construction/u5-admin-filter/functional-design/functional-spec.md` (F1 a F6) e `rules.md` (BR2.2, BR2.5, BR4.1 a BR4.4), `inception/requirements-analysis/requirements.md` (NFR4), `inception/contract-design/contract-summary.md` (C5, C6, C8, C10), `codekb/eureka-trader-ai/technology-stack.md` (PostgreSQL 17, `JdbcClient`) e `nfr-requirements-questions.md` (Q1).

## Ciclo do worker

- **NFR4.1** A U5 não muda o ciclo: a leitura da versão vigente continua sendo uma leitura pela chave primária no início do ciclo (BR2.5, BR3.2 da U1). Uma versão nova não acrescenta leitura nem trabalho ao ciclo, então o limite de 20% de aumento do ciclo (NFR4) continua só com a U1 e a U3. Teste: nenhum arquivo do ciclo do `bots` muda na U5 (conferido na revisão do código).

## Rotas do admin

Metas medidas num teste de integração com PostgreSQL real (Testcontainers) e o volume de beta: 20 convidados, 200 bots, 2.000 ordens PAPER e 50 versões do filtro (Q1). Cada rota é chamada 50 vezes depois de 5 chamadas de aquecimento; vale o p95.

| ID | Rota | p95 |
|---|---|---|
| **NFR4.2** | `GET /api/v1/admin/discovery/default-filter/versions` | até 300 ms |
| **NFR4.3** | `GET /api/v1/admin/discovery/affected-bots` | até 300 ms |
| **NFR4.4** | `POST /api/v1/admin/discovery/default-filter/versions` (com afrouxamento e recontagem) | até 500 ms |
| **NFR4.5** | `GET /api/v1/admin/beta-goals` | até 1 s |

- **NFR4.6** A consulta das metas faz um número fixo de leituras, independente da quantidade de convidados e de bots: uma de primeiros logins, uma de fatos de criação, uma de primeiras ordens PAPER para todos os bots da janela; nada de uma leitura por bot. Teste: contar as consultas SQL da rota com 5 e com 20 convidados e conferir que o número é o mesmo.
- **NFR4.7** A contagem de afetados é uma única consulta agregada por modo no `bots`, sem carregar os bots na memória.

## Carga

- **NFR4.8** Sem cenário novo no `load-test` (Q1). As rotas da U5 são só do administrador, uma pessoa, e a U5 não muda o REAL, o TxSigner nem uma leitura pesada do usuário (P&L, posições). Por isso a regra de implantação que exige `load-test` verde do mesmo SHA não se aplica por causa da U5. O intent inteiro ainda exige o `load-test` verde por causa das outras Units que tocam o REAL.
