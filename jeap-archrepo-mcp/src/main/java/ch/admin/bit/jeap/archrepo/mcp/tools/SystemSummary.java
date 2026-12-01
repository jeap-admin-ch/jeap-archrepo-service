package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.System;

import java.util.List;
import java.util.UUID;

/**
 * A system as listed by {@code find_systems}.
 *
 * @param id             stable id of the system
 * @param name           name of the system
 * @param description    description of the system
 * @param aliases        other names under which the system is known, sorted
 * @param ownerTeam      name of the team owning the system
 * @param componentCount number of components currently deployed
 */
public record SystemSummary(UUID id,
                            String name,
                            String description,
                            List<String> aliases,
                            String ownerTeam,
                            int componentCount) {

    static SystemSummary of(System system) {
        return new SystemSummary(
                system.getId(),
                system.getName(),
                system.getDescription(),
                system.getAliases().stream().sorted().toList(),
                Owners.nameOf(system.getDefaultOwner()),
                system.getSystemComponents().size());
    }
}
