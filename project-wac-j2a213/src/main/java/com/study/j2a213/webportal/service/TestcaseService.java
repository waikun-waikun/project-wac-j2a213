package com.study.j2a213.webportal.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.bean.TestCaseDto;
import com.study.j2a213.webportal.repository.UserRepository;

@Service
public class TestcaseService {

    private static final Path TEMP_ROOT =
            Path.of(System.getProperty("java.io.tmpdir"), "webportal-setting");
    private static final Pattern ANSWER_FILE_PATTERN =
            Pattern.compile("(?i)^.+_ans\\.(java|py|sql)$");
    private static final int MAX_TESTCASES = 5;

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
