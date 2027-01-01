# Nota — o cadastro do usuário no ambiente local

Intent `261229-cadastro-usuario`, Units U1 (`u1-registration-skeleton`), U2 (`u2-invite-email`), U4 (`u4-account-standing`) e U7 (`u7-account-block`). Esta nota cobre só a máquina local. A publicação, a volta e a guarda das chaves na nuvem ficam em `cadastro-publicacao.md`.

## 1. A chave que passou a ser obrigatória

A API não sobe mais sem `MEMETRADE_REQUEST_DIGEST_HMAC_KEY`, com o cadastro ligado ou desligado. Antes do próximo `docker compose up`, acrescente ao `.env` uma linha com um valor gerado por:

```bash
openssl rand -base64 32
```

No PowerShell, sem o `openssl`:

```powershell
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

A linha fica assim, com o valor gerado no lugar de `<valor>`:

```
MEMETRADE_REQUEST_DIGEST_HMAC_KEY=<valor>
```

Trocar esta chave só faz uma repetição de escrita feita com a chave antiga, nas últimas 24 horas, ser recusada, como se fosse outro pedido com a mesma `Idempotency-Key`. Nenhum dado se perde.

**Se o seu `.env` tem `SCHEDULER_POOL_SIZE` com 26 ou menos**, troque para `27` ou deixe a linha sem valor. A API ganhou duas tarefas agendadas, a limpeza dos e-mails de convite e a contagem de contas pendentes e recusadas, e não sobe com menos de 27. Sem essa linha, não há nada a fazer.

## 2. Ligar o cadastro

Gere mais dois valores, do mesmo jeito e diferentes entre si e dos demais:

| Variável | Para que serve | Tamanho |
|---|---|---|
| `MEMETRADE_REGISTRATION_CPF_KEY` | cifra do CPF | exatamente 32 bytes |
| `MEMETRADE_REGISTRATION_CPF_HMAC_KEY` | marca que acha um CPF repetido | 32 bytes ou mais |

A chave do cadastro é `MEMETRADE_REGISTRATION_ENABLED`, vazia ou `false` por padrão.

- **Na composição de teste** (`docker-compose.yml` com `infra/docker-compose.test.yml`), o cadastro já vem ligado. Os scripts `load-test.sh` e `perf-audit.sh` geram as três chaves a cada run, e o `verify.sh` também, depois do texto pronto aplicado. Quando você sobe essa composição à mão, as três precisam estar no `.env`.
- **No `scripts/local-test.sh`** (o ambiente de teste manual), não é preciso fazer nada: o script gera as três chaves no próprio arquivo de segredos, também quando o arquivo é de antes desta mudança, e nunca troca uma chave que já existe. Se elas estiverem no `.env`, o `.env` prevalece.
- **Na composição comum**, `MEMETRADE_REGISTRATION_ENABLED=true` só funciona depois que a política de privacidade v6 estiver em vigor. Até lá a API recusa a subida. É de propósito: fora do teste, nenhum dado do cadastro é pedido sem a política que o descreve.

Com o cadastro ligado, um convite só vale se tiver e-mail, e a tela de convites do admin o exige. Um convite emitido antes, sem e-mail, aparece como "NÃO VALE MAIS": emita outro. Os convites do ambiente de teste usam `convite@example.test`, ou o valor de `SMOKE_INVITE_EMAIL`. O e-mail sai do banco quando o convite é usado ou revogado, e até uma hora depois do vencimento.

**Contas criadas antes do cadastro ficam pendentes.** Com o cadastro ligado, uma conta do ambiente local sem cadastro entra e sai, vê a carteira do bot, saca, vê posições, para e vende; o resto é recusado com `REGISTRATION_REQUIRED` até ela completar o cadastro. Os bots dela continuam. O app leva a pessoa à tela `/cadastro` para completar.

**O bloqueio de uma conta, feito em "Usuários" no admin, vale no ambiente local mesmo com o cadastro desligado.**

## 3. A API não subiu

A mensagem diz o nome da variável e nunca o valor.

| Mensagem | O que fazer |
|---|---|
| `required variable MEMETRADE_REQUEST_DIGEST_HMAC_KEY is missing a value` (do Docker) | seção 1 |
| `… is required`, `… is not valid Base64` ou `… has the wrong size` | gere a variável de novo |
| duas chaves iguais | gere uma das duas de novo |
| `SCHEDULER_POOL_SIZE is out of range: expected an integer between 27 and 32` | troque o valor do `.env` por 27 (seção 1) |
| `MEMETRADE_REGISTRATION_ENABLED needs the privacy policy …` | deixe a chave em `false`; veja a seção 2 |

## 4. Cuidados

- As chaves são segredos: ficam só no `.env`, que o git ignora. Não as cole em conversa, print ou ticket.
- **Não troque nem apague as duas chaves do CPF** enquanto o banco local tiver cadastros com CPF. Sem a chave da cifra, os CPFs guardados não podem mais ser lidos. Para começar do zero, apague também o volume do banco.
- Use só pessoas inventadas. O CPF de teste sai do ajudante do código de teste: `SmokeWalletTool --cpf <número>`.
