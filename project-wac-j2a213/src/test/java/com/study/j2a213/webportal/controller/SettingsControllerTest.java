package com.study.j2a213.webportal.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.service.UserService;

@WebMvcTest(SettingsController.class)
@Import({Webconfig.class, SettingsAccessInterceptor.class})
class SettingsControllerTest {
    @Autowired
    private MockMvc mock_mvc;

    @MockitoBean
    private UserRepository user_repository;

    @MockitoBean
    private UserService user_service;

    @Test
    void studentSeesOnlyCommonSettings() throws Exception {
        when(user_repository.findEnabledRole("student01")).thenReturn("STUDENT");
        when(user_service.getEnabledRole("student01")).thenReturn("STUDENT");

        mock_mvc.perform(get("/settings").sessionAttr("userId", "student01"))
                .andExpect(status().isOk())
                .andExpect(view().name("settings/home"))
                .andExpect(content().string(containsString("/pass?from=management")))
                .andExpect(content().string(not(containsString("/settings/teacher/classes"))))
                .andExpect(content().string(not(containsString("/admin/users"))));
    }

    @Test
    void teacherSeesTeacherSettingsButNotAdminSettings() throws Exception {
        when(user_repository.findEnabledRole("teacher01")).thenReturn("TEACHER");
        when(user_service.getEnabledRole("teacher01")).thenReturn("TEACHER");

        mock_mvc.perform(get("/settings").sessionAttr("userId", "teacher01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/settings/teacher/classes")))
                .andExpect(content().string(not(containsString("/admin/users"))));
    }

    @Test
    void adminSeesBothTeacherAndAdminSettings() throws Exception {
        when(user_repository.findEnabledRole("admin01")).thenReturn("ADMIN");
        when(user_service.getEnabledRole("admin01")).thenReturn("ADMIN");

        mock_mvc.perform(get("/settings").sessionAttr("userId", "admin01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/settings/teacher/classes")))
                .andExpect(content().string(containsString("/admin/users")));
    }
}
