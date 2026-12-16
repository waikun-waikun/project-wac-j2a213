package com.study.j2a213.webportal.repository;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

class UserRepositoryLoginTest {
    @Test
    void loginQueryExcludesDisabledAccounts() {
        NamedParameterJdbcTemplate jdbc = org.mockito.Mockito.mock(
                NamedParameterJdbcTemplate.class);
        when(jdbc.queryForList(anyString(), anyMap())).thenReturn(List.<Map<String, Object>>of());

        UserRepository user_repository = new UserRepository();
        ReflectionTestUtils.setField(user_repository, "jdbc", jdbc);

        assertNull(user_repository.login("disabled01", "password"));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForList(sql.capture(), anyMap());
        assertTrue(sql.getValue().contains("AND enabled = true"));
    }
}
