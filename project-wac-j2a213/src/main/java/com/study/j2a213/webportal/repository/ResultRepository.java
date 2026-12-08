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

    // ★第3引数を「int syusseki」に変更
    public List<Map<String, Object>> getResultList(int nendo, String class_id, int syusseki, String kamoku, int kadai_no) {
        final String SQL = "SELECT D.nendo, D.class_id, D.user_id, D.syusseki, M.task_id, M.kamoku, M.kadai_no, M.kadai_name " +
                           "FROM user_d D " +
                           "INNER JOIN task_m M " +
                           "  ON D.nendo = M.nendo " +
                           "  AND LOWER(D.class_id) = LOWER(M.class_id) " +
                           "WHERE D.nendo = :nendo " +
                           "  AND LOWER(D.class_id) = LOWER(:class_id) " +
                           "  AND D.syusseki = :syusseki " +
                           "  AND M.kamoku = :kamoku " +
                           "  AND M.kadai_no = :kadai_no ";

        Map<String, Object> params = new HashMap<>();
        params.put("nendo", nendo);
        params.put("class_id", class_id);
        params.put("syusseki", syusseki);
        params.put("kamoku", kamoku);
        params.put("kadai_no", kadai_no);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);
        System.out.println("検索結果: " + resultList);

        return resultList;
    }
}
