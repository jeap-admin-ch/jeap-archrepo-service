package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.ArchitectureModel;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageType;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import ch.admin.bit.jeap.mcp.McpToolException;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ch.admin.bit.jeap.archrepo.mcp.tools.ToolErrorCodes.COMPONENT_NOT_FOUND;
import static ch.admin.bit.jeap.archrepo.mcp.tools.ToolErrorCodes.SYSTEM_NOT_FOUND;

/**
 * Resolves what a tool is asked about, the same way for every tool.
 * <p>
 * Systems are resolved with the model's own rule - a name wins over another system's alias - like the docs API and
 * every importer, so that a name never resolves to a different system here than there. Components are matched by
 * name ignoring case, as the model does, and only deployed ones: undeployed components are kept in the model for
 * housekeeping only.
 */
final class ModelLookup {

    private ModelLookup() {
    }

    /**
     * @param reference id, name or alias of the system
     */
    static System system(ArchitectureModel model, String reference) {
        return ToolParameters.asId(reference)
                .flatMap(id -> model.getSystems().stream().filter(s -> id.equals(s.getId())).findFirst())
                .or(() -> model.findSystem(reference))
                .orElseThrow(() -> new McpToolException(SYSTEM_NOT_FOUND, ("No system with the name, alias or id "
                        + "'%s'. Use find_systems to search for systems.").formatted(reference)));
    }

    /**
     * @param component id or name of the component
     * @param system    optional id, name or alias of the system the component must belong to
     */
    static SystemComponent component(ArchitectureModel model, String component, String system) {
        if (system == null) {
            return deployedComponent(model.getSystems(), component)
                    .orElseThrow(() -> new McpToolException(COMPONENT_NOT_FOUND, ("No deployed component with the "
                            + "name or id '%s'. Use find_systems with componentName to search for components, or "
                            + "get_system to list the components of a system.").formatted(component)));
        }
        System owner = system(model, system);
        return deployedComponent(List.of(owner), component)
                .orElseThrow(() -> new McpToolException(COMPONENT_NOT_FOUND, ("System '%s' has no deployed "
                        + "component with the name or id '%s'. Use get_system to list its components.")
                        .formatted(owner.getName(), component)));
    }

    /**
     * The deployed components of the whole model by their name in lower case, to resolve the names relations and
     * message contracts refer to components by.
     */
    static Map<String, SystemComponent> deployedComponentsByName(ArchitectureModel model) {
        Map<String, SystemComponent> components = new HashMap<>();
        model.getSystems().forEach(system -> system.getSystemComponents()
                .forEach(component -> components.putIfAbsent(key(component.getName()), component)));
        return components;
    }

    /**
     * The message types of the whole model by their name in lower case, first one wins like
     * {@link ArchitectureModel#findMessageType}.
     */
    static Map<String, MessageType> messageTypesByName(ArchitectureModel model) {
        Map<String, MessageType> messageTypes = new HashMap<>();
        model.getAllMessageTypes().forEach(type -> messageTypes.putIfAbsent(key(type.getMessageTypeName()), type));
        return messageTypes;
    }

    static String key(String name) {
        return name == null ? null : name.toLowerCase(Locale.ROOT);
    }

    /**
     * By id first, then by name; component names are unique across all systems and matched case-insensitively,
     * like the model does.
     */
    private static Optional<SystemComponent> deployedComponent(List<System> systems, String component) {
        List<SystemComponent> deployed = systems.stream()
                .flatMap(system -> system.getSystemComponents().stream())
                .toList();
        Optional<UUID> id = ToolParameters.asId(component);
        return id.flatMap(uuid -> deployed.stream().filter(c -> uuid.equals(c.getId())).findFirst())
                .or(() -> deployed.stream().filter(c -> component.equalsIgnoreCase(c.getName())).findFirst());
    }
}
