package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.ArchitectureModel;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What a tool about interfaces, dependencies or data models is asked about: a system, standing for its deployed
 * components, or one deployed component.
 */
final class Subject {

    private final System system;
    private final SystemComponent component;
    private final Set<String> componentKeys;

    private Subject(System system, SystemComponent component) {
        this.system = system;
        this.component = component;
        List<SystemComponent> covered = component != null ? List.of(component) : system.getSystemComponents();
        this.componentKeys = covered.stream().map(c -> ModelLookup.key(c.getName())).collect(Collectors.toSet());
    }

    /**
     * Exactly one of the two is given - see {@link ToolParameters#requireExactlyOneSubject}.
     *
     * @param system    id, name or alias of a system
     * @param component id or name of a component
     */
    static Subject resolve(ArchitectureModel model, String system, String component) {
        if (component != null) {
            SystemComponent resolved = ModelLookup.component(model, component, null);
            return new Subject(resolved.getParent(), resolved);
        }
        return new Subject(ModelLookup.system(model, system), null);
    }

    boolean isSystem() {
        return component == null;
    }

    /** The system, or the system of the component. */
    System system() {
        return system;
    }

    /** Whether the component of this name - as relations and contracts refer to components - is part of the subject. */
    boolean covers(String componentName) {
        return componentName != null && componentKeys.contains(ModelLookup.key(componentName));
    }

    SubjectReference reference() {
        return isSystem()
                ? new SubjectReference("SYSTEM", system.getId(), system.getName(), null)
                : new SubjectReference("COMPONENT", component.getId(), component.getName(), SystemReference.of(system));
    }
}
