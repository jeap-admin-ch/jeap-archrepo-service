# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [21.4.0] - 2026-12-31

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 44.6.1 → 44.7.0 (minor)

## [21.3.2] - 2026-12-31

### Changed
- Maven wrapper: use the script-only wrapper of maven-wrapper 3.4.0 without the `maven-wrapper.jar`

## [21.3.1] - 2026-12-30

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 44.6.0 → 44.6.1 (patch)

## [21.3.0] - 2026-12-30

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 44.5.0 → 44.6.0 (minor)

## [21.2.0] - 2026-12-30

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 44.2.0 → 44.5.0 (minor)

## [21.1.0] - 2026-12-23

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 44.1.0 → 44.2.0 (minor)

## [21.0.0] - 2026-12-22

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 43.4.0 → 44.1.0 (major)

## [20.3.0] - 2026-12-18

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 43.3.0 → 43.4.0 (minor)

## [20.2.0] - 2026-12-18

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 43.1.0 → 43.3.0 (minor)

## [20.1.0] - 2026-12-16

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 43.0.0 → 43.1.0 (minor)

## [20.0.0] - 2026-12-16

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.7.0 → 43.0.0 (major)

## [19.4.0] - 2026-12-13

### Dependencies
- **com.nimbusds:nimbus-jose-jwt**: 10.11 → 10.11.1 (patch)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.6.0 → 42.7.0 (minor)

## [19.3.2] - 2026-12-11

### Fixed
- Publishing to Maven Central failed in 19.3.1: `jeap-archrepo-test` imported `netty-bom` in a version that is not available on Maven Central. The netty override is removed, netty is managed by the parent again.

## [19.3.1] - 2026-12-10

### Fixed
- The API doc versions and database schema versions endpoints no longer return entries of undeployed components, consistent with `/api/model`. Consumers such as the governance service no longer report them as missing components.

## [19.3.0] - 2026-12-09

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.5.0 → 42.6.0 (minor)

## [19.2.0] - 2026-12-09

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.2.0 → 42.5.0 (minor)

## [19.1.0] - 2026-12-06

### Dependencies
- **io.netty:netty-bom**: 4.2.21.Final → 4.2.21.Final-oracle-00001 (patch)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.0.0 → 42.2.0 (minor)

## [19.0.0] - 2026-12-03

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.46.0 → 42.0.0 (major)

## [18.11.0] - 2026-12-02

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.45.1 → 41.46.0 (minor)

## [18.10.0] - 2026-12-02

### Dependencies
- **com.nimbusds:nimbus-jose-jwt**: 10.10 → 10.11 (minor)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.44.0 → 41.45.1 (minor)

## [18.9.0] - 2026-12-01

### Added
- Opt-in module `jeap-archrepo-mcp`: an MCP server built on the jEAP MCP starter, with the tools `find_systems`,
  `get_system` and `get_component` for AI agents to search and read the systems and components of the model,
  with stable ids, their source and the time of the last model update.
- MCP tools `get_dependencies`, `get_interfaces` and `get_data_models` for a system or a component: its incoming,
  outgoing and internal REST, event and command dependencies (consumer and provider always in dependency direction,
  with explicit roles), the REST endpoints it provides and the events and commands it takes part in, and its
  database tables (partitions reduced to one entry, Flyway and ShedLock tables left out) and message payload schemas
  in their relevant versions. Paginated, with stable ids.
- The MCP tools are open to every caller for now (`jeap.mcp.security.anonymous-access: true`), including
  `get_data_models`, which thereby serves database table structures the REST APIs only serve with a role. Set it to
  `false` to require the role `architecture-model` / `read` for all tools.

## [18.8.0] - 2026-11-26

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.42.0 → 41.44.0 (minor)

## [18.7.0] - 2026-11-25

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.41.0 → 41.42.0 (minor)

## [18.6.0] - 2026-11-22

### Dependencies
- **io.netty:netty-bom**: 4.2.20.Final → 4.2.21.Final (patch)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.39.0 → 41.41.0 (minor)

## [18.5.0] - 2026-11-18

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.37.0 → 41.39.0 (minor)

## [18.4.0] - 2026-11-15

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.36.0 → 41.37.0 (minor)

## [18.3.0] - 2026-11-11

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.34.0 → 41.36.0 (minor)

## [18.2.1] - 2026-11-10

### Fixed
- `PactProviderTestBase` (jeap-archrepo-test) addresses the token it signs to the application under verification: its
  audience is the resource id the jEAP security starter validates (`jeap.security.oauth2.resourceserver.resource-id`,
  by default `spring.application.name`). The verification now passes with `strict-audience-validation: "on"`,
  so an instance no longer has to lower the mode for its Pact provider test.

## [18.2.0] - 2026-11-09

### Dependencies
- **io.netty:netty-bom**: 4.2.19.Final → 4.2.20.Final (patch)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.29.1 → 41.34.0 (minor)
- **com.google.guava:guava**: 33.7.2-jre → 33.8.0-jre (minor)

## [18.1.1] - 2026-11-06

### Changed
- A deployed component whose system is not declared in `archrepo.model` is now logged at INFO instead of ERROR by
  the deployment log importer; this is already reported in aggregate elsewhere, so the per-component ERROR was
  log noise.

## [18.1.0] - 2026-11-06

