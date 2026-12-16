package com.study.j2a213.webportal.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import com.study.j2a213.webportal.repository.SubmitRepository;
import com.study.j2a213.webportal.service.LoginService;

class SubmitControllerTest {

    @Test
    void showsAllClassesForTheLoggedInTeacher() {
        SubmitRepository submitRepository = mock(SubmitRepository.class);
        LoginService loginService = mock(LoginService.class);
        SubmitController controller =
                new SubmitController(submitRepository, loginService);
        ExtendedModelMap model = new ExtendedModelMap();
        List<Map<String, Object>> assignedClasses = List.of(
                Map.of("class_id", "J2A1"),
                Map.of("class_id", "J2A2"));

        when(loginService.isLogin()).thenReturn(true);
        when(loginService.getLoginUserRole()).thenReturn("TEACHER");
        when(loginService.getLoginUserId()).thenReturn("t00000001");
        when(submitRepository.getNendoList("t00000001"))
                .thenReturn(List.of(Map.of("nendo", 2026)));
        when(submitRepository.getClassList("t00000001", 2026))
                .thenReturn(assignedClasses);
        when(submitRepository.getSubjectList2("t00000001", 2026))
                .thenReturn(List.of());
        when(submitRepository.getTaskList2("t00000001", 2026))
                .thenReturn(List.of());
        when(submitRepository.getMemberList("t00000001", 2026))
                .thenReturn(List.of());
        when(submitRepository.getResultList("t00000001", 2026))
                .thenReturn(List.of());

        assertEquals("submission_teacher", controller.submission_teacher(model));
        assertEquals(assignedClasses, model.get("classes"));
        assertEquals(2026, model.get("selectedNendo"));
        verify(submitRepository).getClassList("t00000001", 2026);
    }

    @Test
    void usesTheRequestedYearWhenChangingDashboardYear() {
        SubmitRepository submitRepository = mock(SubmitRepository.class);
        LoginService loginService = mock(LoginService.class);
        SubmitController controller =
                new SubmitController(submitRepository, loginService);

        when(loginService.isLogin()).thenReturn(true);
        when(loginService.getLoginUserRole()).thenReturn("TEACHER");
        when(loginService.getLoginUserId()).thenReturn("t00000001");
        when(submitRepository.getNendoList("t00000001"))
                .thenReturn(List.of(
                        Map.of("nendo", 2026),
                        Map.of("nendo", 2025)));
        when(submitRepository.getClassList("t00000001", 2025))
                .thenReturn(List.of(Map.of("class_id", "J1A1")));
        when(submitRepository.getSubjectList2("t00000001", 2025))
                .thenReturn(List.of());
        when(submitRepository.getTaskList2("t00000001", 2025))
                .thenReturn(List.of());
        when(submitRepository.getMemberList("t00000001", 2025))
                .thenReturn(List.of());
        when(submitRepository.getResultList("t00000001", 2025))
                .thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals(
                "submission_teacher",
                controller.submission_teacher_post(2025, model));
        assertEquals(2025, model.get("selectedNendo"));
        verify(submitRepository).getClassList("t00000001", 2025);
    }
}
