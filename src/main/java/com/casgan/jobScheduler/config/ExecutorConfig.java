package com.casgan.jobScheduler.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration 
public class ExecutorConfig {
    @Bean(name="jobTaskExecutor")
    public ThreadPoolTaskExecutor jobTaskExecutor(){

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("job-worker-");
        executor.initialize();

        return executor; 
        
    }
}
