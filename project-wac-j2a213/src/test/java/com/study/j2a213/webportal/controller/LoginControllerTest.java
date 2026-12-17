package com.study.j2a213.webportal.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import com.study.j2a213.webportal.service.LoginService;

import jakarta.servlet.http.HttpSession;

class LoginControllerTest {

    @Test
    void routesTeacherToTeacherPageByRoleEvenWhenUserIdDoesNotStartWithLowercaseT() {
        LoginService loginService = mock(LoginService.class);
        HttpSession session = mock(HttpSession.class);
        LoginController controller = new LoginController(loginService);

        when(loginService.login("teacher01", "password")).thenReturn(true);
        when(loginService.getLoginUserRole()).thenReturn("TEACHER");

        String view = controller.login(
                "teacher01",
                "password",
                session,
                new ExtendedModelMap());

        assertEquals("redirect:/submission_teacher", view);
        verify(session).setAttribute("userId", "teacher01");
    }

    @Test
    void routesStudentToSubmissionPage() {
        LoginService loginService = mock(LoginService.class);
        HttpSession session = mock(HttpSession.class);
        LoginController controller = new LoginController(loginService);

        when(loginService.login("s00000001", "password")).thenReturn(true);
        when(loginService.getLoginUserRole()).thenReturn("STUDENT");

        String view = controller.login(
                "s00000001",
                "password",
                session,
                new ExtendedModelMap());

        assertEquals("redirect:/teisyutu", view);
    }
}
