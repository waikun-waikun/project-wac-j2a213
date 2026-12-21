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

    // 提出結果全部出るよ
    // final String SQL = 
    // "SELECT kamoku, kadai_name, result, submitted_at " +
    // "FROM task_m M " +
    // "JOIN task_k K " +
    // "ON M.task_id = K.task_id " +
    // "WHERE class_id = " +
    // "(SELECT class_id " +
    // "FROM user_d " +
    // "WHERE user_id = :user_id " +
    // "AND nendo = :nendo) " +
    // "AND user_id = :user_id " +
    // "AND nendo = :nendo";

    // 直近の提出のみ出るよ
    public List<Map<String, Object>> getTaskList(String user_id, int nendo) {
        final String SQL = 
        "SELECT " +
        "    D.nendo, " +
        "    D.class_id, " +
        "    D.syusseki, " +
        "    M.kadai_no, " +
        "    M.kamoku, " +
        "    M.kadai_name, " +
        "    K.result, " +
        "    K.submitted_at " +
        "FROM task_m M " +
        "JOIN task_k K " +
        "    ON M.task_id = K.task_id " +
        "JOIN user_d D " +
        "    ON K.user_id = D.user_id " +
        "    AND M.nendo = D.nendo " +
        "JOIN ( " +
        "    SELECT " +
        "        M2.kamoku, " +
        "        M2.kadai_name, " +
        "        MAX(K2.submitted_at) AS max_submitted_at " +
        "    FROM task_m M2 " +
        "    JOIN task_k K2 " +
        "        ON M2.task_id = K2.task_id " +
        "    WHERE M2.class_id = ( " +
        "        SELECT class_id " +
        "        FROM user_d " +
        "        WHERE user_id = :user_id " +
        "        AND nendo = :nendo " +
        "    ) " +
        "    AND K2.user_id = :user_id " +
        "    AND M2.nendo = :nendo " +
        "    GROUP BY M2.kamoku, M2.kadai_name " +
        ") latest " +
        "    ON M.kamoku = latest.kamoku " +
        "    AND M.kadai_name = latest.kadai_name " +
        "    AND K.submitted_at = latest.max_submitted_at " +
        "WHERE M.class_id = ( " +
        "    SELECT class_id " +
        "    FROM user_d " +
        "    WHERE user_id = :user_id " +
        "    AND nendo = :nendo " +
        ") " +
        "AND K.user_id = :user_id " +
        "AND M.nendo = :nendo ";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public List<Map<String, Object>> getClassList(String user_id, int nendo) {
        final String SQL = 
        "SELECT class_id " +
        "FROM user_d " +
        "WHERE user_id = :user_id " +
        "AND nendo = :nendo " +
        "ORDER BY class_id";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public List<Map<String, Object>> getSubjectList2(String user_id, int nendo) {
        final String SQL = 
        "SELECT DISTINCT kamoku, class_id " +
        "FROM task_m " +
        "WHERE class_id IN " +
        "(SELECT class_id " +
        "FROM user_d " +
        "WHERE user_id = :user_id " +
        "AND nendo = :nendo) " +
        "ORDER BY class_id, kamoku";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public List<Map<String, Object>> getTaskList2(String user_id, int nendo) {
        final String SQL = 
        "SELECT DISTINCT kamoku, class_id, kadai_name " +
        "FROM task_m " +
        "WHERE class_id IN " +
        "(SELECT class_id " +
        "FROM user_d " +
        "WHERE user_id = :user_id " +
        "AND nendo = :nendo) " +
        "ORDER BY class_id, kamoku, kadai_name";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public List<Map<String, Object>> getMemberList(String user_id, int nendo) {
        final String SQL = 
        "SELECT class_id, syusseki, user_name, D.user_id AS user_id " +
        "FROM user_d D " +
        "JOIN user_m M " +
        "ON D.user_id = M.user_id " +
        "WHERE class_id IN " +
        "(SELECT class_id " +
        "FROM user_d " +
        "WHERE user_id = :user_id " +
        "AND nendo = :nendo)" +
        "AND nendo = :nendo " +
        "AND role = 'STUDENT'" +
        "ORDER BY class_id, syusseki";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public List<Map<String, Object>> getResultList(String user_id, int nendo) {
        final String SQL = 
        "SELECT class_id, kamoku, kadai_name, user_id, result " +
        "FROM (" +
            "SELECT class_id, kamoku, kadai_name, user_id, result, " +
            "ROW_NUMBER() OVER (" +
                "PARTITION BY class_id, kamoku, kadai_name, user_id " +
                "ORDER BY K.submitted_at DESC" +
            ") AS rn " +
            "FROM task_k K " +
            "JOIN task_m M ON K.task_id = M.task_id " +
            "WHERE class_id IN (" +
                "SELECT class_id " +
                "FROM user_d " +
                "WHERE user_id = :user_id " +
                "AND nendo = :nendo" +
            ") " +
            "AND nendo = :nendo" +
        ") sub " +
        "WHERE rn = 1";

        // "SELECT class_id, kamoku, kadai_name, user_id, result " +
        // "FROM task_k K " +
        // "JOIN task_m M " +
        // "ON K.task_id = M.task_id " +
        // "WHERE class_id IN " +
        // "(SELECT class_id " +
        // "FROM user_d " +
        // "WHERE user_id = :user_id " +
        // "AND nendo = :nendo) " +
        // "AND nendo = :nendo";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public List<Map<String, Object>> getNendoList(String user_id) {
        final String SQL = 
        "SELECT DISTINCT nendo " +
        "FROM user_d " +
        "WHERE user_id = :user_id " +
        "ORDER BY nendo DESC";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);

        return resultList;
    }

    public String getSyusseki(String user_id, int nendo) {
        final String SQL = 
        "SELECT syusseki " +
        "FROM user_d " +
        "WHERE user_id = :user_id " +
        "AND nendo = :nendo";

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL, params);
        if (resultList != null && !resultList.isEmpty() && resultList.get(0).get("syusseki") != null) {
            return String.valueOf(resultList.get(0).get("syusseki"));
        }
        return "";
    }
}
