package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.mcp.McpErrorCode;
import ch.admin.bit.jeap.mcp.McpToolException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionTimedOutException;

import java.util.function.Supplier;

import static ch.admin.bit.jeap.archrepo.mcp.tools.ToolErrorCodes.SOURCE_UNAVAILABLE;

/**
 * MCP tools reading the systems and components of the architecture model.
 * <p>
 * Function authorization: open to every caller while {@code jeap.mcp.security.anonymous-access} is on, which is the
 * module's default (see {@link McpAccess}) - the tools then serve no more than the public {@code GET /api/model}.
 * With it off, the semantic role {@code <system-name>_@architecture-model_#read}, the role of the docs API. There is
 * deliberately no data authorization per system: like the docs API, every authorized caller may read the whole
 * architecture model.
 */
@Component
@PreAuthorize("@" + McpAccess.BEAN_NAME + ".anonymous or hasRole('architecture-model', 'read')")
@RequiredArgsConstructor
@Slf4j
public class ArchRepoMcpTools {

    public static final String FIND_SYSTEMS = "find_systems";
    public static final String GET_SYSTEM = "get_system";
    public static final String GET_COMPONENT = "get_component";

    static final int FIND_SYSTEMS_DEFAULT_LIMIT = 50;
    static final int FIND_SYSTEMS_MAX_LIMIT = 200;

    private static final String SYSTEM_DESCRIPTION = """
            Id (UUID), name or alias of the system. Names and aliases are matched case-insensitively; a name wins \
            over another system's alias.""";

    private final ArchitectureQueries queries;

    @McpTool(name = FIND_SYSTEMS, title = "Find systems",
            description = """
                    Searches the systems of the application landscape. query matches the name, an alias or the \
                    description of a system; team matches the team owning the system or one of its components; \
                    componentName matches the name of one of its components. All filters are optional, \
                    case-insensitive substring matches, and all given filters must match; without a filter, all \
                    systems are listed. Each entry has the stable id, name, description, aliases, owning team and \
                    number of deployed components of a system. Entries are ordered by name. The result is \
                    paginated: total is the number of all matching systems; while nextOffset is set, call again \
                    with offset=nextOffset to get the next page. Use get_system for the components of a system.""",
            annotations = @McpTool.McpAnnotations(title = "Find systems", readOnlyHint = true,
                    destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public ResultPage<SystemSummary> findSystems(
            @McpToolParam(required = false, description = """
                    Text to search for in the name, the aliases and the description of the systems.""")
            String query,
            @McpToolParam(required = false, description = """
                    Name, or part of the name, of the team owning the system or one of its components.""")
            String team,
            @McpToolParam(required = false, description = """
                    Name, or part of the name, of a component of the system, e.g. a microservice.""")
            String componentName,
            @McpToolParam(required = false, description = "Number of entries to skip. Default 0.")
            Integer offset,
            @McpToolParam(required = false, description = "Maximum number of entries to return, 1 to "
                    + FIND_SYSTEMS_MAX_LIMIT + ". Default " + FIND_SYSTEMS_DEFAULT_LIMIT + ".")
            Integer limit) {
        SystemFilters filters = new SystemFilters(
                ToolParameters.optional("query", query),
                ToolParameters.optional("team", team),
                ToolParameters.optional("componentName", componentName));
        long firstEntry = ToolParameters.offset(offset);
        int maxEntries = ToolParameters.limit(limit, FIND_SYSTEMS_DEFAULT_LIMIT, FIND_SYSTEMS_MAX_LIMIT);
        return fromSource(() -> queries.findSystems(filters, firstEntry, maxEntries));
    }

    @McpTool(name = GET_SYSTEM, title = "Get system",
            description = """
                    Returns one system of the application landscape: its stable id, name, description, aliases, \
                    Confluence link and owning team, and its currently deployed components. Each component has its \
                    stable id, name, type, description, owning team, the importer (the source, e.g. DEPLOYMENT_LOG \
                    or GRAFANA for runtime metrics) that last imported or saw it, and lastSeen, when that source \
                    last saw it. Use get_component for the details of one component.""",
            annotations = @McpTool.McpAnnotations(title = "Get system", readOnlyHint = true,
                    destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public SystemDetails getSystem(
            @McpToolParam(description = SYSTEM_DESCRIPTION)
            String system) {
        String systemRef = ToolParameters.required("system", system);
        return fromSource(() -> queries.getSystem(systemRef));
    }

    @McpTool(name = GET_COMPONENT, title = "Get component",
            description = """
                    Returns one component of the application landscape, i.e. a backend service, frontend, gateway, \
                    mobile app or self-contained system: its stable id, name, type, description, the system it \
                    belongs to, the owning team, \
                    the importer (the source, e.g. DEPLOYMENT_LOG or GRAFANA for runtime metrics) that last \
                    imported or saw it, when it was first recorded (createdAt) and when that source last saw it \
                    (lastSeen). Components that have been undeployed are not returned.""",
            annotations = @McpTool.McpAnnotations(title = "Get component", readOnlyHint = true,
                    destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public ComponentDetails getComponent(
            @McpToolParam(description = """
                    Id (UUID) or name of the component. Names are unique across all systems and matched \
                    case-insensitively.""")
            String component,
            @McpToolParam(required = false, description = SYSTEM_DESCRIPTION
                    + " Optional: if given, the component must belong to this system.")
            String system) {
        String componentRef = ToolParameters.required("component", component);
        String systemRef = ToolParameters.optional("system", system);
        return fromSource(() -> queries.getComponent(componentRef, systemRef));
    }

    /**
     * Tells failures to read the architecture model apart from missing data and from unexpected errors. A query
     * cancelled at its timeout (see {@link QueryTimeouts}) is reported like an exceeded tool deadline.
     */
    private static <T> T fromSource(Supplier<T> query) {
        try {
            return query.get();
        } catch (QueryTimeoutException | TransactionTimedOutException e) {
            log.warn("An architecture model query exceeded its timeout during an MCP tool call", e);
            throw new McpToolException(McpErrorCode.TIMEOUT.name(),
                    "The query took too long. Narrow the filters and try again.");
        } catch (DataAccessException | TransactionException e) {
            log.warn("Reading the architecture model failed during an MCP tool call", e);
            throw new McpToolException(SOURCE_UNAVAILABLE,
                    "The architecture model is currently not available. The call can be retried later.");
        }
    }
}
