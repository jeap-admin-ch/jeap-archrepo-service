package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.UUID;

/**
 * The system or the component a tool was asked about, as it was resolved.
 *
 * @param kind   {@code SYSTEM} or {@code COMPONENT}
 * @param id     stable id of the system or component
 * @param name   name of the system or component
 * @param system the system of a component; {@code null} for a system
 */
public record SubjectReference(String kind, UUID id, String name, SystemReference system) {
}
