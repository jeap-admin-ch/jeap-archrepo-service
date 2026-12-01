# MCP server

The optional module `jeap-archrepo-mcp` lets AI agents search and read the systems and components of the
architecture model via the [Model Context Protocol](https://modelcontextprotocol.io) (MCP). It builds on the
[jEAP MCP starter](https://github.com/jeap-admin-ch/jeap-spring-boot-mcp-starter), which provides the MCP endpoint
(Spring AI, `SYNC`, `STATELESS`, Streamable HTTP), OAuth2 authentication, execution limits, a stable error contract
and metrics.

The MCP endpoint is an addition to the REST APIs: neither `/api/**` nor the [docs API](docs-api.md) is changed by
the module.

## Tools

| Tool            | Purpose                                                                                     |
| --------------- | ------------------------------------------------------------------------------------------- |
| `find_systems`  | Search the systems by name, alias, description, team or component name, paginated            |
| `get_system`    | One system with its owning team and its deployed components                                 |
| `get_component` | One component with its type, system, owning team, source and when that source last saw it   |

All tools are read-only and report what the model holds after the last update - see
[Ids, sources and freshness](#ids-sources-and-freshness). Undeployed components are never returned: they are kept in
the model for housekeeping only, like everywhere else a reader sees the model.

### `find_systems`

| Parameter       | Description                                                                                  |
| --------------- | -------------------------------------------------------------------------------------------- |
| `query`         | Text to search for in the name, the aliases and the description of the systems               |
| `team`          | Name, or part of it, of the team owning the system or one of its deployed components         |
| `componentName` | Name, or part of it, of one of the system's deployed components                              |
| `offset`        | Number of entries to skip, default `0`                                                       |
| `limit`         | Maximum number of entries, `1`-`200`, default `50`                                           |

All parameters are optional. The filters are case-insensitive substring matches and are combined with AND; without
any filter, every system is listed. The result is a page `{items, total, offset, limit, nextOffset, source}`,
ordered by system name (ignoring case); while `nextOffset` is set, calling again with `offset = nextOffset` returns
the next page.

```json
{
  "items": [
    {
      "id": "4f0c2a1e-8b7d-4c35-9a52-0d6c3e8f1b27",
      "name": "jme",
      "description": "jEAP microservice examples",
      "aliases": ["jme-examples"],
      "ownerTeam": "team-blue",
      "componentCount": 12
    }
  ],
  "total": 1,
  "offset": 0,
  "limit": 50,
  "nextOffset": null,
  "source": {
    "name": "archrepo",
    "retrievedAt": "2026-12-01T10:15:30.001+01:00",
    "modelUpdatedAt": "2026-12-01T01:35:12.840+01:00"
  }
}
```

`componentCount` counts the deployed components only.

### `get_system`

| Parameter | Required | Description                                                                                             |
| --------- | -------- | ------------------------------------------------------------------------------------------------------- |
| `system`  | yes      | Id, name or alias of the system; names and aliases are matched ignoring case, and a name wins over another system's alias |

The system is resolved like everywhere else in the arch repo: by name, and by an alias only where no system carries
that name - names and aliases share one namespace.

```json
{
  "id": "4f0c2a1e-8b7d-4c35-9a52-0d6c3e8f1b27",
  "name": "jme",
  "description": "jEAP microservice examples",
  "aliases": ["jme-examples"],
  "confluenceLink": "https://confluence.example.ch/display/JME",
  "ownerTeam": {
    "name": "team-blue",
    "contactAddress": "team-blue@example.ch",
    "jiraLink": "https://jira.example.ch/projects/JME",
    "confluenceLink": "https://confluence.example.ch/display/BLUE"
  },
  "components": [
    {
      "id": "9b1d6c0e-2f4a-4e8b-b1c7-5a3d2e9f0c11",
      "name": "jme-order-service",
      "type": "BACKEND_SERVICE",
      "description": "Takes the orders",
      "ownerTeam": "team-blue",
      "importer": "GRAFANA",
      "lastSeen": "2026-12-01T01:35:09.112+01:00"
    }
  ],
  "source": {"name": "archrepo", "retrievedAt": "2026-12-01T10:15:30.001+01:00", "modelUpdatedAt": "2026-12-01T01:35:12.840+01:00"}
}
```

`components` are the deployed components, ordered by name. `type` is one of `BACKEND_SERVICE`, `FRONTEND`,
`GATEWAY`, `MOBILE_APP`, `SELF_CONTAINED_SYSTEM` and `UNKNOWN`. Relations, interfaces and data models are not part
of the result.

### `get_component`

| Parameter   | Required | Description                                                                                    |
| ----------- | -------- | ---------------------------------------------------------------------------------------------- |
| `component` | yes      | Id or name of the component; names are unique across all systems and matched ignoring case    |
| `system`    | no       | Id, name or alias of the system the component must belong to                                   |

```json
{
  "id": "9b1d6c0e-2f4a-4e8b-b1c7-5a3d2e9f0c11",
  "name": "jme-order-service",
  "type": "BACKEND_SERVICE",
  "description": "Takes the orders",
  "system": {"id": "4f0c2a1e-8b7d-4c35-9a52-0d6c3e8f1b27", "name": "jme"},
  "ownerTeam": {
    "name": "team-blue",
    "contactAddress": "team-blue@example.ch",
    "jiraLink": "https://jira.example.ch/projects/JME",
    "confluenceLink": "https://confluence.example.ch/display/BLUE"
  },
  "importer": "GRAFANA",
  "createdAt": "2025-03-14T08:02:51.004+01:00",
  "lastSeen": "2026-12-01T01:35:09.112+01:00",
  "source": {"name": "archrepo", "retrievedAt": "2026-12-01T10:15:30.001+01:00", "modelUpdatedAt": "2026-12-01T01:35:12.840+01:00"}
}
```

### Ids, sources and freshness

**Ids.** Every system and component carries the `id` under which the arch repo stores it, next to its `name`. Each
tool accepts the id wherever it accepts the name, so an agent can keep working with an id it got from an earlier
call.

- A component keeps its id while it exists, also when it moves to another system - after a rename of its system or
  an alias moved to another system.
- A system keeps its id while it exists, including a rename that only changes the case of its name. A real rename in
  the configuration removes the system and creates a new one with a new id; its components move to the new system
  and keep their ids (see [Configuration](configuration.md)).
- A component removed from the model and imported again later, or a system removed from the configuration and
  declared again, gets a new id.
- Ids are per instance: two instances - for example one per environment - have different ids for the same
  component. Use the names, which are unique, to correlate elements across instances.

**Sources.** `importer` names the source that last imported or saw a component: `DEPLOYMENT_LOG` for the deployment
log, `GRAFANA` for the runtime metrics (Prometheus on AWS or RHOS), and so on. Live metrics win over the deployment
log, so a component that both see is attributed to `GRAFANA` - see [Importers](importers.md). Systems and teams
come from the configuration of the instance - see [Configuration](configuration.md).

**Freshness.** `lastSeen` is when the component's source last saw it. Every result carries a `source` with

| Field            | Meaning                                                                                                         |
| ---------------- | --------------------------------------------------------------------------------------------------------------- |
| `name`           | Name of the instance (its MCP server name), so an organisation running several instances can tell them apart   |
| `retrievedAt`    | When the data was read                                                                                          |
| `modelUpdatedAt` | When the scheduled model update last completed, i.e. when all importers last brought the model up to date; `null` before the first update |

### Errors

A failed call is an MCP tool result with `isError: true` and a structured `{code, message}`. The message is meant
for the agent to correct its call, e.g. it points to `find_systems` for an unknown system.

| Code                  | Meaning                                                                                       |
| --------------------- | --------------------------------------------------------------------------------------------- |
| `INVALID_PARAMETER`   | A parameter is missing, blank, longer than 255 characters, contains control characters or is out of range |
| `SYSTEM_NOT_FOUND`    | No system with this id, name or alias                                                         |
| `COMPONENT_NOT_FOUND` | No deployed component with this id or name (in this system)                                   |
| `SOURCE_UNAVAILABLE`  | The architecture model could not be read from the database; the call can be retried later    |

In addition, the codes of the jEAP MCP starter can occur: `FORBIDDEN`, `TIMEOUT`, `CAPACITY_EXCEEDED`,
`RESULT_TOO_LARGE` and `INTERNAL_ERROR` (with a correlation id for the log).

## Security

### Open by default

For now the tools are **open to every caller**: the module sets `jeap.mcp.security.anonymous-access` of the jEAP MCP
starter to `true`, so a request without a token reaches the endpoint, and every tool permits it. No authorization
server, role or sign-in is needed to use them. They expose no more than `GET /api/model` and `GET /api/model/export`
already do without authentication - systems, components, teams with their contact addresses - see
[Security](security.md#http-basic-on-api).

Even so:

- A token that is present is still validated: an expired token, or one of an unknown issuer, key or audience, is
  rejected with `401`.
- Opening the MCP endpoint opens nothing else. The [docs API](docs-api.md) keeps requiring its role, `/api/**` its
  basic credentials.
- The protected resource metadata stays published at `/.well-known/oauth-protected-resource`, and
  `jeap.mcp.security.resource-uri` stays required: the starter requires it on every OAuth2 resource server, which
  the arch repo always is.

### Requiring the role

Set `jeap.mcp.security.anonymous-access: false` to switch authentication on. The same property decides both whether a
request without a token reaches the endpoint and whether the tools permit every caller, so the two cannot disagree.
Then:

- **Authentication**: the MCP endpoint is an OAuth2 resource server on a filter chain of its own, ordered between
  the basic-auth chain of `/api/**` and the jEAP chain serving everything else - see [Security](security.md).
  Requests without a valid bearer token are answered with `401` and a `WWW-Authenticate` header pointing to the
  protected resource metadata at `/.well-known/oauth-protected-resource`, from which an MCP client learns where to
  obtain a token. Issuer, signature, expiry and audience of the token are checked. The HTTP basic credentials of
  `/api/**` are not accepted.
- **Function authorization**: all tools require the semantic role `<system-name>_@architecture-model_#read`, the
  role of the [docs API](docs-api.md), where `<system-name>` is `jeap.security.oauth2.resourceserver.system-name`
  of the instance. The module fails the startup if no system name is configured.
- `tools/list` only requires authentication, so a caller without the role sees the tool names and descriptions but
  cannot call them. The descriptions contain nothing confidential.

Either way there is deliberately **no data authorization** per system: like the docs API, every caller allowed to call
the tools may read the whole model. The starter does not log tool parameters or results.

## Setting up an instance

1. Add the module next to `jeap-archrepo-web` (or `jeap-archrepo-instance`), with the same version:

   ```xml
   <dependency>
       <groupId>ch.admin.bit.jeap</groupId>
       <artifactId>jeap-archrepo-mcp</artifactId>
       <version>${jeap-archrepo.version}</version>
   </dependency>
   ```

2. Set the external URL of the MCP endpoint. The instance already is a jEAP OAuth2 resource server with a system
   name, which the docs API requires anyway:

   ```yaml
   jeap:
     security:
       oauth2:
         resourceserver:
           system-name: my-system               # system part of the role my-system_@architecture-model_#read
           authorization-server:
             issuer: https://keycloak.example.ch/realms/my-realm
     mcp:
       security:
         resource-uri: https://archrepo.example.ch/my-archrepo-service/mcp
   ```

   `resource-uri` must be **exactly** the URL the MCP clients connect to, including the servlet context path: it is
   published as the `resource` of the protected resource metadata, and MCP clients compare the two.

3. Route the MCP endpoint and the metadata to the instance. Under a context path these are
   `/<context-path>/mcp` and `/<context-path>/.well-known/oauth-protected-resource`. Per-client rate limits belong to
   the ingress or API gateway (see the jEAP MCP starter) - all the more while the tools are open.

That is all while the tools are [open](#open-by-default). To [require the role](#requiring-the-role) instead:

4. Set `jeap.mcp.security.anonymous-access: false`.

5. In the authorization server, give the users or clients of the agents the role
   `<system-name>_@architecture-model_#read`, and provide a client the MCP clients can sign in with - depending on
   the client, a pre-registered public client or dynamic client registration. Tokens must carry the instance's
   resource id in their audience (default: `spring.application.name`, see the jEAP security starter for
   `resource-id` and audience validation).

6. Make sure the instance sees the external scheme and host: the `resource_metadata` URL of the `401` challenge is
   built from the incoming request, so behind a reverse proxy the forwarded headers have to be honoured
   (`server.forward-headers-strategy`, which Spring Boot only enables by itself on Kubernetes and the cloud
   platforms it detects).

### Defaults

The module contributes the following defaults with the lowest precedence; an instance can override each of them.

| Property                                                       | Default              |
| -------------------------------------------------------------- | -------------------- |
| `spring.ai.mcp.server.name`                                    | `archrepo`           |
| `spring.ai.mcp.server.type`                                    | `SYNC`               |
| `spring.ai.mcp.server.protocol`                                | `STATELESS`          |
| `spring.ai.mcp.server.stateless.mcp-endpoint`                  | `/mcp`               |
| `spring.ai.mcp.server.capabilities.resource/prompt/completion` | `false` (only tools) |
| `jeap.mcp.security.anonymous-access`                           | `true` (open, see [Security](#security)) |
| `jeap.mcp.tools.find_systems.timeout`                          | `10s`                |
| `jeap.mcp.tools.get_system.timeout`                            | `5s`                 |
| `jeap.mcp.tools.get_component.timeout`                         | `5s`                 |
| `jeap.mcp.limits.max-concurrent-calls`                         | `4`                  |
| `jeap.mcp.tools.find_systems.max-concurrent-calls`             | `2`                  |
| `jeap.archrepo.mcp.query-timeout-seconds`                      | `4`                  |

`spring.ai.mcp.server.name` is also returned as `source.name`. The execution limits (`jeap.mcp.limits.*`,
`jeap.mcp.tools.<name>.*`) are described in the jEAP MCP starter.

### Protecting the database

Every tool call holds a database connection while it runs, from the same pool
(`spring.datasource.hikari.maximum-pool-size`, 10 by default) the REST APIs use, and of which the model update holds
one for the whole import. The defaults above therefore keep agents from taking up that pool:

- At most 4 tool calls run at the same time per instance, at most 2 of them `find_systems`; further calls are
  rejected immediately with `CAPACITY_EXCEEDED` and can be retried. Raise the limits only together with the pool
  size.
- The queries of a tool call run with a transaction timeout of `jeap.archrepo.mcp.query-timeout-seconds`, which
  becomes the statement timeout: the database cancels a slow query itself, instead of letting it run on, holding its
  connection, after the starter has given up on the call at the tool timeout. Keep it below the tool timeouts. A
  cancelled query is reported as `TIMEOUT`.
- Like the docs API, every tool assembles the model from the systems and their components, so its cost grows with
  the landscape. The queries are read-replica transactions: with a read replica configured
  (`jeap.datasource.replica.enabled`, see [Security](security.md#read-replicas)), they run on the replica instead of
  the primary database.

## Connecting a client

The endpoint is a Streamable HTTP MCP server at `https://<host>/<context-path>/mcp`. While the tools are open, a
client connects without signing in; with the role required, it signs in through the OAuth flow it discovers from the
`401` response. For example:

```bash
# Claude Code
claude mcp add --transport http archrepo https://archrepo.example.ch/my-archrepo-service/mcp

# GitHub Copilot CLI
copilot mcp add --transport http archrepo https://archrepo.example.ch/my-archrepo-service/mcp
```

For the GitHub Copilot plugin of the JetBrains IDEs and VS Code, add the server to `mcp.json`:

```json
{
  "servers": {
    "archrepo": {
      "type": "http",
      "url": "https://archrepo.example.ch/my-archrepo-service/mcp"
    }
  }
}
```

The client versions tested end to end against a deployed instance are listed here once the instance has been
rolled out.

## Adding the server to an agent marketplace

An agent marketplace distributes MCP servers and skills as versioned plugins, so the users of an organisation install
the server with one command instead of configuring its URL themselves, and get updates in place. The
[jEAP Agent Marketplace](https://github.com/jeap-admin-ch/jeap-agent-marketplace) is one: a single repository
serving GitHub Copilot CLI, Claude Code and OpenAI Codex CLI (and OpenCode through an npm package). Its
[maintainer documentation](https://github.com/jeap-admin-ch/jeap-agent-marketplace/blob/main/docs/maintaining.md)
describes the layout and the release process; the following is what an Architecture Repository plugin needs.

The URL of the MCP server is specific to an instance. A marketplace therefore offers the server of the instance its
users work with - the organisation's own marketplace, or one plugin per instance in a shared one - rather than the
library shipping a plugin.

1. Create a plugin directory, e.g. `plugins/archrepo/`, with the MCP server configuration for Copilot and Claude
   Code in `.mcp.json`:

   ```json
   {
     "mcpServers": {
       "archrepo": {
         "type": "http",
         "url": "https://archrepo.example.ch/my-archrepo-service/mcp"
       }
     }
   }
   ```

   and for Codex the same content in `.codex-mcp.json`, which the Codex plugin manifest `.codex-plugin/plugin.json`
   references with `"mcpServers": "./.codex-mcp.json"`.

2. Add the plugin manifests (`.claude-plugin/plugin.json` for Copilot and Claude Code, `.codex-plugin/plugin.json`
   for Codex) with name, version and a description, and a `README.md` saying what the server offers - and, once the
   instance requires the role, which role a user needs (`<system-name>_@architecture-model_#read`). For OpenCode,
   the plugin registers the server at runtime instead (`.opencode-plugin/index.ts`), as the `jeap-dev-toolkit`
   plugin does.

3. Register the plugin in **both** marketplace manifests: in `.claude-plugin/marketplace.json` (Copilot and Claude
   Code) with an entry in `plugins` such as

   ```json
   {
     "name": "archrepo",
     "description": "Architecture Repository: search and read the systems and components of the application landscape.",
     "version": "1.0.0",
     "source": "./plugins/archrepo"
   }
   ```

   and the corresponding entry in `.agents/plugins/marketplace.json` (Codex), as described in the maintainer
   documentation.

4. Release it like any plugin of the marketplace: the version in the plugin manifests and in the marketplace entry
   in lockstep, and a changelog entry.

The users then install it in their agent, e.g. `copilot plugin install archrepo@<marketplace>` or
`/plugin install archrepo@<marketplace>` in Claude Code. While the tools are open, the server works right away, like
the public jEAP MCP server of the `jeap-dev-toolkit` plugin. Once the instance requires the role, the plugin needs no
change: on the first call the agent starts the OAuth flow it discovers from the `401` response, and a user without
the role gets `FORBIDDEN` from every tool.

## Testing

The integration tests run the module the way an AI client uses it: over HTTP, with the MCP client and the signed
tokens of `jeap-spring-boot-mcp-starter-test`, against PostgreSQL, and under a servlet context path. They cover what
only the assembled application shows, in both access modes:

| Test                           | Covers                                                                                           |
| ------------------------------ | ------------------------------------------------------------------------------------------------ |
| `ArchRepoMcpToolsIT`           | Tool schemas, reading the model inside the tool call, the results, the error contract, the defaults |
| `ArchRepoMcpOpenAccessIT`      | The default: calls without a token, a present token still validated, nothing else opened          |
| `ArchRepoMcpProtectedAccessIT` | `anonymous-access: false`: token validation, the OAuth challenge and metadata, the role, `/api/**` and the docs API next to the MCP endpoint |

The tool logic itself is covered by unit tests.

## Related

- [Security](security.md) - the filter chains and the semantic roles
- [Docs API](docs-api.md) - the REST API reading the same model with the same role
- [Configuration](configuration.md) - where the properties live
- [Importers](importers.md) - the sources behind `importer` and `lastSeen`
- [Getting started](getting-started.md) - the minimal instance configuration
