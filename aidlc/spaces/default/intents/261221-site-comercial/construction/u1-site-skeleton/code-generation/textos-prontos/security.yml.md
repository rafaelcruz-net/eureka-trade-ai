# Texto pronto: `.github/workflows/security.yml`

Uma mudança, no job `dependencies`. Aplique no commit desta Unit. O corte é o mesmo dos outros apps: achado alto ou crítico bloqueia.

Procure:

```yaml
        run: pnpm --dir apps/admin audit --audit-level high
```

Troque por:

```yaml
        run: pnpm --dir apps/admin audit --audit-level high
      # 261221-site-comercial U1: the commercial site has its own lockfile too.
      - name: Commercial site dependency audit (High/Critical blocks)
        run: pnpm --dir apps/site audit --audit-level high
```
