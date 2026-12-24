package com.casgan.jobScheduler.executor;

import org.springframework.stereotype.Component;

import com.casgan.jobScheduler.model.ScheduledJob;

@Component
public class TestJobExecutor implements JobExecutor {

    @Override 
    public String getJobType(){
        return "TEST";
    }

    @Override
    public void execute(ScheduledJob job) throws Exception{
        Thread.sleep(2000);
    }
}
