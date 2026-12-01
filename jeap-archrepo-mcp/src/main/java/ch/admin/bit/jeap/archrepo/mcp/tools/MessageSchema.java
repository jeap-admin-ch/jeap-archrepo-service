package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.List;

/**
 * The payload schema of an event or a command, in the versions that matter to the subject: the versions the contracts
 * of its components cover, and - for a message type the system asked about defines - every version the message type
 * registry has.
 *
 * @param type        always {@code MESSAGE_SCHEMA}
 * @param messageType the event or command type
 * @param kind        {@code EVENT} or {@code COMMAND}
 * @param versions    the relevant versions, oldest first
 */
public record MessageSchema(DataModelType type,
                            MessageTypeReference messageType,
                            InterfaceType kind,
                            List<MessageSchemaVersion> versions) implements DataModelEntry {

    MessageSchema(MessageTypeReference messageType, InterfaceType kind, List<MessageSchemaVersion> versions) {
        this(DataModelType.MESSAGE_SCHEMA, messageType, kind, versions);
    }

    @Override
    public String sortKey() {
        return messageType.name();
    }
}
