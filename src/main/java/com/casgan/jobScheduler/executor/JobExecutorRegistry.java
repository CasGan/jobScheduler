package com.casgan.jobScheduler.executor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class JobExecutorRegistry {
    private final Map<String, JobExecutor> executors = new HashMap<>();

    public JobExecutorRegistry(List<JobExecutor> jobExecutors){
        for(JobExecutor executor : jobExecutors){
            executors.put(executor.getJobType(), executor);
        }
    }

    public JobExecutor getExecutor(String jobType){
        JobExecutor executor = executors.get(jobType);

        if(executor == null){
            throw new IllegalArgumentException("Unsupported job type: " + jobType);
        }
        return executor;
    }

    
}
