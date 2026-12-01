package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.persistence.SchedulerRunRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SourceProviderTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneId.of("Europe/Zurich"));

    private final SchedulerRunRepository schedulerRunRepository = mock(SchedulerRunRepository.class);
    private final SourceProvider sources = new SourceProvider("archrepo", schedulerRunRepository, CLOCK);

    @Test
    void namesTheInstance_andWhenTheDataWasRead() {
        Source source = sources.current();

        assertThat(source.name()).isEqualTo("archrepo");
        assertThat(source.retrievedAt()).isEqualTo(OffsetDateTime.parse("2026-12-01T10:00:00+01:00"));
    }

    @Test
    void modelUpdatedAt_isTheLastModelUpdate_inTheZoneItWasRecordedIn() {
        when(schedulerRunRepository.findLastRunDateTime(SchedulerRunRepository.MODEL_UPDATE_JOB))
                .thenReturn(Optional.of(LocalDateTime.parse("2026-12-01T06:30:00")));

        assertThat(sources.current().modelUpdatedAt()).isEqualTo(OffsetDateTime.parse("2026-12-01T06:30:00+01:00"));
    }

    @Test
    void modelUpdatedAt_isAbsent_beforeTheFirstModelUpdate() {
        when(schedulerRunRepository.findLastRunDateTime(SchedulerRunRepository.MODEL_UPDATE_JOB))
                .thenReturn(Optional.empty());

        assertThat(sources.current().modelUpdatedAt()).isNull();
    }
}
