# Avaliação de viabilidade — Gráficos do canvas

Base: `ideation/intent-capture/intent-statement.md`, `feasibility-questions.md` (Q1 a Q6), as regras de `team.md` e `project.md` e o levantamento do código de hoje (`apps/api`, `apps/web`, `infra/terraform`, `.github/workflows/load-test.yml`).

## Veredito

**Viável, com trabalho novo no servidor.** O código de hoje não guarda nenhuma série que os gráficos possam usar. As duas séries precisam ser criadas, e os gráficos começam vazios no dia da implantação. Com as respostas Q1 a Q3, o volume de dados fica pequeno para o banco atual. O risco técnico maior é o portão de carga das duas rotas novas.

## O que existe hoje

| Peça | O que faz | Serve para os gráficos? |
|---|---|---|
| `EquityMarkingJob` e a tabela `equity_peak` | a cada coleta de mercado (30 s) e a cada 60 s, marca o patrimônio PAPER de cada bot e guarda só o último valor e o pico | não: não é série, cada marcação apaga a anterior; o último valor fica nulo quando falta preço, e isso dá a origem do `unknown` |
| `ledger_entry` e `pnl_daily` | lançamentos em ordem e realizado por dia | não sozinhos: não têm o não realizado, que depende do preço de cada momento |
| `observation_sample` | uma amostra por token, fonte e campo a cada 5 min, apagada depois de 24 h pelo `MarketHistoryCleanup` | sim, para a tendência e a variação de 24h no scanner; não para 4 h e 1D de vários dias |
| `MarketDataQuery.window` | janela de 24 h em pontos de 5 min, com `UNKNOWN` no intervalo vazio | sim, já entrega a série da tendência; hoje só o módulo de decisão a usa |
| adaptador CoinGecko | busca preço, pools e informações do token | não chama nenhuma rota de histórico; o orçamento é de 450 mil chamadas por mês |

## Como cada gráfico fica viável

1. **P&L PAPER no painel** (1D, 7D, 30D):
   - um retrato novo por hora, por conta, guardado por 31 dias, como a soma dos bots PAPER da conta [Q1, Q2];
   - o 30D agrupa em pontos de 4 h [Q1];
   - o retrato vem da marcação de patrimônio que já existe; quando a marcação de algum bot está sem preço, o ponto da hora fica `UNKNOWN`.
2. **Tendência e variação de 24h no scanner:** saem das amostras de 5 min que já existem, sem tabela nova [Q3].
3. **Preço no detalhe do token** (1h, 4h, 1D) [Q4]:
   - 1h e 4h saem das amostras de 5 min;
   - o 1D sai da tabela nova de preço, com um ponto por hora, guardada por 7 dias e só para os tokens do scanner [Q3].
4. **Antes da implantação:** o trecho sem dado aparece como `unknown`, com "histórico desde <data>"; nada é preenchido [Q5].

## Volume e custo

- **P&L PAPER:** 744 linhas por conta no máximo. Com as 20 contas do beta, cerca de 15 mil linhas.
- **Preço por hora:** 168 linhas por token. No ambiente local, a fonte simulada tem 400 tokens (200 por fonte), cerca de 67 mil linhas. No cenário `growth` do `load-test`, com 10 mil tokens por fonte, seriam cerca de 3,4 milhões de linhas; esse é o caso a medir.
- **Banco:** as duas tabelas cabem com folga no RDS `db.t4g.small` de 20 GB. Nenhum recurso AWS novo é preciso, e o teto de US$ 400 por mês não muda.
- **CoinGecko:** nenhuma chamada nova, porque o histórico de preço vem das próprias coletas [Q3].

## Riscos técnicos principais

O detalhe está em `raid-log.md`.
- O portão do `load-test` para as duas leituras novas, no contêiner de 1 GB com GC serial.
- O crescimento da tabela de preço no cenário `growth`.
- As regras ArchUnit que separam PAPER e REAL e proíbem a soma dos modos.
- O tempo de dado na mainnet antes dos convites [Q6].

## Assumptions & Open Questions

- [assumption] O retrato horário usa o patrimônio PAPER já marcado pelo `EquityMarkingJob` (a soma dos bots da conta). A forma exata, e se o P&L é o patrimônio menos os aportes, fica para o desenho de domínio.
- [assumption] Os "tokens do scanner" da tabela de preço são os que aparecem na lista do scanner no momento da coleta. O critério exato fica para os requisitos.
