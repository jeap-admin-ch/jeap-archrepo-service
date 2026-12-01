package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.persistence.SchedulerRunRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.OffsetDateTime;

/**
 * Creates the {@link Source} of the tool results: the name of the instance, the time the data was read and the
 * time of the last completed model update. Call it inside the transaction of the query it describes.
 */
@Component
public class SourceProvider {

    private final String name;
    private final SchedulerRunRepository schedulerRunRepository;
    private final Clock clock;

    @Autowired
    public SourceProvider(@Value("${spring.ai.mcp.server.name}") String name,
                          SchedulerRunRepository schedulerRunRepository) {
        this(name, schedulerRunRepository, Clock.systemDefaultZone());
    }

    SourceProvider(String name, SchedulerRunRepository schedulerRunRepository, Clock clock) {
        this.name = name;
        this.schedulerRunRepository = schedulerRunRepository;
        this.clock = clock;
    }

    public Source current() {
        // The last run is recorded as a local date-time of the JVM's default zone
        OffsetDateTime modelUpdatedAt = schedulerRunRepository.findLastRunDateTime(SchedulerRunRepository.MODEL_UPDATE_JOB)
                .map(lastRun -> lastRun.atZone(clock.getZone()).toOffsetDateTime())
                .orElse(null);
        return new Source(name, OffsetDateTime.now(clock), modelUpdatedAt);
    }
}
