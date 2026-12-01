package ch.admin.bit.jeap.archrepo.mcp.tools;

/**
 * The kinds of published data models.
 */
public enum DataModelType {
    /** A table of the database schema a component published. */
    DATABASE_TABLE,
    /** The payload schema of an event or a command, in the versions that matter to the subject. */
    MESSAGE_SCHEMA
}
