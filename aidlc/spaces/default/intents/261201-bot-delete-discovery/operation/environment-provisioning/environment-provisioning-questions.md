# Environment Provisioning — Perguntas

Base: `construction/*/infrastructure-design/infrastructure-specification.md` das Units, `operation/deployment-pipeline/cd-config.md` e a decisão do fundador de 2026-12-06:

- não provisionar a mainnet agora;
- testar localmente com dados reais de mercado, só PAPER;
- fazer o novo visual num intent separado, antes de publicar na AWS.

Por isso, esta etapa provisiona e valida o **ambiente local**, não a AWS.

O que já existe:

- O `docker-compose.yml` sobe tudo localmente com as fontes simuladas (`MARKET_SOURCES=sim-a,sim-b`).
- O leitor da CoinGecko aceita os dois hosts da CoinGecko (`pro-api.coingecko.com` e `api.coingecko.com`) e o cabeçalho da chave é configurável.
- Hoje o compose não passa a chave da CoinGecko ao worker, e o `.env` local não tem chave.

## Q1. [Ambiente] Qual chave da CoinGecko usar no teste local?

A. Uma chave Demo gratuita, que você cria na CoinGecko e põe no seu `.env` (`COINGECKO_API_KEY`), com `COINGECKO_BASE_URL=https://api.coingecko.com/api/v3` e o cabeçalho `x-cg-demo-api-key`. Ela tem limite de chamadas por minuto e por mês menor que o Pro; o coletor reduz o ritmo para caber nele. A chave nunca entra no repositório.
B. A chave Pro paga, a mesma que a mainnet vai usar.
X. Other (please specify)

[Answer]: A

## Q2. [Ambiente] Como o ambiente local liga a fonte real sem mudar o que a CI usa?

A. Um arquivo novo de composição, `infra/docker-compose.market-real.yml`, que sobrepõe só a API e o worker. Ele usa `MARKET_SOURCES=coingecko`, passa a chave, o host e o cabeçalho a partir do `.env`, e mantém o REAL desligado. O comando fica `docker compose -f docker-compose.yml -f infra/docker-compose.market-real.yml up -d`. O `docker-compose.yml`, o `scripts/verify.sh` e a CI continuam com as fontes simuladas.
B. Mudar o `docker-compose.yml` principal para ler `MARKET_SOURCES` e a chave do `.env`, com as fontes simuladas como padrão.
X. Other (please specify)

[Answer]: A

## Q3. [Validação] O que conta como ambiente local validado?

A. Uma lista conferida por mim, com a evidência no relatório de validação:
- o coletor da CoinGecko roda sem erro e dentro do limite de chamadas da chave;
- o scanner mostra a fonte `coingecko`, o horário e `unknown` nos campos que a fonte não cobre;
- a amostra do FR3.5 é gravada com a mesma chave pelo `scripts/record-coingecko-sample.sh`, e o `CoinGeckoSampleFilterTest` passa, o que fecha a pendência que bloqueia os convites;
- um bot PAPER em descoberta automática, criado por você no navegador, seleciona tokens reais e faz ordens PAPER;
- a tela do filtro padrão e a das metas abrem no admin;
- nenhum log traz a chave.

Isso depende de você criar a chave e pôr no `.env`.
B. Só subir o ambiente e conferir que os serviços ficam saudáveis.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
