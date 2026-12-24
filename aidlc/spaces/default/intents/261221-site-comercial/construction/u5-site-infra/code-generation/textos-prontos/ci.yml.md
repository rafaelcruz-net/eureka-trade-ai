# Texto pronto: `.github/workflows/ci.yml`

É uma mudança só: o job `frontend` passa a rodar também os testes do smoke e do redirecionamento do site. Aplique no commit desta Unit, ou depois; nada depende dela.

O bloco "Procure" aparece uma vez só no arquivo.

Procure:

```yaml
      - name: Load scenario tests (node:test)
        run: node --test 'scripts/load/*.test.mjs'
```

Troque por:

```yaml
      - name: Load scenario and site publication tests (node:test)
        run: node --test 'scripts/load/*.test.mjs' 'scripts/site/*.test.mjs'
```

Os testes não instalam pacote, não usam a internet e levam menos de 1 segundo.
