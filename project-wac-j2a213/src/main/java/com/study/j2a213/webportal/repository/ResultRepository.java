package com.study.j2a213.webportal.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository 
public class ResultRepository {

    @Autowired 
    private NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> getResultList(int nendo, String class_id, String user_id, String kamoku, int kadai_no){
        final String SQL = "Select D.nendo, D.user_id, M.kamoku, M.kadai_no " + 
        "From user_d D, task_m M " +
        "Where D.nendo = M.nendo " +
        "AND D.class_id = M.class_id " +
        "AND D.nendo = :nendo " +
        "AND M.class_id = :class_id " +
        "AND D.user_id = :user_id " +
        "AND M.kamoku = :kamoku " +
        "AND M.kadai_no = :kadai_no ";

        Map<String, Object> params = new HashMap<>();
        params.put("nendo", nendo);
        params.put("class_id", class_id);
        params.put("user_id", user_id);
        params.put("kamoku", kamoku);
        params.put("kadai_no", kadai_no);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params); 

        System.out.println(resultList);

        return resultList;
    }
}
