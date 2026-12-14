package com.study.j2a213.webportal.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.study.j2a213.webportal.bean.TestCaseDto;

@Service
public class TestCaseService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 指定した answer_file_id のテストケースを sort_order 順に取得
    public List<TestCaseDto> getTestCasesByAnswerFileId(Integer answerFileId) {
        String sql = """
            SELECT case_id, sort_order, stdin, expected_output, is_public
            FROM test_cases
            WHERE answer_file_id = ?
            ORDER BY sort_order ASC
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            TestCaseDto dto = new TestCaseDto();
            dto.setCase_id(rs.getInt("case_id"));
            dto.setSort_order(rs.getInt("sort_order"));
            dto.setStdin(rs.getString("stdin"));
            dto.setExpected_output(rs.getString("expected_output"));
            dto.setIs_public(rs.getBoolean("is_public"));
            return dto;
        }, answerFileId);
    }
}
