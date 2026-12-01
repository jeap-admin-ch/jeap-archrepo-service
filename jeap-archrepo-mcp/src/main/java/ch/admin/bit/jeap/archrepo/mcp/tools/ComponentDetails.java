package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.Importer;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponentType;

import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * A component as returned by {@code get_component}.
 *
 * @param id             stable id of the component
 * @param name           name of the component, unique across all systems
 * @param type           kind of component
 * @param description    description of the component
 * @param system         the system the component belongs to
 * @param ownerTeam      the team owning the component - its own team, else the system's default owner
 * @param importer       the source that last imported or saw the component
 * @param createdAt      when the component was first recorded in the model
 * @param lastSeen       when {@code importer} last saw the component
 * @param source         where the data comes from and how current it is
 */
public record ComponentDetails(UUID id,
                               String name,
                               SystemComponentType type,
                               String description,
                               SystemReference system,
                               TeamInfo ownerTeam,
                               Importer importer,
                               OffsetDateTime createdAt,
                               OffsetDateTime lastSeen,
                               Source source) {

    static ComponentDetails of(SystemComponent component, Source source) {
        return new ComponentDetails(
                component.getId(),
                component.getName(),
                component.getType(),
                component.getDescription(),
                SystemReference.of(component.getParent()),
                TeamInfo.of(Owners.of(component)),
                component.getImporter(),
                toOffset(component.getCreatedAt()),
                toOffset(component.getLastSeen()),
                source);
    }

    private static OffsetDateTime toOffset(ZonedDateTime timestamp) {
        return timestamp == null ? null : timestamp.toOffsetDateTime();
    }
}
