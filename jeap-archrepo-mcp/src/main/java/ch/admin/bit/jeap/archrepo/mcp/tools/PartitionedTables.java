package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.model.database.Table;
import ch.admin.bit.jeap.archrepo.model.database.TableColumn;
import ch.admin.bit.jeap.archrepo.model.database.TableForeignKey;
import ch.admin.bit.jeap.archrepo.model.database.TablePrimaryKey;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static java.util.Comparator.comparing;

/**
 * Reduces the partitions of a table to one entry, and leaves out the tables of the platform rather than of the
 * component.
 * <p>
 * The rule is the one the jEAP Doc Service applies to the same schemas ({@code ShardFamilies}), so that an agent sees
 * the tables the generated documentation shows. A published schema does not say which tables are partitions: two or
 * more tables whose names differ only in a last segment of digits - {@code _2024}, {@code _20260904}, or digits with a
 * short tag, {@code _p3} - and that have identical columns and primary key are taken as the partitions of one table.
 * They become one entry named after the shared part with a {@code _*} postfix, saying how many tables it stands for
 * and their range. Foreign keys are not compared: a partitioned child points at the counterpart partition of its
 * parent.
 * <p>
 * In addition to the Doc Service: if the schema also contains the partitioned table itself, under the shared name and
 * with the same columns and primary key, the partitions are reduced to that table instead of to a {@code _*} entry
 * next to it. Foreign keys into a partition are redirected to the entry it was reduced to.
 */
final class PartitionedTables {

    /** The tables of Flyway and ShedLock, which every jEAP service has and which describe no data of its own. */
    static final Set<String> INFRASTRUCTURE_TABLES = Set.of("flyway_schema_history", "shedlock");

    private static final int MIN_PARTITIONS = 2;
    private static final String POSTFIX = "*";
    private static final char SEPARATOR = '_';
    private static final Pattern ORDINAL = Pattern.compile("\\d+");
    private static final Pattern TAGGED_ORDINAL = Pattern.compile("[a-z]{1,4}\\d+");

