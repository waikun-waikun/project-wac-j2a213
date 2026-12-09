package com.study.j2a213.webportal.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository

public class SubmitRepository {

    @Autowired
    private NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> getSubjectList(String user_id, int nendo) {
        final String SQL = 
        "SELECT DISTINCT kamoku " +
        "FROM task_m " +
        "WHERE class_id = " +
        "(SELECT class_id " +
        "FROM user_d " +
        "WHERE user_id = :user_id " +
        "AND nendo = :nendo)";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public List<Map<String, Object>> getTaskList(String user_id, int nendo) {
        final String SQL = 
        "SELECT kamoku, kadai_name, result, MAX(submitted_at) AS submitted_at " +
        "FROM task_m M " +
        "JOIN task_k K " +
        "ON M.task_id = K.task_id " +
        "WHERE class_id = " +
        "(SELECT class_id " +
        "FROM user_d " +
        "WHERE user_id = :user_id " +
        "AND nendo = :nendo) " +
        "AND user_id = :user_id " +
        "AND nendo = :nendo " +
        "GROUP BY kamoku, kadai_name, result";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }
}
