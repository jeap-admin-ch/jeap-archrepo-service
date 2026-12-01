package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.time.OffsetDateTime;

/**
 * Where a tool result comes from and how current it is.
 *
 * @param name           name of the Architecture Repository instance (its MCP server name)
 * @param retrievedAt    when the data was read from the Architecture Repository
 * @param modelUpdatedAt when the scheduled model update last completed, i.e. when all importers last brought the
 *                       model up to date with their sources; {@code null} if it has never run
 */
public record Source(String name, OffsetDateTime retrievedAt, OffsetDateTime modelUpdatedAt) {
}
