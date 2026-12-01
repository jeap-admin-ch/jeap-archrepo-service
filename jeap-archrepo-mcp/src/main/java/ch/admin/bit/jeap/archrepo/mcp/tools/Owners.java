package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.Team;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;

/**
 * A component without a team of its own is owned by the default owner of its system - the same rule the docs API
 * applies, so that an owner is named wherever one is knowable. A stored component always has a team (the column is
 * not nullable, and a new component starts with the default owner of its system), so this is only a safe default.
 */
final class Owners {

    private Owners() {
    }

    static Team of(SystemComponent component) {
        return component.getOwnedBy() != null ? component.getOwnedBy() : component.getParent().getDefaultOwner();
    }

    static String nameOf(Team team) {
        return team == null ? null : team.getName();
    }
}
