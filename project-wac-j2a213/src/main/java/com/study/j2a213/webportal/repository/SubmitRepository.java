package com.study.j2a213.webportal.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.study.j2a213.webportal.bean.SubmitData;

@Repository 

public class SubmitRepository {
    
    @Autowired 
    private NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> getUserList(String class_id) {
        final String SQL = 
        "SELECT user_id " + 
        "FROM user_d " +
        "WHERE class_id = :class_id";

        Map<String, Object> params = new HashMap<>();
        params.put("class_id", class_id);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public List<Map<String, Object>> getSubjectList(String user_id, int nendo) {
        final String SQL = 
        "SELECT DISTINCT kamoku " +
        "FROM task_m" +
        "WHERE class_id = " +
        "(SELECT class_id " +
        "FROM user_d" +
        "WHERE user_id = :user_id )" +
        "AND nendo = :nendo";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        System.out.println(resultList);

        return resultList;
    }
}
