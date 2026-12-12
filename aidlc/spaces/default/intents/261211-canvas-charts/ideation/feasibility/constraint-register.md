# Registro de restrições — Gráficos do canvas

Base: `ideation/intent-capture/intent-statement.md`, `feasibility-questions.md` (Q1 a Q6), `team.md` e `project.md`, e o levantamento do código de hoje.

## Restrições técnicas

| ID | Restrição | Origem |
|---|---|---|
| C-01 | PAPER e REAL nunca são somados num total geral, em tela, API ou relatório; a série nova é só PAPER | `project.md` (Forbidden); `intent-statement.md` |
| C-02 | Valores de P&L e de preço em decimal exato, nunca em ponto flutuante | `project.md` (Forbidden); ArchUnit sem double nem float em `pnl` e `marketdata` |
| C-03 | O dado ausente é `unknown`, nunca zero, inclusive em cada ponto das séries | `project.md` (Mandated); `intent-statement.md` |
| C-04 | O retrato do P&L PAPER é por conta, um por hora, guardado por 31 dias, com purga | Q1, Q2 |
| C-05 | As amostras de preço de 5 min continuam por 24 h; a tabela nova de preço guarda um ponto por hora por 7 dias, só dos tokens do scanner, com purga | Q3 |
| C-06 | As janelas do gráfico de preço do detalhe são 1h, 4h e 1D | Q4 |
| C-07 | O passado não é preenchido; o trecho sem dado aparece como `unknown`, com "histórico desde <data>" | Q5 |
| C-08 | As duas rotas novas de série são leituras pesadas e passam pelo portão do `load-test`: um run verde do mesmo SHA, p95 ≤ 1 s, contêiner abaixo de 900 MB | `project.md` (Mandated); `team.md` (Desempenho) |
| C-09 | Sem pacote novo de produção; os gráficos são SVG desenhado no app, sem estilo inline, sob a CSP estrita | `team.md` (Code Style, lista fechada de dependências); `intent-statement.md` |
| C-10 | Módulos só se falam pela interface pública. A série PAPER fica no módulo `pnl`, lendo o ledger por `LedgerReadModel`; a série de preço fica no `marketdata`. As listas fechadas de `NeverSumModes` e `ModeBoundary` não ganham entrada sem decisão registrada | `team.md` (Code Style, ArchUnit) |
| C-11 | Relógio injetável, sem `now()` no domínio; testes sem rede real | `team.md` (Testing Posture, Determinismo) |
| C-12 | O tenant vem do contexto de autenticação, e toda leitura da série filtra pelo tenant | `project.md` (Mandated); `team.md` (Code Style) |
| C-13 | Os tipos do frontend saem do contrato OpenAPI, nunca escritos à mão; o contrato muda com rotas novas | `team.md` (Code Style) |
| C-14 | Mudanças de banco seguem expand-contract; nenhuma migração é revertida em produção | `team.md` (Deployment, Rollback) |

## Restrições de organização

| ID | Restrição | Origem |
|---|---|---|
| C-15 | O fundador decide sozinho e acompanha pelas aprovações e pelas capturas | `intent-statement.md`; `stakeholder-map.md` |
| C-16 | Só o fundador altera `.github/workflows/` e as linhas de spec do `verify.sh`; um cenário novo no `load-test` depende dele | `team.md` (Way of Working) |
| C-17 | Os convites saem só depois deste intent pronto e de alguns dias de dado na mainnet; não há data fixa | Q6; `intent-statement.md` |
| C-18 | Nada novo no `apps/admin` nesta versão | `intent-statement.md` |

## Restrições regulatórias

| ID | Restrição | Origem |
|---|---|---|
| C-19 | Sem dado pessoal novo. O retrato do P&L é dado da conta e segue a anonimização e a exclusão de hoje (LGPD) | `team.md` (Testing Posture, dados pessoais) |

## Assumptions & Open Questions

- [assumption] A anonimização e a exclusão de conta de hoje precisam alcançar a tabela nova de retratos. Como isso entra fica para o desenho de domínio.
