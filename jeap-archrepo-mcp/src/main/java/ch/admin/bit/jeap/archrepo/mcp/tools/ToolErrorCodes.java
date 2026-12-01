package ch.admin.bit.jeap.archrepo.mcp.tools;

/**
 * Stable business error codes of the Architecture Repository MCP tools, returned in the {@code code} of a failed
 * tool call. The generic codes of the jEAP MCP starter ({@code FORBIDDEN}, {@code TIMEOUT}, {@code INTERNAL_ERROR},
 * ...) can occur in addition.
 */
public final class ToolErrorCodes {

    /** A parameter is missing, blank, too long or out of range. */
    public static final String INVALID_PARAMETER = "INVALID_PARAMETER";
    /** No system with the given id, name or alias. */
    public static final String SYSTEM_NOT_FOUND = "SYSTEM_NOT_FOUND";
    /** No deployed component with the given id or name (in the given system). */
    public static final String COMPONENT_NOT_FOUND = "COMPONENT_NOT_FOUND";
    /** The architecture model could not be read from the database; the call can be retried later. */
    public static final String SOURCE_UNAVAILABLE = "SOURCE_UNAVAILABLE";

    private ToolErrorCodes() {
    }
}
