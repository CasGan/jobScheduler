package com.casgan.jobScheduler.executor;

import com.casgan.jobScheduler.model.ScheduledJob;

public interface JobExecutor {
    String getJobType();

    void execute(ScheduledJob job) throws Exception;
}
