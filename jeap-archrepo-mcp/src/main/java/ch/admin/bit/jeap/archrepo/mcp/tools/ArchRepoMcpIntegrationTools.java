package ch.admin.bit.jeap.archrepo.mcp.tools;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import static ch.admin.bit.jeap.archrepo.mcp.tools.ToolCalls.fromSource;

/**
 * MCP tools reading how the systems and components of the architecture model integrate: their dependencies, their
 * interfaces and their published data models. Authorized like the other tools, see {@link McpToolAccess}.
 * <p>
 * While the tools are open, {@code get_data_models} serves database table structures to every caller, which the REST
 * APIs only serve with a role ({@code /external-api/dbschemas}, the docs API). That is a deliberate team decision; the
 * REST APIs stay as they are.
 */
@Component
@McpToolAccess
@RequiredArgsConstructor
public class ArchRepoMcpIntegrationTools {

    public static final String GET_DEPENDENCIES = "get_dependencies";
    public static final String GET_INTERFACES = "get_interfaces";
    public static final String GET_DATA_MODELS = "get_data_models";

    static final int DEFAULT_LIMIT = 50;
    static final int MAX_LIMIT = 200;
    static final int DATA_MODELS_DEFAULT_LIMIT = 20;
    static final int DATA_MODELS_MAX_LIMIT = 100;

    private static final String SYSTEM_DESCRIPTION = """
            Id (UUID), name or alias of the system the result is about, standing for all its deployed components. \
            Pass exactly one of system and component.""";
    private static final String COMPONENT_DESCRIPTION = """
            Id (UUID) or name of the component the result is about. Pass exactly one of system and component.""";
    private static final String OFFSET_DESCRIPTION = "Number of entries to skip. Default 0.";
    private static final String PAGING = """
             The result is paginated: total is the number of all matching entries; while nextOffset is set, call \
            again with offset=nextOffset to get the next page. subject is the system or component the result is \
            about, as it was resolved.""";

    private final DependencyQueries dependencyQueries;
    private final InterfaceQueries interfaceQueries;
    private final DataModelQueries dataModelQueries;

