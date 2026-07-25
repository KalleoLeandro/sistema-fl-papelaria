FROM docker:27-cli

COPY backup.sh /usr/local/bin/backup-databases
COPY crontab /etc/crontabs/root

RUN apk add --no-cache tzdata \
    && chmod +x /usr/local/bin/backup-databases \
    && mkdir -p /backups

CMD ["crond", "-f", "-l", "2"]
