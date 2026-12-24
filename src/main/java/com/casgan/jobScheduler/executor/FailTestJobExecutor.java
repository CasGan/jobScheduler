package com.casgan.jobScheduler.executor;

import org.springframework.stereotype.Component;

import com.casgan.jobScheduler.model.ScheduledJob;

@Component
public class FailTestJobExecutor implements JobExecutor {

    @Override
    public String getJobType() {
        return "FAIL_TEST";
    }

    @Override
    public void execute(ScheduledJob job) throws Exception {

        Thread.sleep(2000);

        throw new RuntimeException("Intentional test failure");
    }
}