package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.System;

import java.util.UUID;

/**
 * Identifies a system.
 *
 * @param id   stable id of the system
 * @param name name of the system
 */
public record SystemReference(UUID id, String name) {

    static SystemReference of(System system) {
        return new SystemReference(system.getId(), system.getName());
    }
}
