package com.study.j2a213.webportal.repository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.study.j2a213.webportal.result.CodeTab;

@Repository
public class CodeTabRepository {

    private final JdbcTemplate jdbcTemplate;

    public CodeTabRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<CodeTab> rowMapper = (rs, rowNum) -> new CodeTab(
        rs.getLong("id"),
        rs.getString("target_id"),
        rs.getInt("version"),
        rs.getString("code_content"),
        rs.getString("execution_result"),
        rs.getString("submitted_at")
    );

    public List<CodeTab> findHistoryFromTaskK(int nendo, String classId, int syusseki, String kamoku, int kadaiNo) {
        String sql = """
            SELECT
                ROW_NUMBER() OVER (ORDER BY K.submitted_at ASC) AS id,
                CONCAT(D.nendo, '_', LOWER(D.class_id), '_', D.syusseki, '_', M.kamoku, '_task', M.kadai_no) AS target_id,
                ROW_NUMBER() OVER (ORDER BY K.submitted_at ASC) AS version,
                K.text AS code_content,
                K.kekka AS execution_result,
                CAST(K.submitted_at AS VARCHAR) AS submitted_at
            FROM user_d D
            INNER JOIN task_m M
                ON D.nendo = M.nendo
                AND LOWER(D.class_id) = LOWER(M.class_id)
            INNER JOIN task_k K
                ON D.user_id = K.user_id
                AND M.task_id = K.task_id
            WHERE D.nendo = ?
                AND LOWER(D.class_id) = LOWER(?)
                AND D.syusseki = ?
                AND M.kamoku = ?
                AND M.kadai_no = ?
                AND M.is_deleted = FALSE
            ORDER BY K.submitted_at ASC
            """;

        return jdbcTemplate.query(sql, rowMapper, nendo, classId, syusseki, kamoku, kadaiNo);
    }
}
