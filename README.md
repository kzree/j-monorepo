# tarvik-services

Gradle monorepo for TARVIK Java services and shared libraries.

## Layout

| Path | What |
|---|---|
| `services/<name>` | Deployable Spring Boot service, named without a `-service` suffix (e.g. `services/register`). Builds `build/libs/app.jar`. |
| `libs/<name>` | Shared library, used with `implementation project(':libs:<name>')`. |
| `build-logic/` | Shared build rules (convention plugins). |
| `gradle/libs.versions.toml` | Versions not managed by the Spring Boot BOM. |
| `config/` | Shared checkstyle and spotbugs config. |

Any folder under `libs/` or `services/` with a `build.gradle` is picked up automatically.

## Build

```sh
./gradlew build                                  # everything (needs Docker for integration tests)
./gradlew :services:register:build               # one service (and the libs it uses)
./gradlew :services:register:bootRun             # run locally, see "Run a service locally"
```

## Run a service locally

`./gradlew :services:<name>:bootRun` uses the `local` profile. Spring Boot starts the service's `compose.yaml`
(Postgres), applies the Liquibase changelog and connects. The database keeps running after you
stop the app: `docker compose -f services/<name>/compose.yaml down` stops it, add `-v` to also wipe the data.

| Service | App | Postgres |
|---|---|---|
| application | 8110 | 5460 |
| processing | 8111 | 5461 |
| register | 8112 | 5462 |

API docs: http://localhost:<app port>/swagger-ui.html. Deployed, they are off until `SPRINGDOC_API_DOCS_ENABLED` and
`SPRINGDOC_SWAGGER_UI_ENABLED` are `true`. Every endpoint needs `@Operation(summary = "...")`; `ArchitectureTest` checks it.

## Database

Each service has its own database, with a schema named like it (`register_service`). Changes are Liquibase formatted
SQL files in `services/<name>/database/changes/`, run in file name order:

```sql
-- liquibase formatted sql
-- changeset <author>:2026.12.10.14.00-create_permit_table
CREATE TABLE permit (...);
```

Name the file like the changeset id (`2026.12.10.14.00-create_permit_table.sql`). Never edit a change that has run
on an environment; add a new file. Deployed, the CI `database_*` job runs the changelog before the deploy; the app
itself has no Liquibase. Locally and in integration tests the app runs it on startup.

## Tests

| Kind | Name | Runs with |
|---|---|---|
| Unit | `*Test` | plain JUnit + Mockito |
| Integration | `*IT`, annotated `@IntegrationTest` from `libs/test-support` | the whole app, Postgres in Testcontainers (Docker), schema from Liquibase |
| Architecture | `ArchitectureTest`, extends `AbstractArchitectureTest` from `libs/test-support` | ArchUnit rules on the compiled classes |

Both run in `./gradlew test` and count towards coverage. A service needs `testImplementation project(':libs:test-support')`,
`src/test/resources/application-test.yml` (turns on Liquibase) and `database/local-init.sql` (creates its schema).

Test methods are named `method_whenCondition_thenResult`, e.g. `health_whenDatabaseIsUp_thenReportsUp`.

## Add a service

1. Create `services/<name>/build.gradle`:
   ```groovy
   plugins {
     id 'tarvik.spring-boot-service'
   }

   dependencies {
     implementation 'org.springframework.boot:spring-boot-starter-webmvc'
   }
   ```
2. Add `src/main/java/ee/ttja/mtr/<name>/<Name>Application.java`.
3. Copy `services/register/Dockerfile`, `manifests/` and the `verify_variables.sh` symlink.
4. Add `services/<name>/.gitlab-ci.yml` and a trigger in `.gitlab-ci.yml` (see CI below).

## Add a library

1. Create `libs/<name>/build.gradle` with `plugins { id 'tarvik.java-library' }`.
2. Use it from a service: `implementation project(':libs:<name>')`.
3. Add `libs/<name>/.gitlab-ci.yml` and a trigger in `.gitlab-ci.yml`, and add `'libs/<name>/**/*'` to `lib_paths` of
   every project using it (see CI below).

## Versioning

Each service is released with its own tag: `<name>@<version>`, e.g. `register@1.0.0`.
On that tag CI builds `services/register` as version `1.0.0`. Other builds get the commit SHA, or `UNTAGGED-<date>` locally.

## Conventions

Java 25, Spring Boot 4.1, Lombok, JUnit 5 with the Mockito agent, checkstyle, spotbugs (MAX effort, LOW threshold),
jacoco with 80% line and branch coverage (bundle and `*Service` classes). `*Application` and `*MapperImpl` classes are
excluded from coverage.

## CI (GitLab)

