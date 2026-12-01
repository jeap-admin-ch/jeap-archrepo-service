package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.List;
import java.util.UUID;

/**
 * An event or a command type the subject defines or takes part in.
 *
 * @param type             {@code EVENT} or {@code COMMAND}
 * @param id               stable id of the message type
 * @param name             name of the message type
 * @param definingSystem   the system defining the message type
 * @param topic            the topic the message type is published on, if it names one
 * @param scope            the scope of the message type, e.g. {@code public} or {@code internal}
 * @param description      description of the message type
 * @param documentationUrl link to the documentation of the message type
 * @param descriptorUrl    link to the descriptor of the message type in the message type registry
 * @param participants     the components of the subject taking part, with their role and the versions their contract
 *                         covers; empty for a message type the system asked about defines without any contract of its
 *                         own components
 */
public record MessageInterface(InterfaceType type,
                               UUID id,
                               String name,
                               SystemReference definingSystem,
                               String topic,
                               String scope,
                               String description,
                               String documentationUrl,
                               String descriptorUrl,
                               List<MessageParticipation> participants) implements InterfaceEntry {

    @Override
    public String sortKey() {
        return name;
    }
}
