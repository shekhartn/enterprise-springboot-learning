# Enterprise Spring Boot Learning

This sample exposes a Partner Integration Management API. Its local development setup follows `opc-hub-be`: Docker Compose provides PostgreSQL 17, and springdoc generates OpenAPI documentation and Swagger UI from the controllers.

## Prerequisites

- Java 21
- Docker with Docker Compose
- Network access to Gradle dependencies

Run the following commands from this project directory in PowerShell.

## Start the database and application

```powershell
docker compose up -d
.\gradlew.bat flywayMigrate
.\gradlew.bat bootRun
```

Compose starts only PostgreSQL, not the application, identity provider, or partner gateway. PostgreSQL listens on `localhost:5433` (container port `5432`) with database `enterprise_learning`, user `postgres`, and password `postgres`, matching the application's local datasource configuration. Port `5433` avoids a conflict with `opc-hub-be` on `5432`. These credentials are for local development only. Data persists in the `postgres_data` Docker volume.

`flywayMigrate` applies the SQL migrations in `src/main/resources/db/migration`. The Gradle Flyway task uses the local database settings in `build.gradle`; `-Pprofile=local` does not select a different configuration in this project. Wait for PostgreSQL to be ready if the migration initially cannot connect.

If port 5433 is occupied, set the host port and the application datasource URL, and pass the same URL to Flyway:

```powershell
$env:POSTGRES_PORT = '5434'
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5434/enterprise_learning'
docker compose up -d
.\gradlew.bat flywayMigrate "-Dflyway.url=jdbc:postgresql://localhost:5434/enterprise_learning"
.\gradlew.bat bootRun
```

The application configures an OAuth2 resource server with issuer `http://localhost:9000/realms/dev`. To call protected operations, run or configure a compatible JWT issuer and supply a valid token. Application submission also uses the configured partner gateway and OAuth2 token endpoint at `http://localhost:8099` when external sync is enabled. These services are not provided by Compose; configure them separately or disable external sync locally with `FEATURES_PARTNER_EXTERNAL_SYNC_ENABLED=false`.

## Swagger and OpenAPI

With the application running, open:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- OpenAPI YAML: <http://localhost:8080/v3/api-docs.yaml>

The UI and specification are public, as is `GET /api/v1/public/ping`. For protected requests, select **Authorize** and enter a JWT (without the `Bearer` prefix). The JWT must be valid for the configured issuer; roles are read from its `roles` claim. Partner writes require `ADMIN`; GET requests under `/api/v1/partners/**` require `USER`, `REVIEWER`, or `ADMIN`. Other application endpoints currently require authentication. Swagger describes these rules but does not enforce them; Spring Security does. Restrict or disable public documentation in deployments where API discovery should not be exposed.

## Tests and cleanup

```powershell
.\gradlew.bat test
docker compose down
```

`docker compose down` retains the database volume. To remove the database and all local data, run:

```powershell
docker compose down -v
```


$env:SPRING_PROFILES_ACTIVE = 'local-auth'
$env:LOCAL_AUTH_JWT_SECRET = [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
$env:LOCAL_AUTH_BOOTSTRAP_USERNAME = 'shekhart'
$env:LOCAL_AUTH_BOOTSTRAP_PASSWORD = 'Karthik@27323'
.\gradlew.bat bootRun
