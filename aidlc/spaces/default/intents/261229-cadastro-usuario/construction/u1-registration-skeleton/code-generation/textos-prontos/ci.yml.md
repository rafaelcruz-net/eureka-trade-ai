# Texto pronto: `.github/workflows/ci.yml`

É uma mudança só, no passo "Compose config" do job `backend`. Aplique no mesmo commit desta Unit: a API passa a exigir uma chave nova, e sem os valores de exemplo o passo falha. São textos de exemplo, não segredos.

## 1. Valores de exemplo das três chaves

Procure:

```yaml
          MEMETRADE_AUDIT_WALLET_HMAC_KEY: ci-placeholder
```

Troque por:

```yaml
          MEMETRADE_AUDIT_WALLET_HMAC_KEY: ci-placeholder
          MEMETRADE_REQUEST_DIGEST_HMAC_KEY: ci-placeholder
          MEMETRADE_REGISTRATION_CPF_KEY: ci-placeholder
          MEMETRADE_REGISTRATION_CPF_HMAC_KEY: ci-placeholder
```

Nada mais muda no arquivo. Os outros workflows não mudam: o `captures`, o `load-test` e o `site-captures` geram as chaves pelos scripts.
