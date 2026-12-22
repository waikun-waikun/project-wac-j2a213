package com.study.j2a213.webportal.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.TaskManagementService;

class TaskManagementControllerTest {

    @Test
    void studentCannotExecuteTrashApi() {
        LoginService loginService = mock(LoginService.class);
        TaskManagementService taskManagementService =
                mock(TaskManagementService.class);
        when(loginService.isLogin()).thenReturn(true);
        when(loginService.getLoginUserRole()).thenReturn("STUDENT");

        TaskManagementController controller =
                new TaskManagementController(
                        loginService,
                        taskManagementService);

        ResponseEntity<java.util.Map<String, Object>> response =
                controller.permanentDelete(
                        new TaskManagementController.TaskIdsRequest(
                                List.of(101)));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verify(taskManagementService, never())
                .permanentlyDeleteTasks(
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void trashPageReturnsIndexForStudent() {
        LoginService loginService = mock(LoginService.class);
        TaskManagementService taskManagementService =
                mock(TaskManagementService.class);
        when(loginService.isLogin()).thenReturn(true);
        when(loginService.getLoginUserRole()).thenReturn("STUDENT");

        TaskManagementController controller =
                new TaskManagementController(
                        loginService,
                        taskManagementService);

        assertEquals("index", controller.trashPage());
    }
}
