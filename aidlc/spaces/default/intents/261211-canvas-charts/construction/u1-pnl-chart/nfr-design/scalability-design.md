# Desenho de escalabilidade — U1 `u1-pnl-chart`

Base: `nfr-requirements/scalability-requirements.md` (NFR5.1 a NFR5.5, NFR6.1), `functional-design/functional-spec.md` (F1) e `inception/domain-design/decisions.md` (ADR-003).

- **Sem estado nas instâncias:** a API continua sem estado de sessão, então a rota escala como as de hoje. O único estado em memória é o do limitador, que vale por instância (`performance-design.md`).
- **Passada única:** só uma instância do `worker` executa a passada de cada vez, porque o ShedLock da passada (`charts_pnl_pass`) garante isso. A chave primária (conta, hora) impede duplicata mesmo se duas passadas correrem juntas (NFR5.5).
- **Contas em lotes:** a passada percorre as contas em páginas de 200 (`accountsWithPaperBots(200, after)`) e grava conta a conta. A memória fica constante, seja qual for o número de contas (NFR5.4).
- **Limpeza em lotes:** a passada apaga em lotes de 10 000 linhas, uma transação por lote, com `hour_start < agora − 31 dias` (NFR5.2). O tempo da limpeza conta dentro do limite de 5 min da passada.
- **Volume:** são no máximo 744 linhas por conta (NFR5.1). Com 1 000 contas, isso dá até 744 000 linhas, abaixo de 100 MB com o índice da chave primária (NFR5.3). Não há particionamento: o volume não pede.
- **Fornecedor:** a passada não chama a CoinGecko. O preço vem do cálculo do total, que lê o que a coleta de hoje já guardou (NFR6.1).

## Limites e gatilhos

| Sinal | Limite | Ação |
|---|---|---|
| `charts_pass_duration` (p95) | 4 min | Rever o tamanho do lote ou paralelizar as contas dentro da passada |
| Contas com bot PAPER | 1 000 | Nova medida de capacidade antes de passar (`team.md`) |
| Linhas da tabela | 1 milhão | Rever o índice e a limpeza |

## Assumptions & Open Questions

None.
