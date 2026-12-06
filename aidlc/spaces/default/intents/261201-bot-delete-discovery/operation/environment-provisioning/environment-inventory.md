# Inventário de ambientes — intent `261201-bot-delete-discovery`

Base: os `construction/*/infrastructure-design/infrastructure-specification.md` das Units U1 a U5, `operation/deployment-pipeline/cd-config.md` e `environment-provisioning-questions.md` (Q1 a Q3). Decisão do fundador em 2026-12-06: não provisionar a mainnet agora; testar localmente com dados reais, só PAPER; fazer o novo visual num intent separado antes da AWS.

## Ambientes

| Ambiente | Situação | Fonte de mercado | REAL | Uso |
|---|---|---|---|---|
| Local de teste (`verify.sh`, CI) | existe, verde no `182af9b` | simulada (`sim-a`, `sim-b`) | validador Solana local, KMS simulado | prova do código em toda mudança |
| **Local com dados reais (novo)** | arquivo criado: `infra/docker-compose.market-real.yml`; falta o `.env` local e a chave | CoinGecko (`MARKET_SOURCES=coingecko`) | desligado | teste do fundador no navegador, só PAPER |
| AWS `mainnet` | não provisionada; adiada pelo fundador | CoinGecko (Pro) | desligado até o rollout | depois do novo visual e do intent `261201-mainnet-beta-launch` |

## Ambiente local com dados reais

| Item | Valor |
|---|---|
| Comando | `docker compose -f docker-compose.yml -f infra/docker-compose.market-real.yml up -d` |
| Serviços alterados | só `api` e `worker`, com `MARKET_SOURCES=coingecko` |
| Chave | `COINGECKO_API_KEY` no `.env` local, lida só pelo worker; o compose recusa subir sem ela |
| Host e cabeçalho padrão | `https://api.coingecko.com/api/v3` e `x-cg-demo-api-key` (chave Demo); uma chave Pro troca os dois pelas variáveis `COINGECKO_BASE_URL` e `COINGECKO_API_KEY_HEADER` |
| Limites padrão (Demo) | 25 chamadas por minuto, 10.000 por mês, descoberta a cada 15 min, coleta a cada 60 s |
| Segredos | só no `.env`, ignorado pelo git; nada no repositório |
| O que não muda | `docker-compose.yml`, `scripts/verify.sh` e a CI continuam com as fontes simuladas |

## Pré-requisitos do fundador

1. Criar o `.env` local a partir do `.env.example`, com as senhas e chaves locais. O `.env` não existe hoje, porque o `verify.sh` gera o seu próprio a cada execução.
2. Criar uma chave Demo na CoinGecko e pôr `COINGECKO_API_KEY=` no `.env`.
3. Ter uma conta de teste para entrar no app web. A conta do smoke só existe no perfil de teste; no uso manual, entra-se com uma carteira de teste convidada, como no ambiente local de hoje.
