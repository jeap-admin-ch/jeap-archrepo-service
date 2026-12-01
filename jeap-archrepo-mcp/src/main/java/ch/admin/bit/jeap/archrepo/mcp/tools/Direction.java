package ch.admin.bit.jeap.archrepo.mcp.tools;

/**
 * Which way a dependency points, seen from the system or component a tool was asked about.
 */
public enum Direction {
    /** The subject depends on the other side: it calls its REST API, consumes its event or sends it a command. */
    OUTGOING,
    /** The other side depends on the subject: it calls the subject's REST API, consumes its event or sends it a command. */
    INCOMING,
    /** Both sides belong to the subject: a dependency between two components of the system asked about. */
    INTERNAL
}
