package com.study.j2a213.webportal.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ConnectRepository {

    @Autowired
    private NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> findId(String userId, int taskId) {
        final String SQL = "SELECT * " +
                           "FROM task_k " +
                           "WHERE user_id = :user_id " +
                           "  AND task_id = :task_id " +
                           "ORDER BY submitted_at ASC";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", userId);
        params.put("task_id", taskId);

        return jdbc.queryForList(SQL, params);
    }
}
