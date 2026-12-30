# Portfolio Backend

## Local PostgreSQL

The development database runs in Docker Compose; run the Spring Boot backend directly from IntelliJ with the `dev` profile. The backend URL is `jdbc:postgresql://localhost:5432/portfolio_db`. Set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` in the IntelliJ run configuration to the same values as `POSTGRES_USER` and `POSTGRES_PASSWORD` in the ignored local `.env` file.

The Compose service uses the existing `portfolio-postgres` data volume as an external volume, so it does not create a new empty database. Do not remove that volume or run `docker compose down -v`.

Start PostgreSQL:

```bash
docker compose up -d
```

Stop it without removing the container or data:

```bash
docker compose stop
```

Inspect container status:

```bash
docker compose ps
```

Follow PostgreSQL logs:

```bash
docker compose logs -f postgres
```
