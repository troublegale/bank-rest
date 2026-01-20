# Bank REST Test Assignment

### Features

- Bank cards CRUD with filters & pagination
- Card operations (activating, blocking via tickets, transfers)
- JWT authorization with access & refresh tokens
- User management
- Deployment with WildFly
- Multi-level logging
- Flyway migrations

### Launch

1. Clone repo: `git clone https://github.com/troublegale/bank-rest`
2. Change values in `.env`
3. Build & launch: `docker compose up -d --build`
4. Access the API via `https://localhost:8443/bankcards/api/v1` (make sure to trust the self-signed certificate!).
Both HTTP/1.1 & HTTP/2 are available.
5. See Swagger UI documentation at `https://localhost:8443/bankcards/swagger-ui`
