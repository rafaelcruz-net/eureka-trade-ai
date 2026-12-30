# Texto pronto: `scripts/verify.sh`

São cinco mudanças. Aplique as cinco no mesmo commit desta Unit. O spec novo cria a própria conta e não muda a do smoke, por isso a pasta não leva o prefixo `zz-`.

## 1. As três chaves, com ou sem `.env`

Procure:

```bash
export MEMETRADE_AUDIT_WALLET_HMAC_KEY="${MEMETRADE_AUDIT_WALLET_HMAC_KEY:-$(openssl rand -hex 32)}"
```

Troque por:

```bash
export MEMETRADE_AUDIT_WALLET_HMAC_KEY="${MEMETRADE_AUDIT_WALLET_HMAC_KEY:-$(openssl rand -hex 32)}"
# 261229-cadastro-usuario U1 (NFR1.6, NFR1.8): the three keys of the registration, with or without a .env, random per
# run and never printed. A base64 key can start with "/", and Git Bash on Windows would rewrite it as a path.
export MEMETRADE_REQUEST_DIGEST_HMAC_KEY="${MEMETRADE_REQUEST_DIGEST_HMAC_KEY:-$(openssl rand -base64 32)}"
export MEMETRADE_REGISTRATION_CPF_KEY="${MEMETRADE_REGISTRATION_CPF_KEY:-$(openssl rand -base64 32)}"
export MEMETRADE_REGISTRATION_CPF_HMAC_KEY="${MEMETRADE_REGISTRATION_CPF_HMAC_KEY:-$(openssl rand -base64 32)}"
export MSYS2_ENV_CONV_EXCL="MEMETRADE_REQUEST_DIGEST_HMAC_KEY;MEMETRADE_REGISTRATION_CPF_KEY;MEMETRADE_REGISTRATION_CPF_HMAC_KEY${MSYS2_ENV_CONV_EXCL:+;$MSYS2_ENV_CONV_EXCL}"
```

## 2. O convite e a pessoa de teste do spec novo

Procure:

```bash
[ "${#SMOKE_ANONYMIZATION_INVITE_CODE}" -eq 43 ] || { log "anonymization invitation code generation failed"; exit 1; }
```

Troque por:

```bash
[ "${#SMOKE_ANONYMIZATION_INVITE_CODE}" -eq 43 ] || { log "anonymization invitation code generation failed"; exit 1; }
# 261229-cadastro-usuario U1 (BR8.1, BR8.2): the invitation of e2e/user-registration and its invented person; every
# seeded invitation is tied to the same e-mail.
log "generating the registration invitation code and the synthetic CPF (test-scope tool)"
SMOKE_REGISTRATION_INVITE_CODE="$(sh apps/api/mvnw -q -B -ntp -f apps/api/pom.xml exec:java \
  -Dexec.classpathScope=test \
  -Dexec.mainClass=com.memetrade.tools.SmokeWalletTool \
  -Dexec.args="--invite-code" | tr -d '\r\n')"
export SMOKE_REGISTRATION_INVITE_CODE
[ "${#SMOKE_REGISTRATION_INVITE_CODE}" -eq 43 ] || { log "registration invitation code generation failed"; exit 1; }
SMOKE_REGISTRATION_CPF="$(sh apps/api/mvnw -q -B -ntp -f apps/api/pom.xml exec:java \
  -Dexec.classpathScope=test \
  -Dexec.mainClass=com.memetrade.tools.SmokeWalletTool \
  -Dexec.args="--cpf 1" | tr -d '\r\n')"
[ "${#SMOKE_REGISTRATION_CPF}" -eq 11 ] || { log "synthetic CPF generation failed"; exit 1; }
SMOKE_REGISTRATION_NAME="Pessoa de Teste do Cadastro"
export SMOKE_INVITE_EMAIL="convite@example.test"
```

## 3. Os valores para o Playwright

Procure:

```bash
  SMOKE_ANONYMIZATION_INVITE_CODE="$SMOKE_ANONYMIZATION_INVITE_CODE" \
```

Troque por:

```bash
  SMOKE_ANONYMIZATION_INVITE_CODE="$SMOKE_ANONYMIZATION_INVITE_CODE" \
  SMOKE_REGISTRATION_INVITE_CODE="$SMOKE_REGISTRATION_INVITE_CODE" \
  SMOKE_REGISTRATION_CPF="$SMOKE_REGISTRATION_CPF" \
  SMOKE_REGISTRATION_NAME="$SMOKE_REGISTRATION_NAME" \
  SMOKE_INVITE_EMAIL="$SMOKE_INVITE_EMAIL" \
```

## 4. A pasta do spec novo

Procure:

```bash
e2e/canvas-fidelity-slice e2e/site-waitlist e2e/zz-paper-real-unico
```

Troque por:

```bash
e2e/canvas-fidelity-slice e2e/site-waitlist e2e/user-registration e2e/zz-paper-real-unico
```

## 5. A busca nos logs dos serviços e do banco

Procure:

```bash
log "walking skeleton verified"
```

Troque por:

```bash
# 261229-cadastro-usuario U1 (NFR2.1): neither the services nor PostgreSQL write a value of a registration; the first
# words of the name are the same in every test person. The message never says which value it was.
log "scanning the logs of the services and of the database for the values of the test registrations"
DATABASE_LOGS="$("${COMPOSE[@]}" logs --no-color postgres)"
if printf '%s' "$SERVICE_LOGS" | grep -qF -- "$SMOKE_REGISTRATION_INVITE_CODE"; then
  log "the invitation code of the registration appeared in the logs"
  exit 1
fi
for needle in "$SMOKE_REGISTRATION_CPF" \
  "${SMOKE_REGISTRATION_CPF:0:3}.${SMOKE_REGISTRATION_CPF:3:3}.${SMOKE_REGISTRATION_CPF:6:3}-${SMOKE_REGISTRATION_CPF:9:2}" \
  "Pessoa de Teste" "$SMOKE_INVITE_EMAIL"; do
  if printf '%s\n%s' "$SERVICE_LOGS" "$DATABASE_LOGS" | grep -qF -- "$needle"; then
    log "a value of a test registration appeared in the logs"
    exit 1
  fi
done

log "walking skeleton verified"
```

## Conferência

- Rode `bash -n scripts/verify.sh` depois de aplicar: não deve escrever nada.
- O número de casos do `verify.sh` passa de 131 para 137.