### Added
- Every entry of the message type index (`GET /docs-api/message-types`) carries the `etag` of its version,
  byte-identical to the `ETag` of the version resource, so a consumer fetches only the versions whose tag changed
  instead of revalidating every version with a request of its own. The tag is derived from the system, the message
  type and a content hash stored with each version over everything the version resource serves, the compatible
  version included.
- The version resource answers a conditional request from that stored hash without reading the schemas.

### Changed
- New column `message_type_versions.content_hash` (Flyway `V2_9_0`), nullable and without a backfill: every model
  update re-imports the message types and writes it. Until then a version keeps the entity tag over its serialized
  body and is listed without an `etag`. When the hash is first written, the `ETag` of every version changes once, so
  a consumer that stored the old tags fetches each version again once.
- `jeap-archrepo-test`: the provider state "A message type version is published" serves an index `etag` equal to
  the version's `ETag`, so a consumer pact that requires the `etag` verifies.

## [18.0.4] - 2026-11-06

### Changed
- A provider that is not a component type able to provide REST APIs is reported once per run of the metrics relation
  importers instead of once per relation.
- A request for the OpenAPI spec of a component without one is logged at DEBUG instead of WARN; the Doc Service asks
  for the spec of every component, so the 404 is the normal answer.

### Fixed
- `@Valid` on the lists of `DatabaseSchema` and `Table` moved to their type arguments, which removes the Hibernate
  Validator deprecation warning HV000271 at startup. Validation still cascades into tables, columns and foreign keys.

## [18.0.3] - 2026-11-04

### Changed
- No functional changes.

## [18.0.2] - 2026-11-04

### Fixed
- Model onboarding logs count systems and teams as updated only when their configured fields actually change; unchanged entries and newly created entries are not counted as updates.
- Stored model validation tolerates legacy aliases matching their own system name case-insensitively; configuration validation and conflicts between different systems remain strict.

## [18.0.1] - 2026-11-03

### Changed
- No functional changes; re-released as 18.0.1 after the 18.0.0 release build failed its SonarQube quality gate on master (SonarQube does not run on feature branches, so the issue only surfaced on the release attempt). The 18.0.0 artifacts were already deployed to the releases repository, so the version number could not be reused.

## [18.0.0] - 2026-11-02

### Added
- Config-as-master onboarding through `archrepo.model` and deterministic YAML export at `GET /api/model/export` for bootstrap and drift detection.

### Changed
- Split model onboarding reconciliation into focused validation, update, and removal steps without changing its behavior.
- Systems and teams are created and deleted only from `archrepo.model`: the model is sealed after onboarding, and an importer that adds or removes a system or team fails the update.
- Importers log an ERROR instead of a warning when a deployed component or message type belongs to a system that is not declared in `archrepo.model`, so alerting picks up configuration gaps.
- A single-importer run (`POST /api/jobs/import/{importer}`) now takes the same ShedLock as the scheduled model update and is skipped while that runs.
- A model onboarding document that is inconsistent in itself - duplicate names, conflicting aliases, a system referencing an undeclared team - now fails the startup instead of every later model update. Conflicts with stored data still fail the update.
- Components and their REST APIs, OpenAPI specs and database schemas are no longer deleted through JPA orphan removal but explicitly, from the removals the model records. That is what lets them move between systems reliably.

### Removed
- **Breaking:** system/team creation endpoints (`POST /api/management/system`, `POST /api/management/team`); export existing metadata before configuring onboarding. Database-schema pushes now reject unknown systems with `422` instead of creating them.

### Fixed
- Renaming a system and keeping the old name as an alias no longer breaks every model update. The renamed system's components move to the system the old name or alias now belongs to, together with their REST APIs, OpenAPI specs and database schemas, instead of being recreated next to the still-present old rows (which violated the global unique index on `system_component.name` and rolled back the update). The same applies when an importer finds a component under a system it no longer resolves to (an alias moved between two systems). Moves no longer depend on the order the systems are loaded in.
- A component of a system deleted by onboarding can be recreated under another system in the same update: the onboarding result is saved before the importers run.
- A rename that takes over a former alias as the new system name now also carries the components over; two systems claiming parts of the same removed system are rejected as an ambiguous rename.
- A component moves to another system only when its name belongs there. A component that RHOS reports from the namespace of a system its name does not belong to, or from two namespaces, stays where it is and an ERROR is logged, instead of moving back and forth on every run.
- Saving a model no longer merges systems and teams that are already managed. A new REST API referenced by a new relation in another system was merged twice, and the update failed on `rest_api.created_at` being null.

## [17.3.2] - 2026-11-01

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.29.0 → 41.29.1 (patch)

## [17.3.1] - 2026-10-29

### Security
- Fix CVE-2026-94029 (SNYK-JAVA-ORGAPACHESSHD-21715425, resource exhaustion in the SFTP v6 `check-file-name` / `check-file-handle` extension of `org.apache.sshd:sshd-sftp` 2.19.0) by removing the dependency on `org.eclipse.jgit:org.eclipse.jgit.ssh.apache`, which pulled in `sshd-sftp` and `sshd-osgi`. The repositories are cloned over HTTPS, so the SSH transport is not needed; `org.eclipse.jgit` itself is unchanged.

## [17.3.0] - 2026-10-28

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.27.0 → 41.29.0 (minor)

## [17.2.0] - 2026-10-27

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.25.0 → 41.27.0 (minor)

