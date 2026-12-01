package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.ArchitectureModel;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import ch.admin.bit.jeap.archrepo.persistence.ArchitectureModelRepository;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import ch.admin.bit.jeap.mcp.McpToolException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ch.admin.bit.jeap.archrepo.mcp.tools.ToolErrorCodes.COMPONENT_NOT_FOUND;
import static ch.admin.bit.jeap.archrepo.mcp.tools.ToolErrorCodes.SYSTEM_NOT_FOUND;
import static java.util.Comparator.comparing;

/**
 * Read-only queries behind the tools. Each query runs in one read-replica transaction, so the lazy associations of
 * the model can be mapped to the tool results before the transaction ends (the tool itself runs on a separate thread
 * of the MCP starter, with open-in-view disabled).
 * <p>
 * Systems are resolved with the model's own rule - a name wins over another system's alias - like the docs API and
 * every importer, so that a name never resolves to a different system here than there. Undeployed components are
 * never returned: they are kept in the model for housekeeping only.
 */
@Component
@RequiredArgsConstructor
public class ArchitectureQueries {

    private static final Comparator<System> BY_NAME = comparing(System::getName, String.CASE_INSENSITIVE_ORDER);

    private final ArchitectureModelRepository modelRepository;
    private final SourceProvider sources;

    @TransactionalReadReplica(timeoutString = QueryTimeouts.READ_TIMEOUT_SECONDS)
    public ResultPage<SystemSummary> findSystems(SystemFilters filters, long offset, int limit) {
        List<System> matching = modelRepository.load().getSystems().stream()
                .filter(filters::matches)
                .sorted(BY_NAME)
                .toList();
        List<SystemSummary> items = matching.stream()
                .skip(offset)
                .limit(limit)
                .map(SystemSummary::of)
                .toList();
        return ResultPage.of(items, matching.size(), offset, limit, sources.current());
    }

    /**
     * @param system id, name or alias of the system
     */
    @TransactionalReadReplica(timeoutString = QueryTimeouts.READ_TIMEOUT_SECONDS)
    public SystemDetails getSystem(String system) {
        ArchitectureModel model = modelRepository.load();
        return SystemDetails.of(resolveSystem(model, system), sources.current());
    }

    /**
     * @param component id or name of the component
     * @param system    optional id, name or alias of the system the component must belong to
     */
    @TransactionalReadReplica(timeoutString = QueryTimeouts.READ_TIMEOUT_SECONDS)
    public ComponentDetails getComponent(String component, String system) {
        ArchitectureModel model = modelRepository.load();
        SystemComponent found;
        if (system == null) {
            found = findDeployedComponent(model.getSystems(), component)
                    .orElseThrow(() -> new McpToolException(COMPONENT_NOT_FOUND, ("No deployed component with the "
                            + "name or id '%s'. Use find_systems with componentName to search for components, or "
                            + "get_system to list the components of a system.").formatted(component)));
        } else {
            System owner = resolveSystem(model, system);
            found = findDeployedComponent(List.of(owner), component)
                    .orElseThrow(() -> new McpToolException(COMPONENT_NOT_FOUND, ("System '%s' has no deployed "
                            + "component with the name or id '%s'. Use get_system to list its components.")
                            .formatted(owner.getName(), component)));
        }
        return ComponentDetails.of(found, sources.current());
    }

    private static System resolveSystem(ArchitectureModel model, String system) {
        return ToolParameters.asId(system)
                .flatMap(id -> model.getSystems().stream().filter(s -> id.equals(s.getId())).findFirst())
                .or(() -> model.findSystem(system))
                .orElseThrow(() -> new McpToolException(SYSTEM_NOT_FOUND, ("No system with the name, alias or id "
                        + "'%s'. Use find_systems to search for systems.").formatted(system)));
    }

    /**
     * By id first, then by name; component names are unique across all systems and matched case-insensitively,
     * like the model does.
     */
    private static Optional<SystemComponent> findDeployedComponent(List<System> systems, String component) {
        List<SystemComponent> deployed = systems.stream()
                .flatMap(system -> system.getSystemComponents().stream())
                .toList();
        Optional<UUID> id = ToolParameters.asId(component);
        return id.flatMap(uuid -> deployed.stream().filter(c -> uuid.equals(c.getId())).findFirst())
                .or(() -> deployed.stream().filter(c -> component.equalsIgnoreCase(c.getName())).findFirst());
    }
}
