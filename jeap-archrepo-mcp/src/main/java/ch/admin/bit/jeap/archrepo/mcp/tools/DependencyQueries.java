package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.ArchitectureModel;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageType;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import ch.admin.bit.jeap.archrepo.persistence.ArchitectureModelRepository;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.nullsLast;

/**
 * The query behind {@code get_dependencies}, in one read-replica transaction like {@link ArchitectureQueries}.
 * <p>
 * The dependencies are the active relations of the whole model - a system's relations are stored with the system
 * that defines them, which is not necessarily the one asked about - without those to or from an undeployed
 * component, the rule every API of the arch repo applies before showing a relation.
 */
@Component
@RequiredArgsConstructor
public class DependencyQueries {

    private static final Comparator<String> NAMES = nullsLast(String.CASE_INSENSITIVE_ORDER);
    static final Comparator<Dependency> ORDER = comparing(Dependency::type)
            .thenComparing(Dependency::direction)
            .thenComparing(dependency -> dependency.consumer().name(), NAMES)
            .thenComparing(dependency -> dependency.provider().name(), NAMES)
            .thenComparing(Dependency::label, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Dependency::id, nullsLast(naturalOrder()));

    private final ArchitectureModelRepository modelRepository;
    private final SourceProvider sources;

    /**
     * @param system    id, name or alias of the system; exactly one of system and component
     * @param component id or name of the component
     * @param direction optional filter
     * @param type      optional filter
     */
    @TransactionalReadReplica(timeoutString = QueryTimeouts.READ_TIMEOUT_SECONDS)
    @SuppressWarnings("java:S107")
    public SubjectPage<Dependency> getDependencies(String system, String component, Direction direction,
                                                   InterfaceType type, long offset, int limit) {
        ArchitectureModel model = modelRepository.load();
        Subject subject = Subject.resolve(model, system, component);
        Map<String, SystemComponent> components = ModelLookup.deployedComponentsByName(model);
        Map<String, MessageType> messageTypes = ModelLookup.messageTypesByName(model);
        List<Dependency> dependencies = model.getSystems().stream()
                .flatMap(definingSystem -> definingSystem.getActiveRelations().stream())
                .filter(relation -> !model.involvesUndeployedComponent(relation))
                .map(relation -> Dependency.of(relation, subject, components, messageTypes))
                .filter(Objects::nonNull)
                .filter(dependency -> direction == null || dependency.direction() == direction)
                .filter(dependency -> type == null || dependency.type() == type)
                .sorted(ORDER)
                .toList();
        return SubjectPage.of(subject, dependencies, offset, limit, sources.current());
    }
}
