package ch.admin.bit.jeap.archrepo.mcp.tools;

/**
 * The kinds of interface components depend on each other through.
 */
public enum InterfaceType {
    /** A REST endpoint, called by a client and served by the providing component. */
    REST_API,
    /** An event, published by one component and consumed by others. */
    EVENT,
    /** A command, sent by one component and received by another. */
    COMMAND
}
