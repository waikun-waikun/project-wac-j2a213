package com.study.j2a213.webportal.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

class TaskRetentionSchedulerTest {

    @Test
    void invokesRetentionServiceDuringScheduledRun() {
        TaskManagementService taskManagementService =
                mock(TaskManagementService.class);
        when(taskManagementService.purgeExpiredTasks()).thenReturn(3);

        TaskRetentionScheduler scheduler =
                new TaskRetentionScheduler(taskManagementService);

        scheduler.purgeExpiredTasks();

        verify(taskManagementService).purgeExpiredTasks();
    }
}
