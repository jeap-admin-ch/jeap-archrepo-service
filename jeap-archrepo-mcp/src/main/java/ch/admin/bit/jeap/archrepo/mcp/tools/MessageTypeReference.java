package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.message.MessageType;

import java.util.Map;
import java.util.UUID;

/**
 * Identifies an event or a command type.
 *
 * @param id             stable id of the message type; {@code null} if the model has no message type of this name
 * @param name           name of the message type
 * @param definingSystem the system defining the message type; {@code null} with the id
 */
public record MessageTypeReference(UUID id, String name, SystemReference definingSystem) {

    static MessageTypeReference of(MessageType messageType) {
        return new MessageTypeReference(messageType.getId(), messageType.getMessageTypeName(),
                messageType.getParent() == null ? null : SystemReference.of(messageType.getParent()));
    }

    /**
     * @param messageTypes the message types by name, see {@link ModelLookup#messageTypesByName}
     */
    static MessageTypeReference named(String name, Map<String, MessageType> messageTypes) {
        MessageType messageType = name == null ? null : messageTypes.get(ModelLookup.key(name));
        return messageType != null ? of(messageType) : new MessageTypeReference(null, name, null);
    }
}
