package com.yunshangdongshi.task.application;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RecurringTaskPublisher {
    String taskType();

    Optional<RecurringTaskDraft> publishCandidate(LocalDateTime now);
}
