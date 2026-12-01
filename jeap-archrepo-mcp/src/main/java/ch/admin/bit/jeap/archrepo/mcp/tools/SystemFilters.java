package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;

import java.util.Locale;
import java.util.stream.Stream;

/**
 * The filters of {@code find_systems}. Each is a case-insensitive substring match and optional; a system matches
 * if it matches every filter given. Only deployed components are considered, like everywhere a reader sees the
 * model.
 *
 * @param query         matches the name, an alias or the description of the system
 * @param team          matches the name of the team owning the system or one of its components
 * @param componentName matches the name of one of the system's components
 */
record SystemFilters(String query, String team, String componentName) {

    boolean matches(System system) {
        return matchesQuery(system) && matchesTeam(system) && matchesComponentName(system);
    }

    private boolean matchesQuery(System system) {
        return query == null
               || contains(system.getName(), query)
               || contains(system.getDescription(), query)
               || system.getAliases().stream().anyMatch(alias -> contains(alias, query));
    }

    private boolean matchesTeam(System system) {
        return team == null
               || Stream.concat(Stream.of(system.getDefaultOwner()),
                               system.getSystemComponents().stream().map(SystemComponent::getOwnedBy))
                       .anyMatch(owner -> owner != null && contains(owner.getName(), team));
    }

    private boolean matchesComponentName(System system) {
        return componentName == null
               || system.getSystemComponents().stream().anyMatch(component -> contains(component.getName(), componentName));
    }

    private static boolean contains(String value, String part) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(part.toLowerCase(Locale.ROOT));
    }
}
