package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.List;

/**
 * One page of a paginated tool result about a system or a component.
 *
 * @param subject    the system or component the result is about, as it was resolved
 * @param items      the entries of this page, in the order defined by the tool
 * @param total      number of entries matching the filters over all pages
 * @param offset     number of entries skipped before this page
 * @param limit      maximum number of entries per page
 * @param nextOffset offset of the next page, or {@code null} if this is the last page
 * @param source     where the data comes from and how current it is
 * @param <T>        the type of the entries
 */
public record SubjectPage<T>(SubjectReference subject,
                             List<T> items,
                             long total,
                             long offset,
                             int limit,
                             Long nextOffset,
                             Source source) {

    static <T> SubjectPage<T> of(Subject subject, List<T> all, long offset, int limit, Source source) {
        List<T> items = ResultPage.slice(all, offset, limit);
        return new SubjectPage<>(subject.reference(), items, all.size(), offset, limit,
                ResultPage.nextOffset(items, all.size(), offset), source);
    }
}
