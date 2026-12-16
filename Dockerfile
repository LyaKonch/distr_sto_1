FROM postgres
ENV POSTGRES_USER=user
ENV POSTGRES_PASSWORD=pass
EXPOSE 5432
COPY docs/schema.sql /docker-entrypoint-initdb.d/

