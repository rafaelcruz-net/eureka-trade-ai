# Dependências entre unidades — intent `261201-mainnet-beta-launch`

Conversa: português (Brasil). Estágio: Units Generation. Data: 2026-12-01.

## Sources

- `unit-of-work.md` deste estágio; `inception/domain-design/components.md` (sem chamadas novas entre componentes); `inception/requirements-analysis/requirements.md`.

## Grafo

Uma unidade só, sem dependências: `u1-launch-hardening` não depende de nenhuma outra unidade deste intent.

```yaml
units:
  - name: u1-launch-hardening
    kind: service
    depends_on: []
```

## Pontos de integração

- Nenhum entre unidades. A U1 integra só com o que já existe: o Application Load Balancer (par direto das requisições) e o RDS (TLS verificado), que o Infrastructure Design configura.

## Paralelismo

Não se aplica: há uma unidade só. O trabalho de infraestrutura (estágios de NFR, Infrastructure Design, CI e operação) não depende do código da U1 para começar, mas a implantação na mainnet só usa um SHA que já contém a U1.