## [17.1.0] - 2026-10-27

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.23.0 → 41.25.0 (minor)

## [17.0.0] - 2026-10-26

### Removed
- Remove the Confluence export and Reaction Observer integration; documentation generation is handled by the jEAP Doc Service.

## [16.2.0] - 2026-10-21

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.21.0 → 41.23.0 (minor)

## [16.1.2] - 2026-10-20

### Fixed
- A REST API listed in an OpenAPI spec both with and without a trailing slash no longer gains another duplicate
  with every upload. The OpenAPI importer created a new REST API for the variant without an exact match, and the
  next Grafana import, picking it as a loose match, renamed it into a copy of the other. Relations then spread
  over the copies, and a Grafana relation left on another copy than the one its Pact was linked to was reported
  as having no Pact. The importers now prefer the REST API with exactly the given path, and the OpenAPI importer
  treats a path differing only in a trailing slash or a path variable name as the same operation.

## [16.1.1] - 2026-10-20

### Fixed
- `/api/openapi/{component}/rest-apis` no longer returns an empty list after the scheduled model update. The
  model update's cleanup removed every REST API without a relation onto it, including the ones imported from an
  uploaded OpenAPI spec; it now keeps those.

## [16.1.0] - 2026-10-19

### Changed
- Revert the removal of the Confluence documentation generation and the Reaction Observer import (JEAP-7408).

## [15.14.0] - 2026-10-18

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.20.0 → 41.21.0 (minor)

## [15.13.0] - 2026-10-15

### Changed
- The deployment log importer now marks a component the deployment log still reports, but as undeployed from
  this environment, as `undeployed` instead of deleting it. It is removed only once the deployment log no
  longer reports it at all, and redeploying it clears the flag again.
- `GET /api/model`, `GET /api/model/{system}/relations`, `GET /api/model/rest-api-relation-without-pact` and
  `GET /api/model/system-components-without-open-api-spec` no longer mention an undeployed component or a
  relation to or from one; the docs API's `components`/`relations` leave the same two out. A consumer sees
  exactly the currently deployed architecture and needs no flag of its own to filter it - which is what lets
  the governance service's existing archrepo importer keep working unchanged: a component missing from a fetch
  that was present in the last one is already treated as deleted.
- The Confluence documentation generator no longer creates or updates a page for an undeployed component, and
  no longer draws it, or a relation to or from it, in a system's or a component's context diagram. Its page is
  taken by the next run's orphan cleanup, the same as before a component was ever tombstoned instead of
  deleted.

### Added
- A migration adds `undeployed` and `undeployed_at` columns to `system_component`.

## [15.12.0] - 2026-10-14

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.19.0 → 41.20.0 (minor)
- **org.sahli.asciidoc.confluence.publisher:asciidoc-confluence-publisher-client**: 0.35.0 → 0.36.0 (minor)

## [15.11.0] - 2026-10-12

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.18.1 → 41.19.0 (minor)

## [15.10.0] - 2026-10-11

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.17.1 → 41.18.1 (minor)

## [15.9.0] - 2026-10-07

### Dependencies
- **io.netty:netty-bom**: 4.2.18.Final → 4.2.19.Final (patch)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.14.0 → 41.17.1 (minor)

## [15.8.0] - 2026-10-01

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.13.0 → 41.14.0 (minor)

## [15.7.0] - 2026-10-01

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.10.0 → 41.13.0 (minor)
- **com.google.guava:guava**: 33.7.1-jre → 33.7.2-jre (patch)

## [15.6.0] - 2026-09-27

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.9.0 → 41.10.0 (minor)

## [13.5.1] - 2026-09-24

- Update documentation

## [13.5.0] - 2026-09-23

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.7.0 → 41.9.0 (minor)

## [13.4.2] - 2026-09-21

### Fixed
- Sonar issues

## [13.4.1] - 2026-09-21

### Fixed
- RHOS Prometheus/Grafana importer no longer aborts an entire query when one of several Grafana
  datasources is scoped (via prom-label-proxy) to a namespace different from the one being queried;
  such datasources are now skipped instead of causing a "conflicting label matcher" 400 error to
  fail the whole import.

## [13.4.0] - 2026-09-17

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.5.1 → 41.7.0 (minor)

## [13.3.0] - 2026-09-17

### Dependencies
- **com.nimbusds:nimbus-jose-jwt**: 10.9.1 → 10.10 (minor)

## [13.2.0] - 2026-09-16

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.3.0 → 41.5.1 (minor)

## [13.1.0] - 2026-09-15

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.1.0 → 41.3.0 (minor)

## [13.0.0] - 2026-09-13

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.11.0 → 41.1.0 (major)

## [12.9.1] - 2026-09-10

### Fixed
- A system is resolved by **name before alias**: `ArchitectureModel.findSystem` and the docs API's system
  resource matched a name and an alias in one pass and took the first hit, so where a system carried another
  system's name as an alias, the order the database happened to return decided which of the two answered. On
  one landscape that hid a system's messages from the generated documentation and published another system
  under its name. An alias now resolves a system only where no system carries the name, and
  `SystemsController` resolves through the model instead of keeping a matcher of its own.
- Creating a system validates its **aliases** the way it has always validated its name: an alias that is an
  existing system's name, one another system already carries, the name of the system being created, or one
  given twice in the same request is refused with a `400` naming the collision. Only the name was checked,
  which is how an alias colliding with a system's name could be created in the first place.
