package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.ArchitectureModel;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageType;
import ch.admin.bit.jeap.archrepo.metamodel.restapi.OpenApiSpec;
import ch.admin.bit.jeap.archrepo.metamodel.restapi.RestApi;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import ch.admin.bit.jeap.archrepo.persistence.ArchitectureModelRepository;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static java.util.Comparator.comparing;

/**
 * The query behind {@code get_interfaces}, in one read-replica transaction like {@link ArchitectureQueries}.
 * <p>
 * The interfaces of a subject are the REST endpoints its components provide, and the events and commands its
 * components have a contract with - in whatever role - or that the system asked about defines.
 */
@Component
@RequiredArgsConstructor
public class InterfaceQueries {

    static final Comparator<InterfaceEntry> ORDER = comparing(InterfaceEntry::type)
            .thenComparing(InterfaceEntry::sortKey, String.CASE_INSENSITIVE_ORDER);

    private final ArchitectureModelRepository modelRepository;
    private final SourceProvider sources;

    /**
     * @param system    id, name or alias of the system; exactly one of system and component
     * @param component id or name of the component
     * @param type      optional filter
     */
    @TransactionalReadReplica(timeoutString = QueryTimeouts.READ_TIMEOUT_SECONDS)
    public SubjectPage<InterfaceEntry> getInterfaces(String system, String component, InterfaceType type,
                                                     long offset, int limit) {
        ArchitectureModel model = modelRepository.load();
        Subject subject = Subject.resolve(model, system, component);
        Map<String, SystemComponent> components = ModelLookup.deployedComponentsByName(model);
        List<InterfaceEntry> interfaces = new ArrayList<>();
        if (type == null || type == InterfaceType.REST_API) {
            interfaces.addAll(restApis(subject));
        }
        if (type != InterfaceType.REST_API) {
            messageInterfaces(model, subject, components).stream()
                    .filter(entry -> type == null || entry.type() == type)
                    .forEach(interfaces::add);
        }
        interfaces.sort(ORDER);
        return SubjectPage.of(subject, interfaces, offset, limit, sources.current());
    }

    /**
     * REST endpoints move with their component, so the ones of the subject's components are on the subject's
     * system.
     */
    private static List<RestApiInterface> restApis(Subject subject) {
        System system = subject.system();
        return system.getRestApis().stream()
                .filter(restApi -> restApi.getProvider() != null && subject.covers(restApi.getProvider().getName()))
                .map(restApi -> new RestApiInterface(restApi.getId(), restApi.getMethod(), restApi.getPath(),
                        ComponentReference.of(restApi.getProvider()),
                        OpenApiReference.of(openApiSpecOf(system, restApi))))
                .toList();
    }

    private static OpenApiSpec openApiSpecOf(System system, RestApi restApi) {
        return system.getOpenApiSpecs().stream()
                .filter(spec -> spec.getProvider() != null && restApi.getProvider().getId().equals(spec.getProvider().getId()))
                .findFirst()
                .orElse(null);
    }

    private static List<MessageInterface> messageInterfaces(ArchitectureModel model, Subject subject,
                                                            Map<String, SystemComponent> components) {
        return model.getAllMessageTypes().stream()
                .flatMap(messageType -> messageInterface(messageType, subject, components))
                .toList();
    }

    private static Stream<MessageInterface> messageInterface(MessageType messageType, Subject subject,
                                                             Map<String, SystemComponent> components) {
        List<MessageParticipation> participants = MessageContracts.participations(messageType, subject, components);
        // By id: the parent is a lazy association, and an uninitialized proxy has none of the fields equals compares
        boolean definedBySubject = subject.isSystem() && messageType.getParent() != null
                                   && subject.system().getId().equals(messageType.getParent().getId());
        if (participants.isEmpty() && !definedBySubject) {
            return Stream.empty();
        }
        return Stream.of(new MessageInterface(MessageContracts.typeOf(messageType), messageType.getId(),
                messageType.getMessageTypeName(),
                messageType.getParent() == null ? null : SystemReference.of(messageType.getParent()),
                messageType.getTopic(), messageType.getScope(), messageType.getDescription(),
                messageType.getDocumentationUrl(), messageType.getDescriptorUrl(), participants));
    }
}
