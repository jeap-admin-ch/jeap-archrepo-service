# AGENTS.md

Guidance for coding agents working on this repository. To *use* the service, read [README.md](README.md) and
[docs/](docs/) instead.

`jeap-archrepo-service` is a service template, not a deployable. It imports the architecture inventory of a jEAP
landscape from several sources into one model in PostgreSQL and serves it through REST APIs, which the jEAP Doc
Service reads. `jeap-archrepo-web` holds the `@SpringBootApplication` and all logic. A downstream instance builds on
`jeap-archrepo-instance` and supplies the runtime configuration, so this repository has no `application.yml` and no
repackaging. [docs/architecture.md](docs/architecture.md) has the modules and the model.

## Build and test

```bash
./mvnw verify    # full build with all tests; needs Docker for every build, not only the ITs
```

Everything that touches the database runs on a real PostgreSQL 17 in Testcontainers, the version of the database
the service is deployed on. There is no H2: an in-memory stand-in accepted SQL that PostgreSQL rejects, and that
failure reached production with a green suite. Do not bring it back.

## Model and importers

- `ArchitectureModel` is a transient object (no `@Entity`) over JPA entities, with `System` as the aggregate root.
  `ArchitectureModelRepository` loads it and saves it back. The scheduled update in `UpdateService` (ShedLock) loads
  the model, runs every importer and saves it.
- Importers implement `ArchRepoImporter`, each in its own `jeap-archrepo-importer-*` module that registers it
  conditionally. There is no hard-coded importer list. Follow "Writing an importer" in
  [docs/importers.md](docs/importers.md).
- `getOrder()` decides which source wins when two describe the same component: the importer that runs last. The
  metrics importers run after the deployment log, so live metrics win.
- **The exception is `undeployed`:** only the deployment log importer sets or clears it. A metrics importer that
  still sees such a component refreshes `lastSeen` and `importer`, but never marks it as deployed again.
- Every element carries its `Importer` provenance, so an importer removes only what disappeared from its own
  source. Keep setting it.
- OpenAPI specs and database schemas are pushed in over REST controllers. Those parsers are plain `@Component`s,
  not `ArchRepoImporter`s.
- Flyway migrations live in `jeap-archrepo-persistence/src/main/resources/db/migration/common`.

## MCP server (`jeap-archrepo-mcp`)

The module is opt-in and not part of `jeap-archrepo-instance`, because the jEAP MCP starter makes
`jeap.mcp.security.resource-uri` mandatory. User documentation: [docs/mcp.md](docs/mcp.md).

- **Open by default** (`jeap.mcp.security.anonymous-access: true`). This is a team decision, including that
  `get_data_models` serves table structures the REST APIs only serve with a role. Do not change the default or the
  REST APIs without asking.
- Every tool needs an explicit `@PreAuthorize`, or the starter fails the startup. Each tool class carries
  `@McpToolAccess`.
- Defaults come from `ArchRepoMcpEnvironmentPostProcessor` at the lowest precedence. A `@PropertySource` loads
  too late for Spring AI.
- The query classes (`ArchitectureQueries`, `DependencyQueries`, `InterfaceQueries`, `DataModelQueries`) are
  `@TransactionalReadReplica` with a timeout. Tools run on a separate virtual thread, so map lazy associations
  inside that transaction.
- Resolve systems and components through `ModelLookup` (a name wins over an alias). Never return undeployed
  components. Compare lazily loaded entities by id, not with `equals`.
- Serve dependencies in dependency direction, consumer to provider. The model stores a command with the sender as
  provider, and `Dependency.of` turns it around.
- `PartitionedTables` is a port of the jEAP Doc Service's rule for partitioned tables. Keep the two in step.
- Results carry the entity UUIDs next to the names, and a `source` with `modelUpdatedAt`.
- Throw business errors as `McpToolException` with a code from `ToolErrorCodes`. Never return an error result.
- The ITs (`McpIntegrationTestBase`) run on a fixed port under a context path, because the application serves the
  test JWKS itself. Each IT class registers a port of its own with `serveOn(...)`: the open and the protected
  configuration are separate cached contexts that run side by side.

## Tests

- External HTTP is faked with WireMock. Pact covers the upstream services (deploymentlog, message-contract) as a
  consumer and the APIs of this service as a provider, with base classes and stubs in `jeap-archrepo-test`.
- PostgreSQL test support:
  - `jeap-archrepo-persistence`: `ArchRepoPostgresTestContainer` holds the container, and `PostgresDataJpaTestBase`
    points a `@DataJpaTest` at it. Each test class keeps its own `@DataJpaTest`. Tests roll back and share one
    database; `ArchRepoPostgresTestContainer.createDatabase()` gives a migration test its own.
  - `jeap-archrepo-web`: `PostgresIntegrationTestBase`.
  - `jeap-archrepo-test`: `PactProviderTestBase` also starts PostgreSQL, because the context does not start without
    the JPA stack. **This module is published**, so a downstream instance verifying pacts needs Docker too. The image
    can be overridden with the system property `archrepo.test.postgres-image`.
- The container starts once per test JVM in a static initializer and is never stopped, because cached Spring
  contexts outlive any per-class lifecycle. The image registry is set per module in
  `src/test/resources/testcontainers.properties` (`hub.image.name.prefix`).
- PostgreSQL pitfalls:
  - `CURRENT_TIMESTAMP` is the transaction timestamp, so a `modified_at` stamped by an update cannot be compared
    with a timestamp the JVM took in the same transaction.
  - The driver cannot infer a SQL type for `ZonedDateTime`. Bind an `OffsetDateTime` instead.