- `SystemRepository.findByNameOrAliasIgnoreCase` no longer fails where two systems carry the same alias: the
  alias lookup returns a list and the first match by name wins. As a single-result query it threw, so the
  docs API's message-type, artifact-index and component-artifact resources answered `500` on exactly the
  ambiguous data the validation above now refuses.

## [12.9.0] - 2026-09-09

### Dependencies
- **io.netty:netty-bom**: 4.2.17.Final → 4.2.18.Final (patch)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.9.2 → 40.11.0 (minor)

## [12.8.0] - 2026-09-07

### Added
- Provider states for the docs API in `jeap-archrepo-test`, so that the jEAP Doc Service's pacts can be
  verified against this service: five states covering all nine resources, the landscape they set up in
  `DocsApiPactStubs`, and `DocsApiPactStateCoverageTest`, which reads the routes off the controllers and fails
  when one of them has no state.
- `PactProviderTestBase` signs a bearer token per interaction and puts it in place of whatever bearer token a
  pact recorded - a token cannot be part of a contract, because one recorded when the consumer's test ran is
  expired by the time the verification replays it. The token carries the real
  `<system-name>_@architecture-model_#read` role, so the docs API's authorization is exercised rather than
  mocked. A request that carries no bearer token, or HTTP basic credentials, is left untouched.

### Changed
- The `pact-provider-test` profile runs the application on a **defined port** (`18899`) instead of a random
  one, because the JWKS URI the tokens are validated against has to name the port before the context starts. An
  instance whose build occupies it can override `server.port` on its own test class.

## [12.7.2] - 2026-09-06

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.9.0 → 40.9.2 (patch)

## [12.7.1] - 2026-09-04

### Fixed
- `AWSPrometheusProxy` no longer returns `null` when AMP answers without a body: the empty body is reported as
  the failed call it is, instead of surfacing as an unsuccessful-response error one frame later.

### Changed
- The AWS and RHOS system component importers update a component through the `Optional` the lookup returned
  instead of looking it up a second time and unwrapping it unguarded.

## [12.7.0] - 2026-09-04

### Fixed
- `GET /docs-api/message-types` no longer fails on PostgreSQL with `function lower(bytea) does not exist`.

### Changed
- Everything that touches the database is tested against a real PostgreSQL 17 container instead of against H2.
- The build - and an instance verifying pacts against `PactProviderTestBase` - now needs a running Docker daemon.

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.8.0 → 40.9.0 (minor)

## [12.6.1] - 2026-09-03

### Changed
- The `importers` element collections of relations and REST APIs are fetched lazily instead of eagerly, and
  `spring.jpa.properties.hibernate.default_batch_fetch_size` now defaults to `100`. Eager, an element collection
  on rows arriving through a collection is loaded one owning row at a time, and every read of the architecture
  model traverses all relations of all systems: `GET /docs-api/systems/{system}` spent seconds on thousands of
  single-row queries for a field its payload does not contain. No API payload changes.
- Every entity of the model is now on `@ToString(onlyExplicitlyIncluded = true)`, listing only the plain columns
  worth logging, so that **no `toString` can issue a database query**. It was not only `RestApi.importers`:
  `System` rendered all seven of its lazy collections, so one log line loaded the whole aggregate; the three
  graph entities rendered their `@Lob` blob; and `SystemComponentDatabaseSchema` read the name of a lazily
  loaded system. `AbstractRelation` and `SystemComponent` gained a `toString` of their own, so a logged relation
  or component now names itself instead of printing an identity hash.

## [12.6.0] - 2026-09-03

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.7.0 → 40.8.0 (minor)

## [12.5.0] - 2026-09-02

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.5.0 → 40.7.0 (minor)

## [12.4.0] - 2026-09-01

### Added
- Docs API: `GET /docs-api/message-types` lists every message type of the model with the versions it has, and
  `GET /docs-api/message-types/{system}/{message}/versions/{version}` serves one version with its key and value
  Avro schemas, their links into the message type registry and the compatibility it declares.

## [12.3.0] - 2026-08-28

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.4.0 → 40.5.0 (minor)

## [12.2.1] - 2026-08-28

### Fixed
- Exclude both AWS SDK Apache HTTP clients when using the URL connection client.

## [12.2.0] - 2026-08-28

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.2.0 → 40.4.0 (minor)

## [12.1.1] - 2026-08-26

### Fixed

- Exclude the AWS SDK Apache 5 HTTP client when using the URL connection client.

## [12.1.0] - 2026-08-26

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.1.0 → 40.2.0 (minor)

## [12.0.1] - 2026-08-25

### Fixed

- Resolved the open SonarQube findings across the service: a possible `NullPointerException` in
  `NonEmptyHostsCondition`, dedicated exception types instead of `RuntimeException` in the graph services and the
  semantic version parser, and the deprecated `asText()` and `@PactTestFor(port)` usages
- Code hygiene throughout: extracted duplicated literals, removed unused imports, locals and commented-out code,
  split an over-complex query method, and replaced `@ApiResponses` wrappers with repeatable annotations

## [12.0.0] - 2026-08-25

### Changed

- **BREAKING**: The default Basic Auth username for `/api/**` is no longer `api` - it is now `archrepo-admin`.
  Deployments that rely on the old default must either update the Jenkins/pipeline credential's username to
  `archrepo-admin`, or pin `archrepo.api.username: api` explicitly to keep the old value

