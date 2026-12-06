# Relatório de validação do ambiente — intent `261201-bot-delete-discovery`

Base: `environment-inventory.md` desta etapa, `environment-provisioning-questions.md` (Q3), os `construction/*/infrastructure-design/infrastructure-specification.md` das Units e `operation/deployment-pipeline/cd-config.md`.

## Situação: ambiente no ar, com um defeito encontrado (2026-12-06)

O ambiente subiu com o `.env` do fundador. A chave informada é **Pro**: a CoinGecko recusou o host Demo com o erro 10010 e aceitou `pro-api.coingecko.com` com o cabeçalho `x-cg-pro-api-key`. O `.env` local passou a ter `COINGECKO_BASE_URL` e `COINGECKO_API_KEY_HEADER` do Pro; os limites de chamadas continuam os baixos do arquivo de composição.

## Lista de validação (Q3)

| # | Conferência | Como | Situação |
|---|---|---|---|
| V1 | O compose aceita o arquivo novo | `docker compose -f docker-compose.yml -f infra/docker-compose.market-real.yml config --quiet` | ok |
| V2 | O coletor da CoinGecko roda sem erro e dentro do limite | log do worker e `marketdata_provider_usage` | ok depois da correção do D1: rodadas com `active=37, priced=37`, cerca de 112 observações, `cut=NONE`, fonte `DEGRADED → OK`, nenhum valor recusado |
| V3 | O scanner mostra `coingecko`, o horário e `unknown` nos campos sem cobertura | banco: `market_observation` com `UNKNOWN`/`NOT_PROVIDED` por campo; tela do scanner com o fundador | dados ok; tela pendente (fundador) |
| V4 | Bot PAPER em descoberta seleciona tokens reais e faz ordens PAPER | tela do bot: filtros em uso e tokens do último ciclo | em andamento: login de administrador e de convidado ok; bot PAPER criado e ativo; 1º ciclo (15:41 UTC) com filtro padrão v1 e 0 tokens, porque a idade (`CREATED_AT`) ainda não tem nenhuma observação. O detalhe (holders e criação do pool) roda a 2 chamadas por minuto, então os 76 tokens levam cerca de 1 hora para ter a idade. Uso: 97 chamadas em cerca de 25 min; o teto local de 10.000 por mês acaba em cerca de 1,7 dia de ambiente ligado e então corta as chamadas, como previsto |
| V5 | Telas "Filtro padrão" e "Metas do beta" abrem no admin | `http://localhost:3001/filtro-padrao` e `/metas` | ok (200); login com a carteira de administrador pendente (fundador) |
| V6 | Nenhum log traz a chave | busca da chave em `docker compose logs` | ok: 0 ocorrências |
| V7 | Amostra do FR3.5 gravada e `CoinGeckoSampleFilterTest` verde | `bash scripts/record-coingecko-sample.sh` | desbloqueada: a chave é Pro, o caminho 1 abaixo vale; pendente de execução |

## Pausa (2026-12-06)

O fundador decidiu esperar cerca de 1 hora pela idade dos tokens, com o ritmo de detalhe em 2 chamadas por minuto, e pausar este intent para começar o intent do novo visual. Ao retomar: conferir V3, V4 e V5 na tela, rodar o ponto de controle (`verify.sh` e CI) da correção D1 e fazer o commit se o fundador pedir.

Recomendação de filtro padrão registrada na conversa: manter a v1 no PAPER (US$ 50 mil / US$ 100 mil / 200 holders / 60 min / risco 69; 12 de 58 tokens passavam em liquidez e volume) e, antes do REAL, avaliar uma versão mais conservadora (US$ 100 mil / US$ 250 mil / 500 holders / 24 h) com uma semana de dados do PAPER.

## Defeito D1: preços reais recusados como "unreadable"

- **Sintoma**: `Invalid market value refused: source=coingecko, field=PRICE, reason=unreadable` (66 vezes) e `field=LIQUIDITY` (8 vezes); só 7 de 39 tokens com preço conhecido.
- **Causa**: a CoinGecko manda o preço como texto com 60 a 70 dígitos (por exemplo, `"0.00001473647815442747715344017190216336609458246873207903593771243"`). O `ValueParser` (`apps/api/src/main/java/com/memetrade/marketdata/infra/coingecko/ValueParser.java:40`, `MAX_TEXT = 64`) recusa texto com mais de 64 caracteres antes de arredondar para a escala guardada (18).
- **Efeito**: preço válido vira `unknown`. É seguro (nunca vira zero), mas a descoberta automática quase não encontra tokens.
- **As fixtures gravadas não pegaram o caso** porque tinham preços curtos.
- **Correção (decisão do fundador, "Corrigir agora")**: `ValueParser.MAX_NUMBER_TEXT = 128` para textos numéricos; `MAX_TEXT = 64` continua para a data de criação. O teste de regressão `ValueParserTest.aRealCoinGeckoPriceWithMoreThanSixtyFourCharactersIsRoundedNotRefused` usa o preço real recebido e confere o arredondamento para 18 casas. `ValueParserTest`, `CoinGeckoAdapterTest` e `CoinGeckoSampleReplayTest` verdes (33 testes). Falta o ponto de controle (`verify.sh` e CI) e o commit, que só sai a pedido do fundador.

## Limitação encontrada: gravador da amostra

O `CoinGeckoSampleRecorder` (U5) usa o host Pro por padrão, fixa o cabeçalho `x-cg-pro-api-key` (`CoinGeckoSample.KEY_HEADER`) e faz uma pausa de 400 ms entre chamadas, cerca de 150 por minuto. Com uma chave Demo, a gravação falha na autenticação ou no limite de chamadas.

Caminhos possíveis, a decidir pelo fundador:

1. Gravar a amostra com uma chave Pro, a mesma que a mainnet vai usar. É o caminho do plano da U5 e não muda código.
2. Reabrir a Geração de Código da U5 para o gravador ler o cabeçalho e a pausa do ambiente, como o compose local já faz. O custo é uma revisão, o ponto de controle da U5 (cerca de 25 min) e um run da CI.

A pendência V7 continua bloqueando os convites, como já estava.

## Segurança

- A chave fica só no `.env`, ignorado pelo git. O Gitleaks do pré-commit cobre um vazamento acidental.
- O REAL fica desligado no ambiente com dados reais: o arquivo novo não muda nenhuma flag do REAL, e os padrões locais são desligados.
- O arquivo novo não abre porta nem serviço novo; só troca as variáveis de dois serviços.
