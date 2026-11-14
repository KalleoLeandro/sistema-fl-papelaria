FROM docker:27-cli

COPY backup.sh /usr/local/bin/backup-databases
COPY crontab /etc/crontabs/root

RUN sed -i 's/\r$//' /usr/local/bin/backup-databases /etc/crontabs/root \
    && apk add --no-cache tzdata \
    && chmod +x /usr/local/bin/backup-databases \
    && mkdir -p /backups

CMD ["crond", "-f", "-l", "2"]
