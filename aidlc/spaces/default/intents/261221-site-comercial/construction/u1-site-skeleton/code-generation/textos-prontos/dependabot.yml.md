# Texto pronto: `.github/dependabot.yml`

Uma troca, que cobre os pacotes e a imagem do site. Aplique no commit desta Unit.

Procure:

```yaml
    directory: /apps/admin
    schedule:
      interval: weekly
    cooldown:
      default-days: 5
  - package-ecosystem: docker
    directories:
      - /apps/api
      - /apps/web
      - /apps/admin
```

Troque por:

```yaml
    directory: /apps/admin
    schedule:
      interval: weekly
    cooldown:
      default-days: 5
  # 261221-site-comercial U1: the commercial site, with the same wait for new versions as the other apps.
  - package-ecosystem: npm
    directory: /apps/site
    schedule:
      interval: weekly
    cooldown:
      default-days: 5
  - package-ecosystem: docker
    directories:
      - /apps/api
      - /apps/web
      - /apps/admin
      - /apps/site
```