    /** The tag first, then the digits as the number they are, so that {@code _9} comes before {@code _10}. */
    static final Comparator<String> BY_PARTITION_KEY = Comparator
            .comparing(PartitionedTables::tagOf, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(PartitionedTables::numberOf)
            .thenComparing(Comparator.naturalOrder());

    private PartitionedTables() {
    }

    /**
     * A table of a schema as it is shown: one published table, or the partitions of one table.
     *
     * @param partitions the tables this entry stands for; {@code null} for a table that is no partitioned one
     */
    record Entry(String name, List<TableColumn> columns, TablePrimaryKey primaryKey, List<TableForeignKey> foreignKeys,
                 Partitions partitions) {
    }

    /**
     * @param entries the tables to show, sorted by name
     * @param hidden  the infrastructure tables left out, sorted by name
     */
    record Result(List<Entry> entries, List<String> hidden) {

        long partitionedCount() {
            return entries.stream().filter(entry -> entry.partitions() != null).count();
        }
    }

    static Result reduce(List<Table> tables) {
        List<String> hidden = new ArrayList<>();
        List<Table> visible = new ArrayList<>();
        for (Table table : tables == null ? List.<Table>of() : tables) {
            if (table == null || table.name() == null) {
                continue;
            }
            if (INFRASTRUCTURE_TABLES.contains(key(table.name()))) {
                hidden.add(table.name());
            } else {
                visible.add(table);
            }
        }

        Map<String, Table> byName = new HashMap<>();
        visible.forEach(table -> byName.putIfAbsent(key(table.name()), table));
        Map<String, List<Table>> byStem = new LinkedHashMap<>();
        List<Table> single = new ArrayList<>();
        for (Table table : visible) {
            String stem = stemOf(table.name());
            if (stem == null) {
                single.add(table);
            } else {
                byStem.computeIfAbsent(key(stem), ignored -> new ArrayList<>()).add(table);
            }
        }

        List<Entry> entries = new ArrayList<>();
        Map<String, String> entryOfPartition = new HashMap<>();
        Set<String> absorbed = new HashSet<>();
        for (List<Table> partitions : byStem.values()) {
            if (!arePartitions(partitions)) {
                single.addAll(partitions);
                continue;
            }
            Table first = partitions.getFirst();
            String stem = stemOf(first.name());
            Table parent = byName.get(key(stem));
            boolean intoParent = parent != null && signatureOf(parent).equals(signatureOf(first));
            String name = intoParent ? parent.name() : stem + SEPARATOR + POSTFIX;
            if (intoParent) {
                absorbed.add(key(parent.name()));
            }
            List<String> suffixes = partitions.stream().map(PartitionedTables::suffixOf).sorted(BY_PARTITION_KEY).toList();
            Table shape = intoParent ? parent : first;
            entries.add(new Entry(name, nonNull(shape.columns()), shape.primaryKey(), nonNull(shape.foreignKeys()),
                    new Partitions(partitions.size(), SEPARATOR + suffixes.getFirst(), SEPARATOR + suffixes.getLast())));
            partitions.forEach(partition -> entryOfPartition.put(key(partition.name()), name));
        }
        single.stream()
                .filter(table -> !absorbed.contains(key(table.name())))
                .map(table -> new Entry(table.name(), nonNull(table.columns()), table.primaryKey(),
                        nonNull(table.foreignKeys()), null))
                .forEach(entries::add);

        List<Entry> redirected = entries.stream()
                .map(entry -> new Entry(entry.name(), entry.columns(), entry.primaryKey(),
                        redirect(entry.foreignKeys(), entryOfPartition), entry.partitions()))
                .sorted(comparing(Entry::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
        hidden.sort(String.CASE_INSENSITIVE_ORDER);
        return new Result(redirected, List.copyOf(hidden));
    }

    /** Enough tables of one stem, and every one of them the same table. */
    private static boolean arePartitions(List<Table> tables) {
        if (tables.size() < MIN_PARTITIONS) {
            return false;
        }
        String signature = signatureOf(tables.getFirst());
        return tables.stream().allMatch(table -> signature.equals(signatureOf(table)));
    }

    /**
     * The name without its partition key, or null where the last segment is not one. Nothing validates a date: the
     * published schema does not say what a suffix means.
     */
    static String stemOf(String tableName) {
        int separator = tableName.lastIndexOf(SEPARATOR);
        if (separator <= 0 || separator == tableName.length() - 1) {
            return null;
        }
        String suffix = tableName.substring(separator + 1).toLowerCase(Locale.ROOT);
        boolean partitionKey = ORDINAL.matcher(suffix).matches() || TAGGED_ORDINAL.matcher(suffix).matches();
        return partitionKey ? tableName.substring(0, separator) : null;
    }

    /** The columns and the primary key, exactly - a collision would merge two different tables. */
    static String signatureOf(Table table) {
        StringBuilder signature = new StringBuilder();
        for (TableColumn column : nonNull(table.columns())) {
            signature.append(column.name()).append(':').append(column.type()).append(':')
                    .append(column.nullable()).append('\n');
        }
        List<String> primaryKey = table.primaryKey() == null || table.primaryKey().columnNames() == null
                ? List.of() : table.primaryKey().columnNames();
        return signature.append("primary key:").append(String.join(",", primaryKey)).toString();
    }

    private static List<TableForeignKey> redirect(List<TableForeignKey> foreignKeys, Map<String, String> entryOfPartition) {
        return foreignKeys.stream()
                .map(foreignKey -> {
                    String entry = foreignKey.referencedTableName() == null ? null
                            : entryOfPartition.get(key(foreignKey.referencedTableName()));
                    return entry == null ? foreignKey : new TableForeignKey(foreignKey.name(), foreignKey.columnNames(),
                            entry, foreignKey.referencedColumnNames());
                })
                .toList();
    }

    private static String suffixOf(Table table) {
        return table.name().substring(table.name().lastIndexOf(SEPARATOR) + 1);
    }

    private static String tagOf(String suffix) {
        int letters = 0;
        while (letters < suffix.length() && !Character.isDigit(suffix.charAt(letters))) {
            letters++;
        }
        return suffix.substring(0, letters);
    }

    private static BigInteger numberOf(String suffix) {
        StringBuilder digits = new StringBuilder();
        for (char character : suffix.toCharArray()) {
            if (character >= '0' && character <= '9') {
                digits.append(character);
            }
        }
        return digits.isEmpty() ? BigInteger.ZERO : new BigInteger(digits.toString());
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
