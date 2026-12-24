package com.casgan.jobScheduler.executor;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.casgan.jobScheduler.model.ScheduledJob;

class RetryTestJobExecutorTest {
    private final RetryTestJobExecutor executor = new RetryTestJobExecutor();

    @Test
    void execute_shouldFailWhenRetryCountIsZero(){
        ScheduledJob job = new ScheduledJob(
            "Retry Test",
            "Should fail",
            "RETRY_TEST",
            LocalDateTime.now()
        );

        job.setRetryCount(0);

        RuntimeException exception = assertThrows(RuntimeException.class, ()->executor.execute(job));

        assertEquals("Temporary failure", exception.getMessage());

    }

    @Test
    void execute_shouldFailWhenRetryCountIsOne(){
        ScheduledJob job = new ScheduledJob(
            "Retry Test",
            "Should still fail",
            "RETRY_TEST",
            LocalDateTime.now()
        );

        job.setRetryCount(1);

        assertThrows(RuntimeException.class, ()->executor.execute(job));

    }

    @Test
    void execute_shouldSucceedWhenRetryCountIsTwo() throws Exception{
        ScheduledJob job = new ScheduledJob(
            "Retry Test",
            "Should succeed",
            "RETRY_TEST",
            LocalDateTime.now()
        );

        job.setRetryCount(2);

         assertDoesNotThrow( ()->executor.execute(job));
    }
}