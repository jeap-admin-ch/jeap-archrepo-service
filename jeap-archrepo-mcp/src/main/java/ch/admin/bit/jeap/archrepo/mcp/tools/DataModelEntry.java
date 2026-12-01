package ch.admin.bit.jeap.archrepo.mcp.tools;

/**
 * An entry of {@code get_data_models}: a database table or a message schema, told apart by {@link #type()}.
 */
public sealed interface DataModelEntry permits DatabaseTable, MessageSchema {

    DataModelType type();

    /** What sorts entries of one type among themselves. */
    String sortKey();
}
