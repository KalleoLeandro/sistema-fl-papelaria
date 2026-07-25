#!/bin/sh
set -eu

BACKUP_DIR_C=/backups/c
BACKUP_DIR_D=/backups/d
MYSQL_CONTAINER=sistema_controle_equipamentos_mysql
MONGO_CONTAINER=sistema_controle_equipamentos_mongodb
MYSQL_DATABASE=sistema_controle_equipamentos
MONGO_DATABASE=sistema_controle_equipamentos_auditoria
TIMESTAMP="$(date '+%Y-%m-%d_%H-%M-%S')"

mkdir -p "$BACKUP_DIR_C" "$BACKUP_DIR_D"

is_running() {
  [ "$(docker inspect --format '{{.State.Running}}' "$1" 2>/dev/null || true)" = "true" ]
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

docker exec "$MYSQL_CONTAINER" sh -c \
  "mysqldump -uroot -proot --default-character-set=utf8mb4 --set-gtid-purged=OFF --single-transaction --routines --triggers --events --databases '$MYSQL_DATABASE' > '$MYSQL_TMP'"
docker cp "${MYSQL_CONTAINER}:${MYSQL_TMP}" "$MYSQL_DEST_C"
cp "$MYSQL_DEST_C" "$MYSQL_DEST_D"
docker exec "$MYSQL_CONTAINER" rm -f "$MYSQL_TMP"

docker exec "$MONGO_CONTAINER" mongodump \
  --username=root \
  --password=root \
  --authenticationDatabase=admin \
  --db="$MONGO_DATABASE" \
  --archive="$MONGO_TMP" \
  --gzip
docker cp "${MONGO_CONTAINER}:${MONGO_TMP}" "$MONGO_DEST_C"
cp "$MONGO_DEST_C" "$MONGO_DEST_D"
docker exec "$MONGO_CONTAINER" rm -f "$MONGO_TMP"

test -s "$MYSQL_DEST_C"
test -s "$MYSQL_DEST_D"
test -s "$MONGO_DEST_C"
test -s "$MONGO_DEST_D"

for backup_dir in "$BACKUP_DIR_C" "$BACKUP_DIR_D"; do
  find "$backup_dir" -maxdepth 1 -type f -name 'mysql_*.sql' \
    ! -name "mysql_${TIMESTAMP}.sql" -delete
  find "$backup_dir" -maxdepth 1 -type f -name 'mongodb_*.archive.gz' \
    ! -name "mongodb_${TIMESTAMP}.archive.gz" -delete
done

echo "$(date '+%Y-%m-%d %H:%M:%S') Backup concluido em C: $MYSQL_DEST_C"
echo "$(date '+%Y-%m-%d %H:%M:%S') Backup concluido em C: $MONGO_DEST_C"
echo "$(date '+%Y-%m-%d %H:%M:%S') Backup concluido em D: $MYSQL_DEST_D"
echo "$(date '+%Y-%m-%d %H:%M:%S') Backup concluido em D: $MONGO_DEST_D"
