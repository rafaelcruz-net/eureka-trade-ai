#!/bin/sh
# Entry point of the db-bootstrap service (same postgres image as the database). Waits for the DEFINITIVE server to
# accept TCP connections (the temporary server that runs the init scripts of a new volume listens only on the
# socket), then runs 10-roles.sql as the superuser. Idempotent; a non-zero exit stops `docker compose up`.
# The integration-test base runs this same script inside the Testcontainers PostgreSQL.
#
# 261229-cadastro-usuario U3 (SD-6): two optional steps, OFF by default, for the day after a rollback or a restored copy
# of the database (docs/runbooks/cadastro-publicacao.md). They run after the roles, with the login of the APPLICATION
# (on AWS the master login has no sure right on the tables), and write only a count. A wrong value stops the script
# before anything is written.
#   BOOTSTRAP_REOPEN_DELETIONS="<userId> <userId>..."   opens a deletion request, IN_PROGRESS, for each account; the
#       administrator concludes each one in the app, as any other. An account already deleted or with an open request is
#       skipped; an identifier that is not of a guest account of this database fails and nothing is written.
#   BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS=true           erases the e-mail of the used, revoked and expired invitations,
#       the condition of eraseEmailOfClosedInvites of the api (JdbcInviteRepository); BootstrapMaintenanceIT holds both.
set -eu

: "${POSTGRES_HOST:=postgres}"
: "${POSTGRES_PORT:=5432}"
: "${POSTGRES_USER:?POSTGRES_USER must be set}"
: "${POSTGRES_PASSWORD:?POSTGRES_PASSWORD must be set}"
: "${POSTGRES_DB:?POSTGRES_DB must be set}"
: "${DB_OWNER_USER:?DB_OWNER_USER must be set}"
: "${DB_OWNER_PASSWORD:?DB_OWNER_PASSWORD must be set}"
: "${DB_USER:?DB_USER must be set}"
: "${DB_PASSWORD:?DB_PASSWORD must be set}"
: "${DB_RETENTION_USER:?DB_RETENTION_USER must be set}"
: "${DB_RETENTION_PASSWORD:?DB_RETENTION_PASSWORD must be set}"

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
WAIT_SECONDS="${BOOTSTRAP_WAIT_SECONDS:-60}"
export PGPASSWORD="$POSTGRES_PASSWORD"

# The values of the optional steps are checked before the first connection.
case "${BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS:-}" in
  true | false | '') ;;
  *)
    echo "db-bootstrap: BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS must be true, false or empty; nothing was done" >&2
    exit 1
    ;;
esac

# Only identifiers in the canonical form go on, joined as a PostgreSQL array literal; the message gives the position of
# the wrong one, never its text.
reopen_ids=''
reopen_position=0
set -f
for id in $(printf '%s' "${BOOTSTRAP_REOPEN_DELETIONS:-}" | tr ',\n\r\t' '    '); do
  reopen_position=$((reopen_position + 1))
  if ! printf '%s\n' "$id" | grep -Eq '^[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}$'; then
    echo "db-bootstrap: item $reopen_position of BOOTSTRAP_REOPEN_DELETIONS is not an account identifier;" \
      "nothing was done" >&2
    exit 1
  fi
  reopen_ids="${reopen_ids:+$reopen_ids,}$id"
done
set +f

waited=0
until pg_isready -q -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" -d "$POSTGRES_DB"; do
  if [ "$waited" -ge "$WAIT_SECONDS" ]; then
    echo "db-bootstrap: PostgreSQL did not accept TCP connections within ${WAIT_SECONDS}s" >&2
    exit 1
  fi
  sleep 2
  waited=$((waited + 2))
done

psql -X -v ON_ERROR_STOP=1 -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
  -f "$SCRIPT_DIR/10-roles.sql"

# 261113-trading-real-bot U1: the schema and logins of the TxSigner, only when its variables are set.
if [ -n "${TXSIGNER_DB_OWNER_USER:-}" ]; then
  : "${TXSIGNER_DB_OWNER_PASSWORD:?TXSIGNER_DB_OWNER_PASSWORD must be set}"
  : "${TXSIGNER_DB_USER:?TXSIGNER_DB_USER must be set}"
  : "${TXSIGNER_DB_PASSWORD:?TXSIGNER_DB_PASSWORD must be set}"
  psql -X -v ON_ERROR_STOP=1 -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
    -f "$SCRIPT_DIR/20-txsigner.sql"
fi

# The two optional steps read their SQL from the standard input and connect as the application.
as_application() {
  PGPASSWORD="$DB_PASSWORD" psql -X -q -A -t -v ON_ERROR_STOP=1 -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" \
    -U "$DB_USER" -d "$POSTGRES_DB" "$@"
}

if [ -n "$reopen_ids" ]; then
  # One transaction: with one identifier that is not of a guest account, no request is created. The request is the one
  # a person makes in the Account (origin ACCOUNT) already IN_PROGRESS, with the 15 days of memetrade.privacy.
  opened="$(
    as_application -v ids="{$reopen_ids}" <<'SQL'
begin;
select set_config('memetrade.reopen_ids', :'ids', true) as ignored \gset
do $$
declare
    unknown text;
begin
    select string_agg(wanted.position::text, ', ' order by wanted.position) into unknown
    from unnest(current_setting('memetrade.reopen_ids')::uuid[]) with ordinality as wanted (user_id, position)
    where not exists (
        select 1 from app_user u where u.user_id = wanted.user_id and u.role = 'BETA_USER');
    if unknown is not null then
        raise exception 'item(s) % of BOOTSTRAP_REOPEN_DELETIONS are not guest accounts of this database; no deletion request was created', unknown;
    end if;
end
$$;
with wanted as (
    select distinct user_id from unnest(:'ids'::uuid[]) as ids (user_id)
), opened as (
    insert into data_subject_request
        (request_id, tenant_id, user_id, type, origin, details, status, received_at, due_at)
    select gen_random_uuid(), u.tenant_id, u.user_id, 'DELETION', 'ACCOUNT',
           'Exclusão refeita depois de uma restauração do banco.', 'IN_PROGRESS', now(), now() + interval '15 days'
    from wanted
    join app_user u on u.user_id = wanted.user_id
    where u.status <> 'ANONYMIZED'
    on conflict (tenant_id, user_id, type)
        where status in ('RECEIVED', 'AWAITING_VERIFICATION', 'IN_PROGRESS') and user_id is not null
        do nothing
    returning 1
)
select (select count(*) from opened) || ' of ' || (select count(*) from wanted) || ' account(s)';
commit;
SQL
  )"
  echo "db-bootstrap: deletion requests opened: $opened"
fi

if [ "${BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS:-}" = true ]; then
  erased="$(
    as_application <<'SQL'
with erased as (
    update invite set email = null
    where email is not null and (status <> 'PENDING' or expires_at < now())
    returning 1
)
select count(*) from erased;
SQL
  )"
  echo "db-bootstrap: e-mails of closed invitations erased: $erased"
fi
