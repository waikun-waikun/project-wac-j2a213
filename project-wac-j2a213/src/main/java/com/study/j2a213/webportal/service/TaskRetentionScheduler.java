package com.study.j2a213.webportal.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TaskRetentionScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(TaskRetentionScheduler.class);

    private final TaskManagementService taskManagementService;

    public TaskRetentionScheduler(
            TaskManagementService taskManagementService) {
        this.taskManagementService = taskManagementService;
    }

    @Scheduled(cron = "0 0 3 * * *")
    public void purgeExpiredTasks() {
        int deleted = taskManagementService.purgeExpiredTasks();
        if (deleted > 0) {
            log.info("Automatically purged {} expired task(s)", deleted);
        }
    }
}
