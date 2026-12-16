package com.study.j2a213.webportal.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.study.j2a213.webportal.bean.Ddata;

class UserRepositorySettingsTest {
    @Test
    void studentAssignmentInsertPersistsAttendanceNumber() {
        NamedParameterJdbcTemplate jdbc = org.mockito.Mockito.mock(
                NamedParameterJdbcTemplate.class);
        when(jdbc.update(anyString(), anyMap())).thenReturn(1);

        UserRepository user_repository = new UserRepository();
        ReflectionTestUtils.setField(user_repository, "jdbc", jdbc);

        assertTrue(user_repository.user_dAdd(
                new Ddata("student01", 2026, "J2A1", 7, true)));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass(Map.class);
        verify(jdbc).update(sql.capture(), params.capture());
        assertTrue(sql.getValue().contains("syusseki"));
        assertEquals(7, params.getValue().get("syusseki"));
    }

    @Test
    void incorrectManagementPasswordPreventsPasswordUpdate() {
        NamedParameterJdbcTemplate jdbc = org.mockito.Mockito.mock(
                NamedParameterJdbcTemplate.class);
        BCryptPasswordEncoder password_encoder = new BCryptPasswordEncoder();
        String password_hash = password_encoder.encode("correct-password");
        doReturn(List.of(password_hash))
                .when(jdbc)
                .query(anyString(), anyMap(), org.mockito.ArgumentMatchers.<RowMapper<String>>any());

        UserRepository user_repository = new UserRepository();
        ReflectionTestUtils.setField(user_repository, "jdbc", jdbc);
        ReflectionTestUtils.setField(user_repository, "passwordEncoder", password_encoder);
        ReflectionTestUtils.setField(
                user_repository, "tokenGenerator", new com.study.j2a213.webportal.bean.TokenGenerator());

        assertFalse(user_repository.updatePasswordAndConsumeToken(
                "student01", "token", "new-password", "management", "wrong-password"));

        verify(jdbc, never()).update(anyString(), anyMap());
    }
}