## [11.1.0] - 2026-08-25

### Changed

- The Basic Auth username for the management/admin API is now configurable via `archrepo.api.username`, defaulting
  to `api` to stay backward compatible

## [11.0.0] - 2026-08-25

### Added

- New segregated read API `/docs-api` for the jEAP Doc Service: the system list, the per-system model export with
  components and relations, the message export, and the OpenAPI spec and database schema of a component
- Replication indexes `GET /docs-api/openapi-specs` and `GET /docs-api/database-schemas` listing every available
  artifact with its ETag, so a consumer reloads only what changed; every resource answers conditional requests
- Documentation: the repository now ships a `docs/` directory published to the jEAP documentation site

### Changed

- Read-only endpoints are annotated `@TransactionalReadReplica`, so an instance configured with a read replica
  routes them there
- `content_hash` on `open_api_spec` and `system_component_database_schema` (`V2_5_0`), backfilled once by the
  `V2_6_0` migration - a one-off pass over both tables on the first start of this version
- `jeap.security.oauth2.resourceserver.system-name` is now required - the docs API authorizes every resource
  with a semantic role, and semantic authorization is only active when the system name is configured, so the
  service does not start without it

### Fixed

- The server URL of an OpenAPI spec is now stored on the **first** push of a component as well; it was written
  only when an existing spec was updated, so a component's spec carried no server URL until its second push

## [10.1.0] - 2026-08-24

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.0.0 → 40.1.0 (minor)

## [10.0.0] - 2026-08-21

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 39.5.0 → 40.0.0 (major)

## [9.1.0] - 2026-08-19

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 39.0.1 → 39.5.0 (minor)
- **com.google.guava:guava**: 33.6.0-jre → 33.7.1-jre (minor)

## [9.0.0] - 2026-08-16

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 38.6.0 → 39.0.1 (major)

## [8.4.0] - 2026-08-13

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 38.3.0 → 38.6.0 (minor)

## [8.3.0] - 2026-08-11

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 38.1.0 → 38.3.0 (minor)

## [8.2.0] - 2026-08-06

### Added

- Add `GATEWAY` as a system component type, including migration of existing `*-gateway` components.

## [8.1.0] - 2026-08-06

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 38.0.1 → 38.1.0 (minor)

## [8.0.2] - 2026-08-05

### Dependencies
- **io.netty:netty-bom**: 4.2.16.Final → 4.2.17.Final (patch)

## [8.0.1] - 2026-08-02

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 38.0.0 → 38.0.1 (patch)

## [8.0.0] - 2026-07-29

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 37.6.0 → 38.0.0 (major)

## [7.13.0] - 2026-07-26

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 37.4.0 → 37.6.0 (minor)
- **org.eclipse.jgit:org.eclipse.jgit**: 7.7.0.202606012155-r → 7.7.1.202607240634-r (patch)
- **org.eclipse.jgit:org.eclipse.jgit.ssh.apache**: 7.7.0.202606012155-r → 7.7.1.202607240634-r (patch)

## [7.12.0] - 2026-07-23

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 37.2.0 → 37.4.0 (minor)

## [7.11.0] - 2026-07-22

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 37.0.0 → 37.2.0 (minor)

## [7.10.0] - 2026-07-20

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 36.10.0 → 37.0.0 (major)
- **WireMock**: org.wiremock:wiremock-standalone 3.13.2 → org.wiremock.integrations:wiremock-spring-boot-standalone 4.2.2

## [7.9.0] - 2026-07-20

### Changed

- Show graph type, subject, and optional variant in contextual Confluence graph headings.

## [7.8.0] - 2026-07-18

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 36.9.0 → 36.10.0 (minor)

## [7.7.4] - 2026-07-17

### Fixed

- Chain assertions in MessageGraphImporterTest to improve readability 

## [7.7.3] - 2026-07-16

### Fixed

- Improved hashCode and toString validation in Test

## [7.7.2] - 2026-07-16

### Fixed

- Cover content-based value semantics for serialized imported message graphs.

## [7.7.1] - 2026-07-16

### Fixed

- Resolve static analysis findings in reaction graph template rendering, imported graph value semantics, and persistence tests.

## [7.7.0] - 2026-07-15

### Added

- Add graph-local keyboard search with result navigation and graph/minimap highlighting.
- Add variant-aware node deep links across isolated Confluence macro frames.
- Add collapsible overview maps and accessible responsive controls.

### Changed

- Adapt reaction graph sizing and readable zoom to graph complexity.
- Improve resizing, lifecycle cleanup, and multi-graph isolation.
- Move the generated graph HTML, CSS, and JavaScript into maintainable classpath resource templates without using Thymeleaf.
- Normalize and deduplicate persisted message graph variants, remove stale source data, and enforce variant uniqueness.

## [7.6.0] - 2026-07-15

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 36.7.0 → 36.9.0 (minor)
- **org.sahli.asciidoc.confluence.publisher:asciidoc-confluence-publisher-client**: 0.34.0 → 0.35.0 (minor)

## [7.5.0] - 2026-07-14

### Changed

- Render reaction graphs as searchable, linked, theme-aware SVGs in Confluence using Viz.js with mouse zoom and panning.
- Remove server-side Graphviz rendering and PNG graph attachments.

## [7.4.0] - 2026-07-13

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 36.3.1 → 36.7.0 (minor)

