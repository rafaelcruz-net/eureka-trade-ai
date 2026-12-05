# Desenho de escalabilidade — U5 `u5-admin-filter`

Base: `nfr-requirements/scalability-requirements.md` (NFR4.9 a NFR4.13), `performance-requirements.md`, `security-requirements.md`, `reliability-requirements.md`, `observability-requirements.md` e `tech-stack-decisions.md` desta Unit, `functional-design/functional-spec.md` (F3, F6), `inception/contract-design/contract-summary.md` (C5) e `nfr-design-questions.md` (Q2, Q3).

## SC-1 — Volume (NFR4.9, NFR4.11)

- A consulta das metas não é paginada e cobre até o limite de desenho (200 convidados, 2.000 bots). O teste de desempenho roda no volume da primeira leva; o limite de desenho fica registrado no código da consulta como comentário com a referência à NFR4.9.
- O histórico devolve todas as versões. Com 1.000 versões, a resposta fica com menos de 300 KB.

## SC-2 — Índice (NFR4.10; Q2)

- A primeira ordem usa o índice existente `paper_order_bot_created_idx`. A U5 não cria índice nem migração, o que resolve a condição da NFR4.10 e mantém a NFR10.1.
- O teste de integração roda `EXPLAIN` na consulta agregada por bot e status com 2.000 ordens e confere que o plano usa o índice, sem `Seq Scan` em `paper_order`. Se o planejador escolher uma varredura nesse volume pequeno, o teste usa `SET enable_seqscan = off` só para conferir que existe um plano por índice.

## SC-3 — Concorrência (NFR4.12, NFR4.13; Q3)

- Duas criações a partir da mesma base: as duas leem a mesma vigente e tentam gravar `version = base + 1`. Só a primeira consegue; a segunda bate na chave primária. O repositório converte a violação da chave em `FILTER_VERSION_CONFLICT` (409). Teste com duas threads e uma barreira.
- O intervalo entre a recontagem e a gravação é um risco aceito (Q3). Nenhuma trava entre o `bots` e o `administration`.
