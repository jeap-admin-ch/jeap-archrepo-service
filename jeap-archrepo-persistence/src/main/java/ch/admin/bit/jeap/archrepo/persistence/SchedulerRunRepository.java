package ch.admin.bit.jeap.archrepo.persistence;

import java.time.LocalDateTime;
import java.util.Optional;

public interface SchedulerRunRepository {

    /** The scheduled model update, recorded once all importers ran and the model was saved. */
    String MODEL_UPDATE_JOB = "update-model";

    Optional<LocalDateTime> findLastRunDateTime(String jobName);

    void saveLastRunDateTime(String jobName, LocalDateTime lastRunDateTime);
}
