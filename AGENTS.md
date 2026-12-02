# AGENTS.md

This file provides guidance to codign agents when working with code in this repository.

## What this is

`jeap-archrepo-service` is a **jEAP Spring Boot library** (not a standalone deployable). It is embedded as a Maven
dependency into a concrete jEAP microservice that supplies the runtime config (DB and external-service hosts).
There is no `spring-boot-maven-plugin`/repackage and no `application.yml` in this repo —
`jeap-archrepo-web` ships the `@SpringBootApplication` (`ArchRepoApplication`) and all logic; `jeap-archrepo-instance`
is a `pom`-packaged aggregator that pulls `web` + `test` together for a deployment.

Its job: continuously import the architecture inventory of a jEAP landscape from multiple data sources into a unified
model in PostgreSQL and expose it through REST APIs. The jEAP Doc Service consumes the OAuth2-protected Docs API to
generate architecture documentation.

## Build & test

Always use the Maven wrapper `./mvnw` (Java 25, Spring Boot 4).

The tests run against a **real PostgreSQL in a Testcontainers container**, so a **running Docker daemon is
required** - for every build, not only for the `*IT` integration tests.

```bash
./mvnw clean install                          # full reactor build + all tests
./mvnw -q -pl jeap-archrepo-web -am test       # build one module (+ its deps) and test it
./mvnw -pl jeap-archrepo-web test -Dtest=JobsControllerTest                    # single test class
```

Note: a full `clean install` regenerates `THIRD-PARTY-LICENSES.md` via the license plugin, but in a local/offline run it
produces an **incomplete** file (drops most deps). Do not commit that regeneration — revert it (
`git checkout -- THIRD-PARTY-LICENSES.md`); the file is maintained by the CI/release pipeline.

## Architecture

### Data flow

```
external sources → ArchRepoImporter plugins → ArchitectureModel → JPA entities → PostgreSQL → REST APIs → jEAP Doc Service
```

The scheduled model-update job in `jeap-archrepo-web/.../web/service/UpdateService.java` is guarded by ShedLock
(`@SchedulerLock`, so only one instance runs in a cluster):

- `updateModel()` — cron `${archrepo.update-schedule}`: loads the model, runs every importer, saves the model.

### Importer plugin pattern (the core extension point)

Importers implement `ArchRepoImporter` (`jeap-archrepo-importers`):

```java
int getOrder();                                                  // lower runs first

void importIntoModel(ArchitectureModel model, String environment);
```

`UpdateService` injects `List<ArchRepoImporter>`, sorts by `getOrder()`, and runs each. Each importer lives in its own
`jeap-archrepo-importer-*` module with an `@AutoConfiguration` that registers the bean **conditionally** (
`@ConditionalOnProperty`, or the custom `@ConditionalOnNonEmptyHosts` for the Prometheus variants) — if its config is
absent, the importer simply isn't active. There is no hard-coded importer list.

`getOrder()` encodes source precedence: metrics importers (prometheus-aws/rhos) run *after* `deploymentlog`
(`Integer.MIN_VALUE + 50` vs. `Integer.MIN_VALUE`) and overwrite the component's importer attribution and
`lastSeen` when they see it live, so live-metrics data wins over deployment-log data for a component's existence
and generic attributes. The `undeployed`/`undeployedAt` flag is the exception: only `deploymentlog` ever sets or
clears it, so a tombstone from the deployment log is authoritative even for a component metrics still sees as
live - metrics presence refreshes `lastSeen` and `importer` on such a component but never un-marks it undeployed.
Entities carry an `Importer` enum marking their source, which lets a scheduled importer remove elements that have
disappeared from its source.

Not all ingestion is scheduled: OpenAPI specs and database schemas are pushed in synchronously via REST controllers in
`jeap-archrepo-web/.../web/rest/` (those importers are plain `@Component`s, not `ArchRepoImporter`s).

### The model: transient aggregate over persistent entities

`ArchitectureModel` (`jeap-archrepo-metamodel`) is a plain in-memory object (builder, **no `@Entity`**) holding
`List<System>` + `List<Team>`. Its contents *are* JPA entities, though: `System` is the aggregate root (`@OneToMany`
cascade/orphan-removal over `SystemComponent`, `Event`, `Command`, relation subtypes, `RestApi`, `OpenApiSpec`, database
schemas). `ArchitectureModelRepository` in `jeap-archrepo-persistence` bridges the two — `load()` assembles the
transient model from the JPA repositories, `save()` persists the graph back. Flyway migrations live in
`jeap-archrepo-persistence/src/main/resources/db/migration/common`.

### Documentation delivery → jEAP Doc Service

The Doc Service reads the model through the OAuth2-protected `/docs-api` endpoints. Arch Repo no longer generates
or publishes documentation to Confluence. Existing Confluence pages are deliberately left stale for one week after
deployment, then removed manually.

### MCP server for AI agents (`jeap-archrepo-mcp`, opt-in)

An optional module, active when on the classpath and deliberately **not** pulled in by `jeap-archrepo-instance`
(the jEAP MCP starter makes `jeap.mcp.security.resource-uri` mandatory). It publishes read-only tools on `/mcp` via
`jeap-spring-boot-mcp-starter`, modelled on `jeap-deploymentlog-mcp`: `find_systems`, `get_system`, `get_component`
(`ArchRepoMcpTools`) and `get_dependencies`, `get_interfaces`, `get_data_models` (`ArchRepoMcpIntegrationTools`,
each about a system or a component, see `Subject`). Conventions:

