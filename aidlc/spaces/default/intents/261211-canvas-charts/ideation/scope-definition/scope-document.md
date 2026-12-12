# Documento de escopo — Gráficos do canvas

Base:
- `ideation/intent-capture/intent-statement.md`;
- `ideation/feasibility/feasibility-assessment.md` e `constraint-register.md` (C-01 a C-19);
- `raid-log.md`;
- `scope-definition-questions.md` (Q1 a Q3).

## Objetivo

Trazer aos apps os três gráficos do canvas da reestilização, com séries novas no servidor, para o convidado enxergar a evolução do próprio resultado e a tendência dos tokens antes dos convites do beta (`intent-statement.md`).

## Dentro do escopo

Os três gráficos são indispensáveis, e nenhum convite sai sem eles [Q1].

1. **Gráfico do P&L PAPER no painel** (1D, 7D, 30D):
   - um retrato por hora, por conta, guardado por 31 dias, com purga (C-04);
   - uma rota nova de leitura da série, no contrato OpenAPI;
   - o gráfico no painel, com o ponto sem dado como `unknown` e "histórico desde <data>" (C-03, C-07).
2. **Tendência e variação de 24h no scanner:**
   - a série de 5 min que já existe, exposta ao scanner;
   - duas colunas novas na tabela, "24h" e "Tendência", como na prancheta [Q3]. Os testes Jest e os specs de `apps/web/e2e` que contam colunas ou leem a ordem do Tab são ajustados e listados; as linhas do `verify.sh` não mudam [Q3].
3. **Gráfico de preço no detalhe do token** (1h, 4h, 1D):
   - uma tabela nova de preço, com um ponto por hora por 7 dias, só dos tokens do scanner, com purga (C-05, C-06);
   - o 5m da prancheta sai e entra na lista de diferenças do fundador (C-06).
4. **Prova de carga:** um cenário de `load-test` para as rotas novas, com p95 ≤ 1 s e contêiner abaixo de 900 MB (C-08).

## Fora do escopo

- O gráfico do P&L REAL, que o canvas não desenha (`intent-statement.md`).
- Retrato por bot; só a conta [viabilidade, Q2].
- Gráficos no `apps/admin` (C-18).
- Preencher o passado antes da implantação (C-07).
- Pacote novo de gráfico e estilo inline (C-09).
- O 5m no gráfico de preço do detalhe (C-06).

## Ordem

A ordem junta valor e risco [Q2]:
1. a fatia completa do P&L PAPER: retrato, rota, gráfico e cenário de carga;
2. o scanner;
3. o detalhe do token.

## Fluxo de valor

```mermaid
flowchart LR
  A["Marcação de patrimônio (já existe)"] --> B["Retrato horário do P&L PAPER"]
  B --> C["Rota da série do P&L"]
  C --> D["Gráfico do painel"]
  E["Coleta de mercado (já existe)"] --> F["Amostras de 5 min (24 h)"]
  E --> G["Preço por hora (7 dias)"]
  F --> H["Tendência e 24h no scanner"]
  F --> I["Detalhe 1h e 4h"]
  G --> J["Detalhe 1D"]
  D --> K["Convidado vê a evolução"]
  H --> K
  I --> K
  J --> K
```

<!-- Text fallback: a marcação de patrimônio que já existe alimenta o retrato horário do P&L PAPER, que a rota nova entrega ao gráfico do painel. A coleta de mercado que já existe alimenta as amostras de 5 min, que dão a tendência e a variação de 24h no scanner e as janelas 1h e 4h do detalhe, e alimenta o preço por hora, que dá a janela 1D do detalhe. Os três gráficos levam ao convidado a evolução do resultado e dos tokens. -->

## Assumptions & Open Questions

- [assumption] As premissas A-01 a A-03 de `raid-log.md` são confirmadas no desenho de domínio:
  - o retrato usa a marcação do `EquityMarkingJob`;
  - os "tokens do scanner" são os da lista no momento da coleta;
  - a anonimização e a exclusão de conta alcançam a tabela de retratos.
