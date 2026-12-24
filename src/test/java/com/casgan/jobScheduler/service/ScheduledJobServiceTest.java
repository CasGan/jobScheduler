package com.casgan.jobScheduler.service;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casgan.jobScheduler.executor.JobExecutor;
import com.casgan.jobScheduler.executor.JobExecutorRegistry;
import com.casgan.jobScheduler.model.JobExecutionHistory;
import com.casgan.jobScheduler.model.JobStatus;
import com.casgan.jobScheduler.model.ScheduledJob;
import com.casgan.jobScheduler.repository.ScheduledJobRepository;

@ExtendWith(MockitoExtension.class)
class ScheduledJobServiceTest {

    @Mock
    private ScheduledJobRepository repository;

    @Mock 
    private JobExecutorRegistry executorRegistry;

    @Mock 
    private JobExecutor jobExecutor;

    @Mock
    private JobExecutionHistoryService historyService;

    private ScheduledJobService service;

    @BeforeEach
    void setUp() {
        service = new ScheduledJobService(
                repository,
                historyService,
                executorRegistry
        );
    }

    @Test
    void executeJob_shouldCompleteSuccessfulJob() throws Exception {

        ScheduledJob job = new ScheduledJob(
                "Success Test",
                "Should succeed",
                "TEST",
                LocalDateTime.now()
        );

        JobExecutionHistory history = new JobExecutionHistory();

        when(historyService.startExecution(job, 1)).thenReturn(history);

        when(executorRegistry.getExecutor("TEST")).thenReturn(jobExecutor);

        doNothing().when(jobExecutor).execute(job);

        when(repository.save(any(ScheduledJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.executeJob(job);

        assertEquals(JobStatus.COMPLETED, job.getStatus());
        assertNotNull(job.getCompletedAt());
        assertNull(job.getNextRunAt());
        assertNull(job.getLastError());

        verify(executorRegistry).getExecutor("TEST");
        verify(jobExecutor).execute(job);
        verify(historyService).markSuccess(history);
        verify(repository).save(job);
    }

    @Test
    void executeJob_shouldScheduleRetryWhenExecutionFails() throws Exception {

        ScheduledJob job = new ScheduledJob(
                "Failure Test",
                "Should fail",
                "FAIL_TEST",
                LocalDateTime.now()
        );

        JobExecutionHistory history = new JobExecutionHistory();

        when(historyService.startExecution(job,1)).thenReturn(history);

        when(executorRegistry.getExecutor("FAIL_TEST")).thenReturn(jobExecutor);

        doThrow(new RuntimeException("Intentional test failure")).when(jobExecutor).execute(job);

        when(repository.save(any(ScheduledJob.class))).thenAnswer(invocation ->invocation.getArgument(0));
     
        service.executeJob(job);

        assertEquals(JobStatus.PENDING, job.getStatus());
        assertEquals(1, job.getRetryCount());
        assertEquals(
                "Intentional test failure",
                job.getLastError()
        );

        assertNotNull(job.getNextRunAt());
        // assertNotNull(job.getExecutedAt());
        assertNull(job.getCompletedAt());

        verify(executorRegistry).getExecutor("FAIL_TEST");
        verify(jobExecutor).execute(job);
        verify(historyService).markFailure(history, "Intentional test failure");
        verify(repository).save(job);

    }

     @Test
    void executeJob_shouldPermanentlyFailWhenRetriesAreExhausted()
            throws Exception {

        ScheduledJob job = new ScheduledJob(
                "Permanent Failure",
                "Should exhaust retries",
                "FAIL_TEST",
                LocalDateTime.now()
        );

        job.setRetryCount(3);
        job.setMaxRetries(3);

        JobExecutionHistory history =
                new JobExecutionHistory();

        /*
         * retryCount = 3 means this is execution attempt #4.
         *
         * Attempt 1
         * Retry 1
         * Retry 2
         * Retry 3
         */
        when(historyService.startExecution(job,4)).thenReturn(history);

        when(executorRegistry.getExecutor("FAIL_TEST")).thenReturn(jobExecutor);

        doThrow(new RuntimeException("Intentional test failure")).when(jobExecutor).execute(job);

        when(
                repository.save(
                        any(ScheduledJob.class)
                )
        ).thenAnswer(
                invocation ->
                        invocation.getArgument(0)
        );


        service.executeJob(job);


        assertEquals(
                JobStatus.FAILED,
                job.getStatus()
        );

        assertEquals(
                3,
                job.getRetryCount()
        );

        assertNull(
                job.getNextRunAt()
        );

        assertNull(
                job.getCompletedAt()
        );

        assertEquals(
                "Intentional test failure",
                job.getLastError()
        );


        verify(
                executorRegistry
        ).getExecutor("FAIL_TEST");

        verify(
                jobExecutor
        ).execute(job);

        verify(
                historyService
        ).markFailure(
                history,
                "Intentional test failure"
        );

        verify(
                repository
        ).save(job);
    }

    @Test
    void executeJob_shouldSucceedAfterTemporaryFailures() throws Exception {

        ScheduledJob job = new ScheduledJob(
                "Recovery Test",
                "Should eventually succeed",
                "RETRY_TEST",
                LocalDateTime.now()
        );

        job.setRetryCount(2);

        JobExecutionHistory history = new JobExecutionHistory(); 

        when(historyService.startExecution(job, 3)).thenReturn(history);

        when(executorRegistry.getExecutor("RETRY_TEST")).thenReturn(jobExecutor);

        doNothing().when(jobExecutor).execute(job);

        when(repository.save(any(ScheduledJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.executeJob(job);

        assertEquals(JobStatus.COMPLETED, job.getStatus());
        assertEquals(2, job.getRetryCount());

        //assertNotNull(job.getExecutedAt());
        assertNotNull(job.getCompletedAt());

        assertNull(job.getNextRunAt());
        assertNull(job.getLastError());

        verify(executorRegistry).getExecutor("RETRY_TEST");
        verify(jobExecutor).execute(job);
        verify(historyService).markSuccess(history);
        verify(repository).save(job);
    }

    @Test
    void claimJob_shouldMovePendingJobToRunning(){
        ScheduledJob job = new ScheduledJob(
                "Claim Test",
                "Testing claiming",
                "TEST",
                LocalDateTime.now()
        );

        when(repository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));

        when(repository.save(any(ScheduledJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        boolean claimed = service.claimJob(1L);

        assertTrue(claimed);

        assertEquals(JobStatus.RUNNING, job.getStatus());

        assertNotNull(job.getExecutedAt());
        
        verify(repository).findByIdForUpdate(1L);
        verify(repository).save(job);
    }

    @Test 
    void claimJob_shouldRejectAlreadyRunningJob(){
        ScheduledJob job = new ScheduledJob(
                "Claim Test",
                "Already running",
                "TEST",
                LocalDateTime.now()
        );

        job.setStatus(JobStatus.RUNNING);

        when(repository.findByIdForUpdate(1L)).thenReturn(Optional.of(job));

        boolean claimed = service.claimJob(1L);

        assertFalse(claimed);

        assertEquals(JobStatus.RUNNING, job.getStatus());
        
        verify(repository).findByIdForUpdate(1L);
        verify(repository, never()).save(any(ScheduledJob.class));
    }
}


//     private ScheduledJob createJob(
//             String name,
//             String description,
//             String jobType
//     ) {
//         return new ScheduledJob(
//                 name,
//                 description,
//                 jobType,
//                 LocalDateTime.now()
//         );
//     }
