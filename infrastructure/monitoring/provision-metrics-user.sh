#!/usr/bin/env sh
set -eu

container_name="${1:?Укажите имя MySQL-контейнера}"

case "$container_name" in
    lb-calc-dev-mysql|lb-calc-test-mysql) ;;
    *)
        echo "Недопустимое имя MySQL-контейнера: $container_name" >&2
        exit 1
        ;;
esac

: "${MYSQL_ROOT_PASSWORD:?Не задан MYSQL_ROOT_PASSWORD}"
: "${MYSQL_EXPORTER_PASSWORD:?Не задан MYSQL_EXPORTER_PASSWORD}"

case "$MYSQL_EXPORTER_PASSWORD" in
    *[!0-9a-fA-F]*|'')
        echo "MYSQL_EXPORTER_PASSWORD должен быть непустым hex-значением." >&2
        exit 1
        ;;
esac

# Пароль root передаётся только в окружении docker exec; пароль metrics подставляется
# в SQL из hex-значения, поэтому не требует дополнительного SQL-экранирования.
docker exec -i \
    -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" \
    "$container_name" mysql --protocol=TCP -uroot <<SQL
CREATE USER IF NOT EXISTS 'metrics'@'%' IDENTIFIED BY '$MYSQL_EXPORTER_PASSWORD' WITH MAX_USER_CONNECTIONS 3;
ALTER USER 'metrics'@'%' IDENTIFIED BY '$MYSQL_EXPORTER_PASSWORD' WITH MAX_USER_CONNECTIONS 3;
GRANT PROCESS, REPLICATION CLIENT, SELECT ON *.* TO 'metrics'@'%';
SQL

echo "Учётная запись metrics обновлена в контейнере $container_name."