Each service and lib has its own pipeline in `<folder>/.gitlab-ci.yml`. The root `.gitlab-ci.yml` starts it as a child
pipeline only when the project's files, a lib it uses or the build setup changed. The trigger job shows the child
pipeline's status (`strategy: mirror`).

| Pipeline | What runs |
|---|---|
| Merge request | build, test, sonar of each changed service/lib |
| `main` | the same, plus image scan, SBOM, package and deploy to dev for changed services |
| Tag `<name>@<version>` | only that service: build, test, package, optional manual deploys to test, prelive, live |

Add a service or lib:

```yaml
# .gitlab-ci.yml
  - local: 'ci/trigger-service.yml'   # or ci/trigger-lib.yml
    inputs:
      name: register                   # folder name
      lib_paths: ['libs/web/**/*']    # every lib it uses, also through other libs
```

```yaml
# services/register/.gitlab-ci.yml
include:
  - local: 'ci/service.yml'           # or ci/lib.yml
    inputs:
      name: register
  - local: 'ci/service-database.yml'  # only if the service has database/changelog.xml
    inputs:
      name: register
```

`./gradlew verifyCiLibs` (part of `./gradlew build`, and a CI job) fails if a project has no trigger or no own
`.gitlab-ci.yml`, if `lib_paths` misses a lib it uses, or if a service with a changelog misses `ci/service-database.yml`.

Naming: a service in `services/register` is `register-service` in Harbor, Kubernetes and Sonar; a lib is `<name>-lib` in
Sonar. GitLab environments are `<name>-service/dev|test|prelive|live`, so CI/CD variables are scoped per service
(`register-service/*`) or shared (`*/dev`). Manifests use `ENVIRONMENT` (dev, test, ...) for Kubernetes labels.

## Configuration

`src/main/resources/application.yml` is the list of what a service can be configured with:

```yaml
app:
  batch-size: ${APP_BATCH_SIZE:100}          # default: optional, a CI/CD variable APP_BATCH_SIZE overrides it
spring:
  datasource:
    password: ${DB_PASSWORD_WRITER}          # no default: a secret, the deploy fails until CI sets it
```

On deploy, `ci/deploy-env.sh` puts every placeholder that CI sets into the Secret `<name>-service-env`, which the
pod loads with `envFrom`. Unset ones are left out, so the `application.yml` default applies. A property without a
placeholder cannot be set from CI: add `${ENV_NAME:default}` to make it configurable.

Required in CI, besides the secrets: what the manifests use, checked by `ci/verify_variables.sh`.

| Variables | Usual scope |
|---|---|
| `NAMESPACE`, `CMDB_SERVICE_CODE`, `ELASTIC_LOG` | shared, `*/<env>` |
| `REPLICAS`, `MIN_PODS`, `MAX_PODS`, `CPU_REQUEST`, `CPU_LIMIT`, `MEMORY_REQUEST`, `MEMORY_LIMIT` | per service, `<name>-service/<env>` |
| `DB_URL`, `DB_NAME`, `DB_SCHEMA`, `DB_DEPLOY_USERNAME`, `DB_PASSWORD_DEPLOY` (services with a database) | per service, `<name>-service/<env>` |

The database job (Liquibase) reads the `DB_*` variables directly, with no `application.yml` defaults, and always uses
port 5432. It fails at the start if one is missing.

## Logging and tracing

Every service gets tracing from the `tarvik.spring-boot-service` plugin and request logging from `libs/web`. Copy the
`management.tracing`, `management.opentelemetry`, `management.otlp`, `management.logging` and `logging` blocks of
`services/register/src/main/resources/application.yml`. Without `management.logging`, logs are also sent over OTLP to
`localhost:4318`, which fails.

- **Trace ids:** every request continues the caller's W3C `traceparent` (or starts a trace) and every log line carries
  its trace and span id.
- **Logs:** ECS JSON on stdout when deployed. Plain text in the `local` and `test` profiles.
- **Request log:** method, path and query of each request, off by default. Set `LOGGING_LEVEL_REQUEST=DEBUG` to turn it on.
- **Export to the OTel collector:** off by default. Usually set once per environment (scope `*/<env>`):

| Variable | Value |
|---|---|
| `MANAGEMENT_TRACING_EXPORT_OTLP_ENABLED` | `true` |
| `MANAGEMENT_OPENTELEMETRY_TRACING_EXPORT_OTLP_ENDPOINT` | collector traces URL |
| `MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED` | `true` |
| `MANAGEMENT_OTLP_METRICS_EXPORT_URL` | collector metrics URL |

Do not set `management.tracing.export.enabled` to false: besides export, it stops services from reading the caller's
`traceparent`, so every request starts a new trace.
