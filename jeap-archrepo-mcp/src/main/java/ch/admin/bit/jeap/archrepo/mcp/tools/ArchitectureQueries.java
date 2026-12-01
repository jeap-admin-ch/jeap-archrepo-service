package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.ArchitectureModel;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.persistence.ArchitectureModelRepository;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

import static java.util.Comparator.comparing;

/**
 * Read-only queries behind the system and component tools. Each query runs in one read-replica transaction, so the
 * lazy associations of the model can be mapped to the tool results before the transaction ends (the tool itself runs
 * on a separate thread of the MCP starter, with open-in-view disabled). Systems and components are resolved by
 * {@link ModelLookup}.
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
        return SystemDetails.of(ModelLookup.system(model, system), sources.current());
    }

    /**
     * @param component id or name of the component
     * @param system    optional id, name or alias of the system the component must belong to
     */
    @TransactionalReadReplica(timeoutString = QueryTimeouts.READ_TIMEOUT_SECONDS)
    public ComponentDetails getComponent(String component, String system) {
        ArchitectureModel model = modelRepository.load();
        return ComponentDetails.of(ModelLookup.component(model, component, system), sources.current());
    }
}
