FROM alpine:3.21

RUN apk add --no-cache logrotate

COPY infrastructure/config/mysql/logrotate.conf /etc/logrotate.d/mysql

CMD ["/bin/sh", "-c", "while true; do logrotate --state /var/lib/mysql/logs/.logrotate.status /etc/logrotate.d/mysql; sleep 600; done"]
