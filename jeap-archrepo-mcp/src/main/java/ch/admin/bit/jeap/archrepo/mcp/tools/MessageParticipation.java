package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.List;

/**
 * How a component takes part in an event or a command, as its contract with the message type says.
 *
 * @param component the component
 * @param role      {@code PUBLISHER} or {@code CONSUMER} of an event, {@code SENDER} or {@code RECEIVER} of a command
 * @param versions  the versions of the message type the contract covers
 * @param topic     the topic of the contract, if it names one
 */
public record MessageParticipation(ComponentReference component, String role, List<String> versions, String topic) {
}
