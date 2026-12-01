package ch.admin.bit.jeap.archrepo.mcp.tools;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ResultPageTest {

    private static final Source SOURCE = new Source("archrepo", OffsetDateTime.now(), null);

    @Test
    void pointsToTheNextPage_whileEntriesRemain() {
        assertThat(ResultPage.of(List.of("a", "b"), 5, 0, 2, SOURCE).nextOffset()).isEqualTo(2L);
        assertThat(ResultPage.of(List.of("c", "d"), 5, 2, 2, SOURCE).nextOffset()).isEqualTo(4L);
    }

    @Test
    void hasNoNextPage_onTheLastPage() {
        assertThat(ResultPage.of(List.of("e"), 5, 4, 2, SOURCE).nextOffset()).isNull();
        assertThat(ResultPage.of(List.of("a", "b"), 2, 0, 2, SOURCE).nextOffset()).isNull();
    }

    @Test
    void hasNoNextPage_afterAnEmptyPage_soAPagingCallerCannotLoopForever() {
        assertThat(ResultPage.of(List.of(), 5, 10, 2, SOURCE).nextOffset()).isNull();
    }
}
