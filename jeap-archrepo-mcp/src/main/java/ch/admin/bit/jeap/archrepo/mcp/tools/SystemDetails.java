package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;

import java.util.List;
import java.util.UUID;

import static java.util.Comparator.comparing;

/**
 * A system as returned by {@code get_system}.
 *
 * @param id             stable id of the system
 * @param name           name of the system
 * @param description    description of the system
 * @param aliases        other names under which the system is known, sorted
 * @param confluenceLink link to the system's documentation in Confluence
 * @param ownerTeam      the team owning the system, and owning each component without a team of its own
 * @param components     the components currently deployed, sorted by name
 * @param source         where the data comes from and how current it is
 */
public record SystemDetails(UUID id,
                            String name,
                            String description,
                            List<String> aliases,
                            String confluenceLink,
                            TeamInfo ownerTeam,
                            List<ComponentSummary> components,
                            Source source) {

    static SystemDetails of(System system, Source source) {
        return new SystemDetails(
                system.getId(),
                system.getName(),
                system.getDescription(),
                system.getAliases().stream().sorted().toList(),
                system.getConfluenceLink(),
                TeamInfo.of(system.getDefaultOwner()),
                system.getSystemComponents().stream()
                        .sorted(comparing(SystemComponent::getName, String.CASE_INSENSITIVE_ORDER))
                        .map(ComponentSummary::of)
                        .toList(),
                source);
    }
}
