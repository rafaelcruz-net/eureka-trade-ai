# Instruções dos testes de desempenho — Reestilização v2

Base: os `performance-requirements.md` das Units, `team.md` (Testing Posture, "Desempenho", e Deployment, "Troca de visual e publicação") e `inception/requirements-analysis/requirements.md` (NFR4, NFR7, NFR12).

## Portão de carga

Não se aplica. Pela regra da equipe, o portão do `load-test` vale para código do servidor: API, worker, TxSigner e leituras pesadas. Uma mudança só de visual nos apps web não o aciona, mesmo nas telas do REAL [Q6, 261210-restyle-v2]. Este intent não muda o servidor.

## Metas de desempenho do intent e como são conferidas

| Meta | Como conferir |
|---|---|
| Primeira pintura no tema escolhido, sem piscar (NFR4) | spec `e2e/theme-first-paint` do `verify.sh` (web); no admin, os testes Jest do `ThemeScript` e do layout e as capturas no tema escuro |
| Nada rola para o lado em 360 px (NFR7) | specs de largura do `verify.sh` (`u3-real-csp`, `zz-u2-screen-width`, `u4-admin-width` e os demais) no tema claro; no tema escuro, as capturas de 360 px |
| Run do `captures` nos dois temas dentro de 180 minutos (NFR12) | o workflow manual `captures`, depois de o fundador subir o `timeout-minutes` do `captures.yml` de 90 para 180 |

## Como rodar

```
bash scripts/verify.sh
gh workflow run captures --ref main
```

O segundo comando só roda depois de o fundador mudar o `timeout-minutes`, porque só ele altera os arquivos de `.github/workflows/`.

## Assumptions & Open Questions

None.