    @McpTool(name = GET_DEPENDENCIES, title = "Get dependencies",
            description = """
                    Returns the incoming and outgoing dependencies of a system or a component: who calls whose REST \
                    API, who consumes whose events and who sends commands to whom. Every entry has its type \
                    (REST_API, EVENT or COMMAND), a direction seen from the subject and the two sides with stable \
                    ids. The consumer is always the side that depends and the provider the side depended upon: \
                    a REST client (role CLIENT) on the server (SERVER), an event consumer (CONSUMER) on the \
                    publisher (PUBLISHER), a command sender (SENDER) on the receiver (RECEIVER). direction is \
                    OUTGOING if the subject depends on the other side, INCOMING if the other side depends on the \
                    subject, and INTERNAL between two components of the system asked about. A side whose name is no \
                    component of the landscape has no id. REST dependencies name the endpoint, the Pact verifying \
                    them if any and when they were last seen; event and command dependencies name the message type. \
                    Only current dependencies are returned. Entries are ordered by type, direction, consumer, \
                    provider and endpoint or message type.""" + PAGING,
            annotations = @McpTool.McpAnnotations(title = "Get dependencies", readOnlyHint = true,
                    destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @SuppressWarnings("java:S107")
    public SubjectPage<Dependency> getDependencies(
            @McpToolParam(required = false, description = SYSTEM_DESCRIPTION)
            String system,
            @McpToolParam(required = false, description = COMPONENT_DESCRIPTION)
            String component,
            @McpToolParam(required = false, description = """
                    Only dependencies in this direction: OUTGOING (the subject depends on the other side), INCOMING \
                    (the other side depends on the subject) or INTERNAL (within the system asked about).""")
            Direction direction,
            @McpToolParam(required = false, description = "Only dependencies through this kind of interface: REST_API, EVENT or COMMAND.")
            InterfaceType type,
            @McpToolParam(required = false, description = OFFSET_DESCRIPTION)
            Integer offset,
            @McpToolParam(required = false, description = "Maximum number of entries to return, 1 to " + MAX_LIMIT
                    + ". Default " + DEFAULT_LIMIT + ".")
            Integer limit) {
        String systemRef = ToolParameters.optional("system", system);
        String componentRef = ToolParameters.optional("component", component);
        ToolParameters.requireExactlyOneSubject(systemRef, componentRef);
        long firstEntry = ToolParameters.offset(offset);
        int maxEntries = ToolParameters.limit(limit, DEFAULT_LIMIT, MAX_LIMIT);
        return fromSource(() -> dependencyQueries.getDependencies(systemRef, componentRef, direction, type,
                firstEntry, maxEntries));
    }

    @McpTool(name = GET_INTERFACES, title = "Get interfaces",
            description = """
                    Returns the REST, event and command interfaces of a system or a component. REST_API entries are \
                    the endpoints the subject provides, with method, path, the providing component and the OpenAPI \
                    spec it pushed (version and server URL) if any. EVENT and COMMAND entries are the message types \
                    the subject's components have a contract with, or that the system asked about defines: name, \
                    defining system, topic, scope, description and links, and per participating component its role \
                    (PUBLISHER or CONSUMER of an event, SENDER or RECEIVER of a command) and the versions its \
                    contract covers. Everything has a stable id. Entries are ordered by type (REST_API, EVENT, \
                    COMMAND), then by provider and path or by name. Use get_dependencies for who depends on whom, \
                    get_data_models for the payload schemas.""" + PAGING,
            annotations = @McpTool.McpAnnotations(title = "Get interfaces", readOnlyHint = true,
                    destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public SubjectPage<InterfaceEntry> getInterfaces(
            @McpToolParam(required = false, description = SYSTEM_DESCRIPTION)
            String system,
            @McpToolParam(required = false, description = COMPONENT_DESCRIPTION)
            String component,
            @McpToolParam(required = false, description = "Only interfaces of this kind: REST_API, EVENT or COMMAND.")
            InterfaceType type,
            @McpToolParam(required = false, description = OFFSET_DESCRIPTION)
            Integer offset,
            @McpToolParam(required = false, description = "Maximum number of entries to return, 1 to " + MAX_LIMIT
                    + ". Default " + DEFAULT_LIMIT + ".")
            Integer limit) {
        String systemRef = ToolParameters.optional("system", system);
        String componentRef = ToolParameters.optional("component", component);
        ToolParameters.requireExactlyOneSubject(systemRef, componentRef);
        long firstEntry = ToolParameters.offset(offset);
        int maxEntries = ToolParameters.limit(limit, DEFAULT_LIMIT, MAX_LIMIT);
        return fromSource(() -> interfaceQueries.getInterfaces(systemRef, componentRef, type, firstEntry, maxEntries));
    }

    @McpTool(name = GET_DATA_MODELS, title = "Get data models",
            description = """
                    Returns the published data models of a system or a component: the tables of the database \
                    schemas its components published (DATABASE_TABLE), and the payload schemas of the events and \
                    commands its components have a contract with or that the system asked about defines \
                    (MESSAGE_SCHEMA). A table has its columns, primary key and foreign keys. Tables that are the \
                    partitions of one table - same columns and primary key, names differing only in a last segment \
                    of digits such as _2024 or _p3 - are reduced to one entry named <name>_* (or to the partitioned \
                    table itself where the schema has it), with partitions saying how many tables it stands for and \
                    their range; the tables of Flyway and ShedLock are left out. A message schema lists the \
                    relevant versions: those the contracts of the subject's components cover, and all versions of a \
                    message type the system asked about defines, each with the names and links of its key and value \
                    Avro schemas, not the schemas themselves. databaseSchemas summarises every database schema on \
                    each page (name, version, table count). Entries are ordered by type, then by component and \
                    table or by message type.""" + PAGING,
            annotations = @McpTool.McpAnnotations(title = "Get data models", readOnlyHint = true,
                    destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @SuppressWarnings("java:S107")
    public DataModelPage getDataModels(
            @McpToolParam(required = false, description = SYSTEM_DESCRIPTION)
            String system,
            @McpToolParam(required = false, description = COMPONENT_DESCRIPTION)
            String component,
            @McpToolParam(required = false, description = "Only data models of this kind: DATABASE_TABLE or MESSAGE_SCHEMA.")
            DataModelType type,
            @McpToolParam(required = false, description = """
                    Only tables and message types whose name contains this text, ignoring case.""")
            String name,
            @McpToolParam(required = false, description = OFFSET_DESCRIPTION)
            Integer offset,
            @McpToolParam(required = false, description = "Maximum number of entries to return, 1 to "
                    + DATA_MODELS_MAX_LIMIT + ". Default " + DATA_MODELS_DEFAULT_LIMIT + ".")
            Integer limit) {
        String systemRef = ToolParameters.optional("system", system);
        String componentRef = ToolParameters.optional("component", component);
        ToolParameters.requireExactlyOneSubject(systemRef, componentRef);
        String namePart = ToolParameters.optional("name", name);
        long firstEntry = ToolParameters.offset(offset);
        int maxEntries = ToolParameters.limit(limit, DATA_MODELS_DEFAULT_LIMIT, DATA_MODELS_MAX_LIMIT);
        return fromSource(() -> dataModelQueries.getDataModels(systemRef, componentRef, type, namePart,
                firstEntry, maxEntries));
    }
}
