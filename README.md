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
3. Copy `services/permits/Dockerfile`, `manifests/` and `verify_variables.sh`.
4. Add it to `.gitlab-ci.yml` (see CI below).

## Add a library

1. Create `libs/<name>/build.gradle` with `plugins { id 'tarvik.java-library' }`.
2. Use it from a service: `implementation project(':libs:<name>')`.
3. Add it to `.gitlab-ci.yml`, and add `'libs/<name>/**/*'` to `lib_paths` of every service using it (see CI below).

## Versioning

Each service is released with its own tag: `<name>@<version>`, e.g. `permits@1.0.0`.
On that tag CI builds `services/permits` as version `1.0.0`. Other builds get the commit SHA, or `UNTAGGED-<date>` locally.

## Conventions (from nba-service)

Java 25, Spring Boot 4.1, Lombok, JUnit 5 with the Mockito agent, checkstyle, spotbugs (MAX effort, LOW threshold),
jacoco with 80% line and branch coverage (bundle and `*Service` classes). `*Application` and `*MapperImpl` classes are
excluded from coverage.

## CI (GitLab)

`.gitlab-ci.yml` includes one template per project. Jobs only run for what changed:

| Pipeline | What runs |
|---|---|
| Merge request | build, test, sonar of each service/lib whose files, used libs or build setup changed |
| `main` | the same, plus image scan, SBOM, package and deploy to dev for changed services |
| Tag `<name>@<version>` | only that service: build, test, package, manual deploys to test, prelive, live |

Add a service or lib:

```yaml
  - local: 'ci/service.yml'           # or ci/lib.yml
    inputs:
      name: permits                   # folder name
      lib_paths: ['libs/common/**/*'] # every lib it uses, also through other libs
  - local: 'ci/service-database.yml'  # only if the service has database/changelog.xml
    inputs:
      name: permits
```

`./gradlew verifyCiLibs` (part of `./gradlew build`, and a CI job) fails if a project has no include or `lib_paths`
misses a lib it uses.

Naming: a service in `services/permits` is `permits-service` in Harbor, Kubernetes and Sonar; a lib is `<name>-lib` in
Sonar. GitLab environments are `<name>-service/dev|test|prelive|live`, so CI/CD variables are scoped per service
(`permits-service/*`) or shared (`*/dev`). Manifests use `ENVIRONMENT` (dev, test, ...) for Kubernetes labels.
