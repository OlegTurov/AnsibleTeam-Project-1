FROM postgres:17

COPY db/postgres/pg_hba.conf /etc/postgresql/pg_hba.conf
COPY db/postgres/init-roles.sql /docker-entrypoint-initdb.d/01-init-roles.sql

RUN chown postgres:postgres /etc/postgresql/pg_hba.conf && \
    chmod 600 /etc/postgresql/pg_hba.conf

CMD ["postgres", "-c", "hba_file=/etc/postgresql/pg_hba.conf"]
