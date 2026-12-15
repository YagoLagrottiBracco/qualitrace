#!/usr/bin/env bash
# Creates one database and one user per service (ADR-0004). The postgres image
# runs this script once, when it initializes an empty data directory; the
# passwords come from the environment of the container.
set -Eeuo pipefail

create_database() {
  local user="$1" database="$2" password="$3"
  # psql variables quote the names and the password, so no value is
  # interpolated into SQL by the shell.
  psql --no-psqlrc -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
    -v user="$user" -v database="$database" -v password="$password" <<'SQL'
CREATE ROLE :"user" LOGIN PASSWORD :'password';
CREATE DATABASE :"database" OWNER :"user";
-- Only the owner may connect: one service cannot read another's database.
REVOKE ALL ON DATABASE :"database" FROM PUBLIC;
SQL
}

create_database traceability traceability_db "$TRACEABILITY_DB_PASSWORD"
create_database quality quality_db "$QUALITY_DB_PASSWORD"
create_database knowledge knowledge_db "$KNOWLEDGE_DB_PASSWORD"
create_database keycloak keycloak_db "$KEYCLOAK_DB_PASSWORD"

# pgvector is not a trusted extension, so the superuser creates it for Knowledge.
psql --no-psqlrc -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname knowledge_db \
  --command 'CREATE EXTENSION vector;'
