package com.study.j2a213.webportal.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.study.j2a213.webportal.bean.TestCaseDto;

@Repository
public class ResultRepository {

    @Autowired
    private NamedParameterJdbcTemplate jdbc;

    public List<Map<String, Object>> getResultList(int nendo, String class_id, int syusseki, String kamoku, int kadai_no) {
        final String SQL = "SELECT D.nendo, D.class_id, D.user_id, D.syusseki, M.task_id, M.kamoku, M.kadai_no, M.kadai_name, " +
        "K.text, K.kekka, " + 
        "AF.source_code AS model_code, " + 
        "TC.expected_output AS model_kekka " +
        "FROM user_d D " +
        "INNER JOIN task_m M " +
        "ON D.nendo = M.nendo " +
        "AND LOWER(D.class_id) = LOWER(M.class_id) " +
        "LEFT JOIN task_k K " +
        "ON D.user_id = K.user_id " +
        "AND M.task_id = K.task_id " +
        "LEFT JOIN task_answer_file AF " +
        "ON M.task_id = AF.task_id " +
        "LEFT JOIN task_testcase TC " +
        "ON AF.answer_file_id = TC.answer_file_id " +
        "AND TC.sort_order = 1 " +
        "WHERE D.nendo = :nendo " +
        "AND LOWER(D.class_id) = LOWER(:class_id) " +
        "AND D.syusseki = :syusseki " +
        "AND M.kamoku = :kamoku " +
        "AND M.kadai_no = :kadai_no " +
        "AND M.is_deleted = FALSE ";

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

    /**
     * N+1問題を解消し、条件に一致する task_k の全カラムを1回のクエリで取得します。
     */
    public List<Map<String, Object>> getJoinedTaskKList(int nendo, String class_id, int syusseki, String kamoku, int kadai_no) {
        final String SQL = """
                SELECT DISTINCT K.*
                FROM user_d D
                INNER JOIN task_m M
                    ON D.nendo = M.nendo
                    AND LOWER(D.class_id) = LOWER(M.class_id)
                INNER JOIN task_k K
                    ON D.user_id = K.user_id
                    AND M.task_id = K.task_id
                WHERE D.nendo = :nendo
                    AND LOWER(D.class_id) = LOWER(:class_id)
                    AND D.syusseki = :syusseki
                    AND M.kamoku = :kamoku
                    AND M.kadai_no = :kadai_no
                    AND M.is_deleted = FALSE
                ORDER BY K.submitted_at ASC
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("nendo", nendo);
        params.put("class_id", class_id);
        params.put("syusseki", syusseki);
        params.put("kamoku", kamoku);
        params.put("kadai_no", kadai_no);

        return jdbc.queryForList(SQL, params);
    }

    // 指定した task_id に紐づくすべてのテストケース（1, 2, 3...）を取得するメソッド
    public List<TestCaseDto> getTestCaseList(int taskId) {
        final String SQL = "SELECT TC.case_id, TC.sort_order, TC.stdin, TC.expected_output, TC.is_public " +
        "FROM task_answer_file AF " +
        "INNER JOIN task_testcase TC " +
        "ON AF.answer_file_id = TC.answer_file_id " +
        "WHERE AF.task_id = :taskId " +
        "AND EXISTS (SELECT 1 FROM task_m M WHERE M.task_id = AF.task_id AND M.is_deleted = FALSE) " +
        "ORDER BY TC.sort_order ASC ";

        Map<String, Object> params = new HashMap<>();
        params.put("taskId", taskId);

        List<TestCaseDto> testCaseList = jdbc.query(SQL, params, (rs, rowNum) -> {
            TestCaseDto dto = new TestCaseDto();
            dto.setCase_id(rs.getInt("case_id"));
            dto.setSort_order(rs.getInt("sort_order"));
            dto.setStdin(rs.getString("stdin"));
            dto.setExpected_output(rs.getString("expected_output"));
            dto.setIs_public(rs.getBoolean("is_public"));
            return dto;
        });

        System.out.println("テストケース取得結果: " + testCaseList.size() + "件");
        return testCaseList;
    }
}
