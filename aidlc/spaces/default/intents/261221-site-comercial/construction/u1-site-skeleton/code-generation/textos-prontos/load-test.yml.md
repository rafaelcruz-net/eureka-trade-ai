# Texto pronto: `.github/workflows/load-test.yml`

São duas mudanças. Aplique antes da publicação da API. O cenário usa o limite de tempo padrão do GitHub, como os outros cenários curtos.

## 1. Descrição

Procure:

```yaml
real, pnl-by-mode or charts)
```

Troque por:

```yaml
real, pnl-by-mode, charts or waitlist)
```

## 2. Opção nova

Procure:

```yaml
          - charts
        default: u1
```

Troque por:

```yaml
          - charts
          - waitlist
        default: u1
```