## [7.3.0] - 2026-07-08

### Dependencies
- **io.netty:netty-bom**: 4.2.15.Final → 4.2.16.Final (patch)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 36.2.0 → 36.3.1 (minor)

## [7.2.0] - 2026-07-06

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 36.1.0 → 36.2.0 (minor)

## [7.1.0] - 2026-06-30

### Changed
- Enable GitHub access to message type registries without credentials

## [7.0.0] - 2026-06-30

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 35.11.1 → 36.1.0 (major)

## [6.5.0] - 2026-06-29

### Dependencies
- **com.nimbusds:nimbus-jose-jwt**: 10.5 → 10.9.1 (minor)
- **com.fasterxml.uuid:java-uuid-generator**: 5.1.0 → 5.2.0 (minor)
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 35.11.0 → 35.11.1 (patch)
- **org.eclipse.jgit:org.eclipse.jgit**: 7.6.0.202603022253-r → 7.7.0.202606012155-r (minor)
- **org.eclipse.jgit:org.eclipse.jgit.ssh.apache**: 7.6.0.202603022253-r → 7.7.0.202606012155-r (minor)
- **org.sahli.asciidoc.confluence.publisher:asciidoc-confluence-publisher-client**: 0.33.0 → 0.34.0 (minor)
- **org.sonarsource.scanner.maven:sonar-maven-plugin**: 5.1.0.4751 → 5.7.0.6970 (minor)

## [6.4.0] - 2026-06-23

### Changed

- Update parent from 35.6.0 to 35.11.0

## [6.3.0] - 2026-06-12

### Changed

- Update parent from 35.3.0 to 35.6.0

## [6.2.0] - 2026-06-08

### Changed

- Update asciidoc-confluence-publisher-client from 0.12.0 to 0.33.0
- Adapt Confluence integration to the new client API: use `ConfluenceRestV1Client`, pass the ancestor id to
  `getPageByTitle`, and set `notifyWatchers=false` on page/attachment updates
- Configure the documentation root page via `archrepo.documentation-generator.confluence.root-page-id` instead of
  `root-page-name` (v1 no longer supports looking up a page by title without an ancestor)

## [6.1.0] - 2026-06-04

### Changed

- Update parent from 35.0.0 to 35.3.0
- update org.eclipse.jgit from 7.5.0.202512021534-r to 7.6.0.202603022253-r
- update guava from 33.5.0-jre to 33.6.0-jre

## [6.0.0] - 2026-05-28

### Changed

- Official release with spring boot 4
- Fix NullPointerException in `ReactionNodeDto.toDot()` / `MessageNodeDto.toDot()` when graph JSON omits the
  `highlighted` or `partOfCluster` fields

## [4.30.0] - 2026-04-16

### Changed

- Update parent from 33.2.0 to 33.3.0

## [4.29.0] - 2026-04-13

### Changed

- Update parent from 33.1.1 to 33.2.0

## [4.28.0] - 2026-04-09

### Changed

- Update parent from 33.1.0 to 33.1.1

## [4.27.0] - 2026-04-09

### Changed

- Update parent from 33.0.0 to 33.1.0

## [4.26.0] - 2026-04-02

### Changed

- Update parent from 32.0.0 to 33.0.0

## [4.25.0] - 2026-03-31

### Changed

- Update parent from 31.5.0 to 32.0.0

## [4.24.0] - 2026-03-26

### Changed

- Update parent from 31.4.0 to 31.5.0

## [4.23.0] - 2026-03-23

### Changed

- Update parent from 31.0.0 to 31.4.0

## [4.22.0] - 2026-03-12

### Changed

- Update parent from 30.20.0 to 31.0.0
- adapted AddSenderSystemHeader.APPLICATION_NAME_HEADER to AddSenderSystemHeaderToRestClient.APPLICATION_NAME_HEADER

## [4.21.0] - 2026-03-11

### Changed

- Removed reaction graph controller used by the old GovDashboard

## [4.20.0] - 2026-03-10

### Changed

- Update parent from 30.19.0 to 30.20.0

## [4.19.0] - 2026-03-05

### Changed

- Update parent from 30.18.0 to 30.19.0

## [4.18.0] - 2026-03-02

### Changed

- Update parent from 30.16.0 to 30.18.0

## [4.17.2] - 2026-02-27

### Fixed

- Refactor OpenApiController to return ResponseEntity for OpenAPI spec retrieval and improve error handling

## [4.17.1] - 2026-02-24

### Fixed

- Add support for 'dev' environment mapping to 'd' stage in RHOS Grafana configuration

### Changed

- Update parent from 30.15.0 to 30.16.0

## [4.17.0] - 2026-01-28

### Changed

- Update parent from 30.14.0 to 30.15.0

## [4.16.0] - 2026-01-26

### Changed

- Update parent from 30.8.0 to 30.14.0

## [4.15.0] - 2026-01-19

### Changed

- Uploading an OpenAPI specification no longer creates a system component if none exists; the upload is ignored.

## [4.14.0] - 2026-01-15

### Changed

- Update parent from 30.7.0 to 30.8.0
- update org.eclipse.jgit from 7.3.0.202506031305-r to 7.5.0.202512021534-r
- update wiremock-standalone from 3.13.1 to 3.13.2
- update commons-io from 2.20.0 to 2.21.0

## [4.13.0] - 2026-01-07

### Changed

