package com.casgan.jobScheduler.executor;

import org.springframework.stereotype.Component;

import com.casgan.jobScheduler.model.ScheduledJob;


@Component
public class RetryTestJobExecutor implements JobExecutor{

    @Override 
    public String getJobType(){
        return "RETRY_TEST";
    }

    @Override
    public void execute(ScheduledJob job) throws Exception{
        Thread.sleep(2000);

        if(job.getRetryCount() < 2){
            throw new RuntimeException("Temporary failure");
        }
    }
        
}
