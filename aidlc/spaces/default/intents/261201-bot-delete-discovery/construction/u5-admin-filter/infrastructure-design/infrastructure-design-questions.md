# Infrastructure Design U5 (u5-admin-filter) — Perguntas

A U5 roda dentro da API e do app admin que já existem, sem tabela, migração, fila, métrica nem alerta novos (`nfr-design/logical-components.md`, `reliability-design.md` RD-1, `observability-design.md` OB-1). Restam duas decisões de entrega:

- Hoje a implantação na mainnet exige `ci` e `security` verdes e a aprovação do fundador. Quando a mudança toca o REAL, o TxSigner ou uma leitura pesada, exige também um `load-test` verde do mesmo SHA. As flags do REAL mudam numa implantação separada.
- Os specs de ponta a ponta rodam a partir de `apps/web` (`verify.sh`, linha do `playwright test`). O responsável acrescenta cada spec novo à lista, e os specs que mudam estado têm o prefixo `zz-`.

## Q1. [Implantação] A U5 entra atrás de uma flag?

A. Não. As rotas são só do administrador, e uma versão nova do filtro só existe quando o fundador a cria. Implantar a U5 não muda nada para os bots até essa criação, então uma flag não protege nada. A U5 sai na implantação normal da API e do admin, com `ci` e `security` verdes e a aprovação do fundador. Ela não exige o `load-test` por si (NFR4.8). O rollback é a volta da imagem; para voltar o filtro, o fundador cria uma versão com os valores antigos (RD-5).
B. Sim. Uma flag `memetrade.discovery.admin-filter.enabled`, desligada por padrão, esconde as rotas e as telas até o fundador ligá-la numa implantação separada.
X. Other (please specify)

[Answer]: A

## Q2. [CI] Como os testes novos da U5 entram na CI?

A. Os testes de unidade, de integração e de ArchUnit, e os testes Jest do admin, entram nos jobs `backend` e `admin` que já existem, sem mudar workflow. O spec de ponta a ponta novo `e2e/zz-admin-default-filter`, que cria uma versão, confere o histórico e a tela de metas e termina recriando os valores da versão 1, fica no `apps/web/e2e`. O responsável o acrescenta ao fim da lista do `verify.sh`, depois de `zz-real-close-delete`. O teste da amostra da CoinGecko entra só junto com a amostra gravada pelo fundador (BR5.1).
B. Os mesmos testes, mas o spec de ponta a ponta fica fora do `verify.sh` e roda só à mão antes de cada implantação.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