- Update parent from 30.6.0 to 30.7.0

## [4.12.1] - 2025-12-23

### Changed

- Adapt pact consumer test base for new reaction observer service endpoint

## [4.12.0] - 2025-12-23

### Changed

- Import reactions from the reaction observer service only for components producing reactions

## [4.11.0] - 2025-12-22

### Changed

- Update parent from 30.5.0 to 30.6.0

## [4.10.0] - 2025-12-19

### Changed

- Update parent from 30.4.0 to 30.5.0

## [4.9.0] - 2025-12-17

### Changed

- Update parent from 30.3.0 to 30.4.0

## [4.8.0] - 2025-12-16

### Changed

- Update parent from 30.2.0 to 30.3.0

## [4.7.0] - 2025-12-08

### Changed

- Update parent from 30.1.0 to 30.2.0
- Use the best matching path when merging pact urls with existing paths imported by grafana

## [4.6.0] - 2025-12-05

### Changed

- Update parent from 30.0.0 to 30.1.0

## [4.5.0] - 2025-12-03

### Changed

- Update parent from 29.4.0 to 30.0.0

## [4.4.0] - 2025-12-02

### Changed

- Update parent from 29.2.0 to 29.4.0

## [4.3.0] - 2025-11-28

### Changed

- Update parent from 28.3.0 to 29.2.0

## [4.2.0] - 2025-11-21

### Changed

- Fixed variant extraction logic. 
- Optimized exception handling for 404 status codes, when graphs are not found for a component. 

## [4.1.0] - 2025-11-19

### Changed

- Reaction nodes are getting now clustered by their component name.
- DB schemas for deleted compoents are now removed automatically.

## [4.0.0] - 2025-11-19

### Changed

- Remove CloudFoundry importer

## [3.2.0] - 2025-11-14

### Changed

- Update parent from 27.4.0 to 28.3.0

## [3.1.1] - 2025-11-10

### Changed

- Fix handle null dates in ReactionLastModifiedAtDto mapping.

## [3.1.0] - 2025-11-04

### Added

- Added new endpoint to retrieve last modified date of reactions for components.

## [3.0.0] - 2025-11-04

### Removed

- Removed reaction statistic importer and related APIs.
- Removed reaction statistics from confluence documentation. 

## [2.11.3] - 2025-10-24

### Fixed

- Fix link to message type registry repo for GitHub repositories

## [2.11.2] - 2025-10-15

### Fixed

- Added right ExampleObject to make ZAP scan happy

## [2.11.1] - 2025-10-13

### Changed

- Fixed java:S2093

## [2.11.0] - 2025-10-09

### Added

- Added image generation and upload to the confluence documentation for system and component centric graphs.

## [2.10.0] - 2025-10-08

### Added

- Added image generation and upload to the confluence documentation for message centric graphs.  

## [2.9.1] - 2025-10-06

### Changed

- Run ReactionsObservedStatisticsImporter after all other importers to avoid hibernate duplicate exceptions

## [2.9.0] - 2025-10-02

### Changed

- Add new endpoint to retrieve all database schemas versions

## [2.8.1] - 2025-09-29

### Changed

- Fixed hibernate mapping from column Bytea in database

## [2.8.0] - 2025-09-29

### Changed

- Update parent from 27.2.0 to 27.3.0

## [2.7.1] - 2025-09-22

### Fixed

- Fixed PACT Test GET request to /***/graphs/messages/ExistingEvent

## [2.6.0] - 2025-09-19

### Changed

- Update parent from 27.1.1 to 27.2.0

## [2.5.3] - 2025-09-18

### Changed

- Fix pact verification for the rest-api endpoint

## [2.5.2] - 2025-09-16

### Changed

- Do not render the database schema in the documentation if database schema is too large

## [2.5.1] - 2025-09-12

### Changed

- In the management REST API, only create a system if it does not already exist.

## [2.5.0] - 2025-09-11

### Changed

- Update parent from 26.76.0 to 27.1.1

## [2.4.0] - 2025-09-10

### Changed

- Allow configuring CredentialsProvider for authentication against different Git providers

## [2.3.0] - 2025-09-02

### Changed

- Update parent from 26.75.0 to 26.76.0

## [2.2.0] - 2025-09-01

### Changed

- Use new endpoint from Reaction Observer Service

## [2.1.1] - 2025-08-28

### Changed

- Added provider states for OpenAPI document upload OAuth2 user authorizations.

## [2.1.0] - 2025-08-28

### Changed

