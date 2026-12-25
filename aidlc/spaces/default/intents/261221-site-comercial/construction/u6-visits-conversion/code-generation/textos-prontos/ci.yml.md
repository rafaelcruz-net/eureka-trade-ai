# Texto pronto: `.github/workflows/ci.yml`

É uma mudança só: o job `backend` passa a conferir também as regras de alerta da contagem de visitas. Aplique no commit desta Unit, ou depois; nada depende dela. Ela não mexe no trecho do texto pronto da U5, então os dois podem entrar em qualquer ordem.

O bloco "Procure" aparece uma vez só no arquivo.

Procure:

```yaml
          for rules in real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts waitlist-alerts; do
```

Troque por:

```yaml
          for rules in real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts waitlist-alerts site-visits-alerts; do
```

O `load-test.yml` e o `verify.sh` não mudam nesta Unit: o cenário `waitlist` e a pasta `e2e/site-waitlist` continuam com o nome e o comando de hoje.
