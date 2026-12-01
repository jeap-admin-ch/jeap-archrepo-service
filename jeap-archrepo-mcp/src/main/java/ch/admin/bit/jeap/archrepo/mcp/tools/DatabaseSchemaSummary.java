package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.List;

/**
 * A database schema a component of the subject published, without its tables.
 *
 * @param component         the component that published the schema
 * @param name              name of the database schema; {@code null} if the stored schema could not be read
 * @param version           version of the schema, i.e. of the component that published it
 * @param readable          whether the stored schema could be read; an unreadable one contributes no tables
 * @param tableCount        number of table entries, after reducing partitions and leaving out infrastructure tables
 * @param partitionedTables how many of these entries stand for the partitions of one table
 * @param hiddenTables      the infrastructure tables left out (Flyway, ShedLock)
 */
public record DatabaseSchemaSummary(ComponentReference component,
                                    String name,
                                    String version,
                                    boolean readable,
                                    int tableCount,
                                    int partitionedTables,
                                    List<String> hiddenTables) {
}