- The OpenAPI document endpoint now accepts a valid OAuth 2.0 Bearer token to authorize a document upload.
  (role: {system}_@openapidoc_#write).

## [2.0.0] - 2025-08-28

### Changed

- Environment awareness

## [1.33.0] - 2025-08-26

### Changed

- Update parent from 26.73.0 to 26.74.0

## [1.32.2] - 2025-08-20

### Added

- Fixed PACT provider state

## [1.32.1] - 2025-08-19

### Added

- Added pact provider state for rest-apis endpoint

## [1.32.0] - 2025-08-15

### Changed

- Update parent from 26.72.0 to 26.73.0

## [1.31.0] - 2025-08-12

### Added

- New rest controller to list all components with observed reactions

## [1.30.1] - 2025-08-05

### Changed

- Make Swagger UI display a file upload button for the OpenAPI spec upload endpoint

## [1.30.0] - 2025-08-05

### Changed

- Update parent from 26.71.0 to 26.72.0

## [1.29.1] - 2025-08-05

### Fixed

- Set correct content type annotation for OpenAPI to make the OpenAPI upload work in Swagger UI

## [1.29.0] - 2025-07-29

### Changed

- Make system name optional when uploading OpenAPI specs

## [1.28.0] - 2025-07-25

### Changed

- Update parent from 26.68.0 to 26.71.0

## [1.27.1] - 2025-07-11

### Changed

- Fixed the rendering of nullable columns in the database schemas diagrams

## [1.27.0] - 2025-07-11

### Changed

- Render documentation for uploaded database schemas

## [1.26.0] - 2025-07-10

### Changed

- OpenAPI/DB Schema Upload: Automatically create the associated system component and system if they don’t already exist

## [1.25.0] - 2025-07-08

### Changed

- Update parent from 26.67.0 to 26.68.0

## [1.24.0] - 2025-07-04

### Changed

- Update parent from 26.64.2 to 26.67.0
- update org.eclipse.jgit from 7.1.0.202411261347-r to 7.3.0.202506031305-r
- update wiremock-standalone from com.github.tomakehurst:wiremock-jre8-standalone 2.35.2 to org.wiremock:wiremock-standalone 3.13.1
- update commons-io from 2.18.0 to 2.19.0
- update guava from 33.3.1-jre to 33.4.8-jre

## [1.23.0] - 2025-07-03

- Remove 'system' Attribute in CreateOrUpdateDatabaseSchema

## [1.22.1] - 2025-06-26

### Bugfixes

- Use sonar-maven-plugin 5.1.0.4751 to fix SonarQube analysis

## [1.22.0] - 2025-06-25

### Changed

- Added support for associating system components with database schemas

## [1.21.0] - 2025-06-24

### Changed

- Added support for reactions containing 2+ actions
- Improved rendering of reaction statistics
- Update parent from 26.63.0 to 26.64.2

## [1.20.0] - 2025-06-19

### Changed

- Update parent from 26.61.0 to 26.63.0

## [1.19.0] - 2025-06-17

### Changed

- Update parent from 26.59.0 to 26.61.0

## [1.18.0] - 2025-06-16

### Changed

- Update parent from 26.57.0 to 26.59.0

## [1.17.0] - 2025-06-13

### Changed

- Update parent from 26.55.0 to 26.57.0

## [1.16.1] - 2025-06-10

### Changed

- Fixing a bug that avoided model update after a parent upgrade

## [1.16.0] - 2025-06-06

### Changed

- Update parent from 26.54.0 to 26.55.0

## [1.15.1] - 2025-06-04

### Changed

- Manually setting commons-beanutils to 1.11.0 as previous versions contain a vulnerability

## [1.15.0] - 2025-06-03

### Changed

- Added support for statistics from jEAP Reaction Observer Service
- Update parent from 26.43.2 to 26.54.0

## [1.14.0] - 2025-04-15

### Changed

- Update parent from 26.43.1 to 26.43.2

## [1.13.0] - 2025-04-09

### Changed

- Update parent from 26.42.0 to 26.43.1
- Remove usage of com.google.common.eventbus.EventBus

## [1.12.0] - 2025-04-01

### Changed

- Update parent from 26.33.0 to 26.42.0

## [1.11.0] - 2025-03-06

### Changed

- Update parent from 26.24.2 to 26.33.0

## [1.10.0] - 2025-02-18

### Changed

- Prepare repository for Open Source distribution

## [1.9.0] - 2025-02-13

### Changed

- Update parent from 26.23.0 to 26.24.2
- Disable license plugins for service instances

## [1.8.0] - 2025-02-10

### Changed

- Update parent from 26.22.0 to 26.23.0

## [1.7.1] - 2025-01-14

### Changed

- Added jeap-archrepo-test as test dependency to jeap-archrepo-instance as this dependency should be used by
  archrepo instances to implement pact tests. 

## [1.7.0] - 2025-01-13

### Changed

- Added the module jeap-archrepo-instance which will instantiate an architecture repository instance when used as parent project.

## [1.6.0] - 2025-01-06

### Changed

- OpenAPI Spec Upload: parse file content to retrieve defined paths

## [1.5.1] - 2025-01-06

### Added
- Added a new Pact provider state to support Pact tests with the governance dashboard as a new Pact consumer.
- Upgraded to latest jeap parent 26.22.0.

## [1.5.0] - 2024-12-20

### Added

- Added PACT test base classes to be executed by archrepo instances.

## [1.4.0] - 2024-12-19

### Changed

- Update parent from 26.17.0 to 26.21.1

## [1.3.1] - 2024-12-16

### Added
- The possibility to have no PactBroker or no Message contract configuration.

## [1.3.0] - 2024-12-13

### Added
- Added an endpoint for the retrieval of the API documentation versions of all system components.

## [1.2.1] - 2024-12-12

### Fixed
- configure dependency to rhos importer in web pom and service pom

### Added
- The possibility to have no CloudFoundry or no RHOS configuration, AWS is already conditional

## [1.2.0] - 2024-12-11

### Added
- The possibility to import metrics from RHOS Grafana

## [1.1.0] - 2024-11-28

### Changed
- Configure default properties for the application

## [1.0.0] - 2024-11-28

### Added
- Initial revision imported from applicationplatform-archrepo-service
