package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.Importer;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponentType;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * A component as listed by {@code get_system}.
 *
 * @param id          stable id of the component
 * @param name        name of the component, unique across all systems
 * @param type        kind of component
 * @param description description of the component
 * @param ownerTeam   name of the team owning the component - its own team, else the system's default owner
 * @param importer    the source that last imported or saw the component
 * @param lastSeen    when that source last saw the component
 */
public record ComponentSummary(UUID id,
                               String name,
                               SystemComponentType type,
                               String description,
                               String ownerTeam,
                               Importer importer,
                               OffsetDateTime lastSeen) {

    static ComponentSummary of(SystemComponent component) {
        return new ComponentSummary(
                component.getId(),
                component.getName(),
                component.getType(),
                component.getDescription(),
                Owners.nameOf(Owners.of(component)),
                component.getImporter(),
                component.getLastSeen() == null ? null : component.getLastSeen().toOffsetDateTime());
    }
}
