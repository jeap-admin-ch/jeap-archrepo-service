package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.UUID;

/**
 * One side of a dependency: the component and the role it plays in it.
 *
 * @param role   {@code CLIENT} or {@code SERVER} of a REST API, {@code CONSUMER} or {@code PUBLISHER} of an event,
 *               {@code SENDER} or {@code RECEIVER} of a command
 * @param id     stable id of the component; {@code null} if the name is no deployed component of the model
 * @param name   name of the component, as the relation refers to it
 * @param system the system of the component; {@code null} with the id
 */
public record Endpoint(String role, UUID id, String name, SystemReference system) {

    static Endpoint of(String role, ComponentReference component) {
        return new Endpoint(role, component.id(), component.name(), component.system());
    }
}
