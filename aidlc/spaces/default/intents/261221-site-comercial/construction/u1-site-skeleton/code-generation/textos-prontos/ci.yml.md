# Texto pronto: `.github/workflows/ci.yml`

São três mudanças. Aplique as três no commit desta Unit. Cada bloco "Procure" aparece uma vez só no arquivo.

## 1. Regras de alerta do pedido de convite

No job `backend`, passo "Alert rules (promtool)".

Procure:

```yaml
          for rules in real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts; do
```

Troque por:

```yaml
          for rules in real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts waitlist-alerts; do
```

## 2. Job novo `site`

Entra entre o job `admin` e o job `txsigner`. As ações são as mesmas do job `admin`, fixadas pelo SHA.

Procure:

```yaml
        run: pnpm --dir apps/admin check:api
  txsigner:
```

Troque por:

```yaml
        run: pnpm --dir apps/admin check:api
  # 261221-site-comercial U1: the commercial site. Theme parity, contrast, fonts, prohibited terms and the closed list of
  # packages are Jest tests; the build checks the hash CSP and the weight of the page, and fails outside them.
  site:
    runs-on: ubuntu-24.04
    steps:
      - uses: actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2
      - uses: pnpm/action-setup@a7487c7e89a18df4991f7f222e4898a00d66ddda # v4.1.0
        with:
          package_json_file: apps/site/package.json
      - uses: actions/setup-node@49933ea5288caeca8642d1e84afbd3f7d6820020 # v4.4.0
        with:
          node-version-file: .nvmrc
          cache: pnpm
          cache-dependency-path: apps/site/pnpm-lock.yaml
      - run: pnpm --dir apps/site install --frozen-lockfile
      - run: pnpm --dir apps/site lint
      - run: pnpm --dir apps/site format:check
      - run: pnpm --dir apps/site typecheck
      - name: Jest with the 80% line floor
        run: pnpm --dir apps/site exec jest --coverage
      - name: Static build with the CSP guard and the weight budget
        env:
          SITE_API_ORIGIN: http://localhost:8080
          SITE_APP_ORIGIN: http://localhost:3000
        run: pnpm --dir apps/site build
  txsigner:
```

## 3. O job `e2e` espera o `site`

Procure:

```yaml
    needs: [backend, frontend, admin, contract, smoke, txsigner]
```

Troque por:

```yaml
    needs: [backend, frontend, admin, site, contract, smoke, txsigner]
```
