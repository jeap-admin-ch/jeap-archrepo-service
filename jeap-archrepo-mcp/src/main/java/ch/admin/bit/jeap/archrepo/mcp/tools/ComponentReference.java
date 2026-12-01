package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;

import java.util.Map;
import java.util.UUID;

/**
 * Identifies a component, as one side of a relation or the provider of an interface.
 *
 * @param id     stable id of the component; {@code null} if the name is no deployed component of the model, e.g. a
 *               client outside the landscape that only a Pact or a metric knows
 * @param name   name of the component, as the model refers to it
 * @param system the system of the component; {@code null} with the id
 */
public record ComponentReference(UUID id, String name, SystemReference system) {

    static ComponentReference of(SystemComponent component) {
        return new ComponentReference(component.getId(), component.getName(), SystemReference.of(component.getParent()));
    }

    /**
     * @param deployedComponents the deployed components by name, see {@link ModelLookup#deployedComponentsByName}
     */
    static ComponentReference named(String name, Map<String, SystemComponent> deployedComponents) {
        SystemComponent component = name == null ? null : deployedComponents.get(ModelLookup.key(name));
        return component != null ? of(component) : new ComponentReference(null, name, null);
    }
}
