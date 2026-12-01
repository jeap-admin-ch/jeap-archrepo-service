package ch.admin.bit.jeap.archrepo.mcp.tools;

/**
 * The tables one entry of a database schema stands for, when they were reduced to it as the partitions of one table.
 *
 * @param count       number of tables the entry stands for
 * @param firstSuffix the first of their name suffixes, e.g. {@code _2024}
 * @param lastSuffix  the last of their name suffixes, e.g. {@code _2026}
 */
public record Partitions(int count, String firstSuffix, String lastSuffix) {
}