- `ArchRepoMcpEnvironmentPostProcessor` contributes the Spring AI / starter defaults (SYNC, STATELESS, timeouts,
  concurrency limits) at lowest precedence - not a `@PropertySource`, which would load too late for Spring AI.
- Every tool needs an explicit `@PreAuthorize` (the starter fails the startup otherwise). Each tool class carries
  the meta-annotation `@McpToolAccess` = `@archRepoMcpAccess.anonymous or hasRole('architecture-model', 'read')`:
  **open by default** - the module sets the starter's `jeap.mcp.security.anonymous-access` to `true`, and
  `McpAccess` reads the same property - and the docs API's role once an instance sets it to `false`. One property
  for the endpoint and the tools. Open includes `get_data_models`, which serves database table structures the REST
  APIs only serve with a role - a team decision; the REST APIs stay unchanged.
- The query classes (`ArchitectureQueries`, `DependencyQueries`, `InterfaceQueries`, `DataModelQueries`) are
  `@TransactionalReadReplica` with a timeout: tools run on a separate virtual thread, so lazy associations must be
  mapped inside that transaction. Resolve systems and components through `ModelLookup` (systems via
  `ArchitectureModel.findSystem`, so a name wins over an alias), never return undeployed components, and compare
  lazily loaded entities by id, not `equals`.
- Dependencies are always served in dependency direction (consumer depends on provider); the model stores a command
  with the sender as provider, which `Dependency.of` turns around. Partitioned tables are reduced by
  `PartitionedTables`, a port of the jEAP Doc Service's rule - keep the two in step.
- Results carry stable ids (the entity UUIDs) next to the names, and a `source` with `modelUpdatedAt`, the last
  completed run of `SchedulerRunRepository.MODEL_UPDATE_JOB`.
- Business errors are thrown as `McpToolException` with a code from `ToolErrorCodes`; never return an error result.
- Its integration tests (`McpIntegrationTestBase`) run on a fixed port and under a context path, because the test
  JWKS is served by the application itself. Each IT class registers a port of its own with `serveOn(...)`: the
  open and the protected configuration are separate cached contexts that run side by side.

User documentation: `docs/mcp.md`.

### Configuration prefixes

- `archrepo-config` → `ArchRepoConfigProperties` (the `environment` enum, passed to every importer to filter
  stage-specific data).
- `archrepo.update-schedule` → the model-update cron.
- Per-importer prefixes (e.g. `messages.message-contract-service-uri`, the prometheus host lists) gate importer
  activation.
- `jeap.mcp.*` (jEAP MCP starter), `spring.ai.mcp.server.*` and `jeap.archrepo.mcp.query-timeout-seconds` → the
  optional MCP server.

## Testing patterns

JUnit 5 + Mockito throughout. External HTTP is faked with WireMock. **Pact** is central: consumer contract tests for the
upstream jEAP services this app calls (deploymentlog, message-contract) and provider verification,
with shared base classes and stubs in the `jeap-archrepo-test` module.

**Everything that touches the database runs on a real PostgreSQL 17** — the version of the Aurora the service is
deployed on — started as a Testcontainers container. There is no H2 any more: an in-memory stand-in accepted SQL
PostgreSQL rejects, and shipped a `lower(bytea)` failure to production that the whole suite was green for.

- `jeap-archrepo-persistence`: `ArchRepoPostgresTestContainer` holds the container, `PostgresDataJpaTestBase`
  points a `@DataJpaTest` at it. Each test class keeps its own `@DataJpaTest` declaration (several need
  Hibernate properties of their own) and extends the base for the data source. Tests roll back, so they share
  one database; `ArchRepoPostgresTestContainer.createDatabase()` hands a migration test a database of its own.
- `jeap-archrepo-web`: `PostgresIntegrationTestBase` starts its own container for the module, and
  `application-test.yml` no longer names a data source.
- `jeap-archrepo-test`: `PactProviderTestBase` starts one too — every repository the verified endpoints use is
  mocked, but the application context does not start without the JPA stack. **This is published**, so a
  downstream instance verifying pacts needs a Docker daemon as well; the image is overridable with the system
  property `archrepo.test.postgres-image`.

The container is started once per test JVM in a static initializer and never stopped — Spring contexts are
cached and outlive any per-class lifecycle. The image registry is configured per module in
`src/test/resources/testcontainers.properties` (`hub.image.name.prefix`).

Two things PostgreSQL does differently from the H2 that was here before, both of which the suite ran into:

- `CURRENT_TIMESTAMP` is the **transaction** timestamp, so a `modified_at` stamped by an update cannot be
  compared with a timestamp the JVM took inside the same transaction.
- The driver cannot infer a SQL type for `ZonedDateTime`; bind an `OffsetDateTime` instead.

## Versioning & Conventions

- Semantic Versioning; all changes documented in [CHANGELOG.md](./CHANGELOG.md) (Keep a Changelog format).
- `setPomVersions.sh` updates the version across all module POMs.
- When working on a feature branch, increase the version to `x.y.z-SNAPSHOT` in the POMs.
- When bumping the version, also update the changelog, and updates version/date in `publiccode.yml`.
- When the version on a feature branch has not yet been bumped compared to master, ask the user if a major, minor or
  patch version bump should be performed, and update the version accordingly.
