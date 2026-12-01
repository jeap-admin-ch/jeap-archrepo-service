package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.List;

/**
 * One page of {@code get_data_models}: like {@link SubjectPage}, plus a summary of every database schema of the
 * subject, which is small and therefore not paginated.
 *
 * @param subject         the system or component the result is about, as it was resolved
 * @param databaseSchemas the database schemas of the subject's components, on every page; empty when only message
 *                        schemas were asked for
 * @param items           the tables and message schemas of this page
 * @param total           number of entries matching the filters over all pages
 * @param offset          number of entries skipped before this page
 * @param limit           maximum number of entries per page
 * @param nextOffset      offset of the next page, or {@code null} if this is the last page
 * @param source          where the data comes from and how current it is
 */
public record DataModelPage(SubjectReference subject,
                            List<DatabaseSchemaSummary> databaseSchemas,
                            List<DataModelEntry> items,
                            long total,
                            long offset,
                            int limit,
                            Long nextOffset,
                            Source source) {

    static DataModelPage of(Subject subject, List<DatabaseSchemaSummary> databaseSchemas, List<DataModelEntry> all,
                            long offset, int limit, Source source) {
        List<DataModelEntry> items = ResultPage.slice(all, offset, limit);
        return new DataModelPage(subject.reference(), databaseSchemas, items, all.size(), offset, limit,
                ResultPage.nextOffset(items, all.size(), offset), source);
    }
}
