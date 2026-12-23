#!/bin/sh
set -eu

BACKUP_DIR_C=/backups/c
BACKUP_DIR_D=/backups/d
: "${MYSQL_CONTAINER:?Defina MYSQL_CONTAINER no Compose}"
: "${MONGO_CONTAINER:?Defina MONGO_CONTAINER no Compose}"
: "${MYSQL_DATABASE:?Defina MYSQL_DATABASE no Compose}"
: "${MONGO_DATABASE:?Defina MONGO_DATABASE no Compose}"
TIMESTAMP="$(date '+%Y-%m-%d_%H-%M-%S')"

mkdir -p "$BACKUP_DIR_C" "$BACKUP_DIR_D"

is_running() {
  [ "$(docker inspect --format '{{.State.Running}}' "$1" 2>/dev/null || true)" = "true" ]
}

mongo_exec() {
  docker exec "$MONGO_CONTAINER" sh -c '
    comando=$1
    shift
    exec "$comando" --username="$MONGO_INITDB_ROOT_USERNAME" \
      --password="$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase=admin "$@"
  ' sh "$@"
}

if ! is_running "$MYSQL_CONTAINER"; then
  echo "$(date '+%Y-%m-%d %H:%M:%S') ERRO: MySQL nao esta em execucao."
  exit 1
fi

if ! is_running "$MONGO_CONTAINER"; then
  echo "$(date '+%Y-%m-%d %H:%M:%S') ERRO: MongoDB nao esta em execucao."
  exit 1
fi

MYSQL_TMP="/tmp/mysql_${TIMESTAMP}.sql"
MYSQL_DEST_C="$BACKUP_DIR_C/mysql_${TIMESTAMP}.sql"
MYSQL_DEST_D="$BACKUP_DIR_D/mysql_${TIMESTAMP}.sql"
MONGO_TMP="/tmp/mongodb_${TIMESTAMP}.archive.gz"
MONGO_DEST_C="$BACKUP_DIR_C/mongodb_${TIMESTAMP}.archive.gz"
MONGO_DEST_D="$BACKUP_DIR_D/mongodb_${TIMESTAMP}.archive.gz"
MONGO_JSON_FILES=""

docker exec "$MYSQL_CONTAINER" sh -c \
  'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --default-character-set=utf8mb4 --set-gtid-purged=OFF --single-transaction --routines --triggers --events --databases "$1" > "$2"' \
  sh "$MYSQL_DATABASE" "$MYSQL_TMP"
docker cp "${MYSQL_CONTAINER}:${MYSQL_TMP}" "$MYSQL_DEST_C"
cp "$MYSQL_DEST_C" "$MYSQL_DEST_D"
docker exec "$MYSQL_CONTAINER" rm -f "$MYSQL_TMP"

mongo_exec mongodump \
  --db="$MONGO_DATABASE" \
  --archive="$MONGO_TMP" \
  --gzip
docker cp "${MONGO_CONTAINER}:${MONGO_TMP}" "$MONGO_DEST_C"
cp "$MONGO_DEST_C" "$MONGO_DEST_D"
docker exec "$MONGO_CONTAINER" rm -f "$MONGO_TMP"

MONGO_COLLECTIONS="$(mongo_exec mongosh \
  --quiet \
  "$MONGO_DATABASE" \
  --eval "db.getCollectionNames().sort().join('\n')")"

for collection in $MONGO_COLLECTIONS; do
  safe_collection="$(printf '%s' "$collection" | tr -c 'A-Za-z0-9._-' '_')"
  json_name="mongodb_${safe_collection}_${TIMESTAMP}.json"
  json_tmp="/tmp/mongodb_backup_${safe_collection}_${TIMESTAMP}.json"
  json_dest_c="$BACKUP_DIR_C/$json_name"
  json_dest_d="$BACKUP_DIR_D/$json_name"

  mongo_exec mongoexport \
    --db="$MONGO_DATABASE" \
    --collection="$collection" \
    --jsonArray \
    --pretty \
    --out="$json_tmp"
  docker cp "${MONGO_CONTAINER}:${json_tmp}" "$json_dest_c"
  cp "$json_dest_c" "$json_dest_d"
  docker exec "$MONGO_CONTAINER" rm -f "$json_tmp"

  test -s "$json_dest_c"
  test -s "$json_dest_d"
  MONGO_JSON_FILES="${MONGO_JSON_FILES} ${json_name}"
done

test -s "$MYSQL_DEST_C"
test -s "$MYSQL_DEST_D"
test -s "$MONGO_DEST_C"
test -s "$MONGO_DEST_D"

for backup_dir in "$BACKUP_DIR_C" "$BACKUP_DIR_D"; do
  find "$backup_dir" -maxdepth 1 -type f -name 'mysql_*.sql' \
    ! -name "mysql_${TIMESTAMP}.sql" -delete
  find "$backup_dir" -maxdepth 1 -type f -name 'mongodb_*.archive.gz' \
    ! -name "mongodb_${TIMESTAMP}.archive.gz" -delete
  find "$backup_dir" -maxdepth 1 -type f -name 'mongodb_*.json' \
    ! -name "*_${TIMESTAMP}.json" -delete
done

echo "$(date '+%Y-%m-%d %H:%M:%S') Backup concluido em C: $MYSQL_DEST_C"
echo "$(date '+%Y-%m-%d %H:%M:%S') Backup concluido em C: $MONGO_DEST_C"
echo "$(date '+%Y-%m-%d %H:%M:%S') Backup concluido em D: $MYSQL_DEST_D"
echo "$(date '+%Y-%m-%d %H:%M:%S') Backup concluido em D: $MONGO_DEST_D"
echo "$(date '+%Y-%m-%d %H:%M:%S') Colecoes Mongo exportadas em JSON:${MONGO_JSON_FILES:- nenhuma colecao encontrada}"
