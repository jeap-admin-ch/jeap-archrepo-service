package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.Relation;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageType;
import ch.admin.bit.jeap.archrepo.metamodel.relation.AbstractRelation;
import ch.admin.bit.jeap.archrepo.metamodel.relation.CommandRelation;
import ch.admin.bit.jeap.archrepo.metamodel.relation.EventRelation;
import ch.admin.bit.jeap.archrepo.metamodel.relation.RestApiRelation;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * A dependency of one component on another, through a REST API, an event or a command.
 * <p>
 * <b>Always in the dependency direction</b>: the {@code consumer} depends on the {@code provider} - a REST client
 * on the server, an event consumer on the publisher, a command sender on the receiver. The model stores a command
 * the other way round (the sender as provider, as the message flows), which {@link #of} turns around, so that
 * consumer and provider mean the same for every type. The roles name each side unambiguously in addition.
 *
 * @param id          stable id of the relation
 * @param type        the kind of interface the dependency goes through
 * @param direction   seen from the system or component asked about
 * @param consumer    the side that depends: the REST client, the event consumer or the command sender
 * @param provider    the side depended upon: the REST server, the event publisher or the command receiver
 * @param restApi     the REST endpoint called; only for {@code REST_API}
 * @param pactUrl     the Pact the REST dependency is verified by, if any; only for {@code REST_API}
 * @param lastSeen    when a source last saw the REST call, if known; only for {@code REST_API}
 * @param messageType the event or command type; only for {@code EVENT} and {@code COMMAND}
 */
public record Dependency(UUID id,
                         InterfaceType type,
                         Direction direction,
                         Endpoint consumer,
                         Endpoint provider,
                         RestApiReference restApi,
                         String pactUrl,
                         OffsetDateTime lastSeen,
                         MessageTypeReference messageType) {

    /**
     * The relation as a dependency of the subject, or {@code null} if neither side belongs to the subject or the
     * relation is of no known type.
     */
    static Dependency of(Relation relation, Subject subject, Map<String, SystemComponent> components,
                         Map<String, MessageType> messageTypes) {
        UUID id = relation instanceof AbstractRelation abstractRelation ? abstractRelation.getId() : null;
        return switch (relation) {
            case RestApiRelation rest -> create(id, InterfaceType.REST_API, subject,
                    "CLIENT", rest.getConsumerName(), "SERVER", rest.getProviderName(), components,
                    RestApiReference.of(rest.getRestApi()), rest.getPactUrl(),
                    rest.getLastSeen() == null ? null : rest.getLastSeen().toOffsetDateTime(), null);
            case EventRelation event -> create(id, InterfaceType.EVENT, subject,
                    "CONSUMER", event.getConsumerName(), "PUBLISHER", event.getProviderName(), components,
                    null, null, null, MessageTypeReference.named(event.getEventName(), messageTypes));
            // Stored with the sender as provider: turned around, the sender is the side that depends
            case CommandRelation command -> create(id, InterfaceType.COMMAND, subject,
                    "SENDER", command.getProviderName(), "RECEIVER", command.getConsumerName(), components,
                    null, null, null, MessageTypeReference.named(command.getCommandName(), messageTypes));
            default -> null;
        };
    }

    @SuppressWarnings("java:S107") // one argument per field of the record, named at the call
    private static Dependency create(UUID id, InterfaceType type, Subject subject,
                                     String consumerRole, String consumerName, String providerRole, String providerName,
                                     Map<String, SystemComponent> components, RestApiReference restApi, String pactUrl,
                                     OffsetDateTime lastSeen, MessageTypeReference messageType) {
        Direction direction = directionOf(subject.covers(consumerName), subject.covers(providerName));
        if (direction == null) {
            return null;
        }
        return new Dependency(id, type, direction,
                Endpoint.of(consumerRole, ComponentReference.named(consumerName, components)),
                Endpoint.of(providerRole, ComponentReference.named(providerName, components)),
                restApi, pactUrl, lastSeen, messageType);
    }

    private static Direction directionOf(boolean consumerCovered, boolean providerCovered) {
        if (consumerCovered && providerCovered) {
            return Direction.INTERNAL;
        }
        if (consumerCovered) {
            return Direction.OUTGOING;
        }
        return providerCovered ? Direction.INCOMING : null;
    }

    /** What sorts dependencies of one type and direction among themselves: the REST endpoint or the message type. */
    String label() {
        if (restApi != null) {
            return restApi.path() + " " + restApi.method();
        }
        return messageType != null && messageType.name() != null ? messageType.name() : "";
    }
}
