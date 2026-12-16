package com.study.j2a213.webportal.repository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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

    // 自動採番
    @Transactional
    public void saveNewVersion(String targetId, String codeContent, String executionResult) {
        String sql = """
            INSERT INTO code_tab (target_id, version, code_content, execution_result, submitted_at)
            VALUES (
                ?,
                COALESCE((SELECT MAX(version) FROM code_tab WHERE target_id = ?), 0) + 1,
                ?,
                ?,
                CURRENT_TIMESTAMP
            )
            """;
        jdbcTemplate.update(sql, targetId, targetId, codeContent, executionResult);
    }

    public List<CodeTab> findByTargetId(String targetId) {
        String sql = """
            SELECT id, target_id, version, code_content, execution_result, submitted_at
            FROM code_tab
            WHERE target_id = ?
            ORDER BY version ASC
            """;
        return jdbcTemplate.query(sql, rowMapper, targetId);
    }
}
