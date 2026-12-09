# tarvik-services

Gradle monorepo for TARVIK Java services and shared libraries.

## Layout

| Path | What |
|---|---|
| `services/<name>` | Deployable Spring Boot service, named without a `-service` suffix (e.g. `services/permits`). Builds `build/libs/app.jar`. |
| `libs/<name>` | Shared library, used with `implementation project(':libs:<name>')`. |
| `build-logic/` | Shared build rules (convention plugins). |
| `gradle/libs.versions.toml` | Versions not managed by the Spring Boot BOM. |
| `config/` | Shared checkstyle and spotbugs config. |

Any folder under `libs/` or `services/` with a `build.gradle` is picked up automatically.

## Build

```sh
./gradlew build                                  # everything
./gradlew :services:permits:build                # one service (and the libs it uses)
./gradlew :services:permits:bootRun              # run locally
```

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
3. Copy `services/permits/Dockerfile`.

## Add a library

1. Create `libs/<name>/build.gradle` with `plugins { id 'tarvik.java-library' }`.
2. Use it from a service: `implementation project(':libs:<name>')`.

## Versioning

Each service is released with its own tag: `<name>@<version>`, e.g. `permits@1.0.0`.
On that tag CI builds `services/permits` as version `1.0.0`. Other builds get the commit SHA, or `UNTAGGED-<date>` locally.

## Conventions (from nba-service)

Java 25, Spring Boot 4.1, Lombok, JUnit 5 with the Mockito agent, checkstyle, spotbugs (MAX effort, LOW threshold),
jacoco with 80% line and branch coverage (bundle and `*Service` classes). `*Application` and `*MapperImpl` classes are
excluded from coverage.
