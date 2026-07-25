FROM mysql:latest

ENV MYSQL_ROOT_USER="root"
ENV MYSQL_ROOT_PASSWORD="root"

COPY init.sql /docker-entrypoint-initdb.d/01-init.sql
COPY seeds.sql /docker-entrypoint-initdb.d/02-seeds.sql

EXPOSE 3306
