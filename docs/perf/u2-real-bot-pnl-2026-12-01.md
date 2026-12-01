# Carga — U2 P&L REAL por bot, cenário pnl-by-mode (2026-12-01)

Gerado por `scripts/load-test.sh` (`LOAD_SCENARIO=pnl-by-mode`), 261121-paper-real-unico U2 (NFR1.1 a NFR1.9).

- Resultado: **aprovado**
- Pessoas simultâneas: 20; duração medida: 600 s, depois de 60 s de aquecimento
- p95 de `GET /api/v1/pnl/by-mode`: 0.134217727 s (meta 1 s)
- p95 de `GET /api/v1/real/pnl`: 0.134217727 s (só registrado, NFR1.2)
- p95 da atribuição no caminho `PNL`: 0.25 s (meta 0,5 s; o que a leitura espera, decisão do fundador depois do c5b3a66)
- p95 da passada feita pelas threads próprias: 2 s (só registrado)
- Leituras de C4 contadas: 648; respostas diferentes de 200: 0
- Blocos REAL `UNAVAILABLE` por causa: {"TIMEOUT":0,"REJECTED":0,"ERROR":0,"RECONCILIATION_MISMATCH":0,"TOO_MANY_ORDERS":0}; divergências: 0
- Plano da leitura REAL principal: índice usado, Seq Scan no ledger não
- Maior espera do pool: 0 s; memória máxima (MB): {"api":776.3,"postgres":370.4}
- Reuso da passada REAL (loop-back 2, só registrado): {"HIT":5785,"MISS":0,"STALE":0,"EXPIRED":0,"EVICTED":0,"JOINED":0,"LATE":0,"REFRESH":40}; eventos guardados no fim: 1043620
- GC da api (só registrado, depois do be19e3b): 241 pausas somando 2.476 s; maior pausa 0.22 s; maior heap em uso 482 MB
