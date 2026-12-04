package com.study.j2a213.webportal.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.study.j2a213.webportal.bean.SubmitData;
import com.study.j2a213.webportal.bean.WebPortal_UserData;

@Repository 

public class SubmitRepository {
    
    @Autowired 
    private NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> getList(String class_id) {
        final String SQL = "SELECT user_id " + 
        "FROM user_d " +
        "WHERE class_id = :class_id";

        Map<String, Object> params = new HashMap<>();
        params.put("class_id", class_id);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }
}
