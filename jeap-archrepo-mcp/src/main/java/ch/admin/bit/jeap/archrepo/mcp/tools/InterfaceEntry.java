package ch.admin.bit.jeap.archrepo.mcp.tools;

/**
 * An entry of {@code get_interfaces}: a REST endpoint or a message type, told apart by {@link #type()}.
 */
public sealed interface InterfaceEntry permits RestApiInterface, MessageInterface {

    InterfaceType type();

    /** What sorts entries of one type among themselves. */
    String sortKey();
}
