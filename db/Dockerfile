FROM mysql:9.7.1

ENV MYSQL_ROOT_USER="root"
ENV MYSQL_ROOT_PASSWORD="root"
ENV MYSQL_DATABASE="sistema_controle_equipamentos"

COPY init.sql /docker-entrypoint-initdb.d/01-init.sql

EXPOSE 3306
