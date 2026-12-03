# Backlog do Intent — Excluir bot e descoberta automática pelo scanner

Base: `scope-document.md`, `ideation/intent-capture/intent-statement.md` e `ideation/feasibility/feasibility-assessment.md`.

Priorização: MoSCoW. Todas as capacidades são **Must** porque nada fica de fora e tudo entra antes dos convites (Captura Q8 e Q9). A ordem segue "valor primeiro" (Q1), respeitando as dependências.

| Ordem | Proto-Unit | Capacidade | MoSCoW | Depende de |
|---|---|---|---|---|
| 1 | P1 — Descoberta automática no PAPER | Seleção vazia aceita; filtro padrão aplicado; filtros em uso visíveis; troca pelos filtros do usuário; no máximo 10 tokens por ciclo; `unknown` fora | Must | — |
| 2 | P2 — Excluir bot | Excluir bot próprio (marcação); rascunho nunca operado apagado de verdade; REAL só `STOPPED` sem posição; auditoria; 404 para outra conta; P&L e ledger intactos | Must | — |
| 3 | P3 — Desfazer exclusão | Aviso "Desfazer" por alguns segundos logo depois de excluir (não vale para o rascunho apagado) | Must | P2 |
| 4 | P4 — Descoberta automática no REAL | Mesmo filtro, controles de risco e lista de bloqueio; sem flag própria; teto e quarentena do REAL continuam valendo | Must | P1 |
| 5 | P5 — Exclusão de bot REAL | Regras de `STOPPED` sem posição aberta; recusa em `CLOSING_PENDING` | Must | P2 |
| 6 | P6 — Filtro padrão ajustável pelo administrador | Tela no admin para os valores do filtro padrão, com auditoria | Must | P1 |

## Dependências

```
P1 --> P4
P1 --> P6
P2 --> P3
P2 --> P5
```

Texto alternativo: P4 e P6 dependem de P1; P3 e P5 dependem de P2; P1 e P2 não dependem de nada.

## Assumptions & Open Questions

- A divisão em proto-Units é inicial; a geração de Units na Inception pode juntá-las (por exemplo, P2, P3 e P5 numa mesma Unit de exclusão). [assumption]
