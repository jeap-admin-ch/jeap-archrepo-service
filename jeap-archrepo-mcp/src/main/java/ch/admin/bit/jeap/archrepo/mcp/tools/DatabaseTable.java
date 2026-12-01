package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.model.database.TableColumn;
import ch.admin.bit.jeap.archrepo.model.database.TableForeignKey;
import ch.admin.bit.jeap.archrepo.model.database.TablePrimaryKey;

import java.util.List;

/**
 * A table of the database schema a component published - or the partitions of one table, reduced to one entry.
 *
 * @param type          always {@code DATABASE_TABLE}
 * @param component     the component that published the schema
 * @param schemaName    name of the database schema
 * @param schemaVersion version of the schema, i.e. of the component that published it
 * @param name          name of the table; {@code <name>_*} for partitions reduced to one entry
 * @param columns       the columns, in the published order
 * @param primaryKey    the primary key, if the table has one
 * @param foreignKeys   the foreign keys; a key into a partition names the entry the partition was reduced to
 * @param partitions    the tables this entry stands for, if it stands for the partitions of one table
 */
public record DatabaseTable(DataModelType type,
                            ComponentReference component,
                            String schemaName,
                            String schemaVersion,
                            String name,
                            List<TableColumn> columns,
                            TablePrimaryKey primaryKey,
                            List<TableForeignKey> foreignKeys,
                            Partitions partitions) implements DataModelEntry {

    DatabaseTable(ComponentReference component, String schemaName, String schemaVersion,
                  PartitionedTables.Entry table) {
        this(DataModelType.DATABASE_TABLE, component, schemaName, schemaVersion, table.name(), table.columns(),
                table.primaryKey(), table.foreignKeys(), table.partitions());
    }

    @Override
    public String sortKey() {
        return component.name() + " " + name;
    }
}
