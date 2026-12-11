#!/usr/bin/env bash
set -Eeuo pipefail

psql \
  --username "${POSTGRES_USER}" \
  --dbname "${POSTGRES_DB}" \
  --set=ON_ERROR_STOP=1 \
  --set=transfer_db="${TRANSFER_DB_NAME}" \
  --set=transfer_user="${TRANSFER_DB_USER}" \
  --set=transfer_password="${TRANSFER_DB_PASSWORD}" \
  --set=wallet_db="${WALLET_DB_NAME}" \
  --set=wallet_user="${WALLET_DB_USER}" \
  --set=wallet_password="${WALLET_DB_PASSWORD}" \
  --set=account_db="${ACCOUNT_DB_NAME}" \
  --set=account_user="${ACCOUNT_DB_USER}" \
  --set=account_password="${ACCOUNT_DB_PASSWORD}" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'transfer_user', :'transfer_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'transfer_user')
\gexec

SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'wallet_user', :'wallet_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'wallet_user')
\gexec

SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'account_user', :'account_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'account_user')
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'transfer_db', :'transfer_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'transfer_db')
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'wallet_db', :'wallet_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'wallet_db')
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'account_db', :'account_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'account_db')
\gexec
SQL
