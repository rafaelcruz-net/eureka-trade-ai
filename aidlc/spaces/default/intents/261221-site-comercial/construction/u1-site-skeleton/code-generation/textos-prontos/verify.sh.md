# Texto pronto: `scripts/verify.sh`

São três mudanças. Aplique as três no commit desta Unit. O spec novo não muda a conta do smoke, por isso a pasta não leva o prefixo `zz-`.

## 1. Esperar o site ficar saudável

Procure:

```bash
  && [ "$(service_health web)" = healthy ] && [ "$(service_health admin)" = healthy ] \
```

Troque por:

```bash
  && [ "$(service_health web)" = healthy ] && [ "$(service_health admin)" = healthy ] && [ "$(service_health site)" = healthy ] \
```

## 2. Endereço do site para o spec

Procure:

```bash
  WEB_BASE_URL="http://localhost:3000" \
```

Troque por:

```bash
  WEB_BASE_URL="http://localhost:3000" \
  SITE_BASE_URL="http://localhost:3002" \
```

## 3. Pasta do spec novo

Procure:

```bash
e2e/theme-first-paint e2e/canvas-fidelity-slice e2e/zz-paper-real-unico
```

Troque por:

```bash
e2e/theme-first-paint e2e/canvas-fidelity-slice e2e/site-waitlist e2e/zz-paper-real-unico
```
