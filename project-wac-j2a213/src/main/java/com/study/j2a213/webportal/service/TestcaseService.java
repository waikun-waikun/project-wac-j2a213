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

    private final NamedParameterJdbcTemplate namedJdbc;
    private final UserRepository userRepository;
    private final ProgramExecutionService programExecutionService;
    private final StandardInputAnalysisService standardInputAnalysisService;
    private final ObjectMapper objectMapper;

    public TestcaseService(
            NamedParameterJdbcTemplate namedJdbc,
            UserRepository userRepository,
            ProgramExecutionService programExecutionService,
            StandardInputAnalysisService standardInputAnalysisService,
            ObjectMapper objectMapper) {
        this.namedJdbc = namedJdbc;
        this.userRepository = userRepository;
        this.programExecutionService = programExecutionService;
        this.standardInputAnalysisService = standardInputAnalysisService;
        this.objectMapper = objectMapper;
    }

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

    public List<AnswerFileSummary> listAnswerFiles(String tempId, String userId) {
        Path tempDirectory = resolveTempDirectory(tempId);
        if (!Files.isDirectory(tempDirectory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException(
                    "アップロード情報が見つからないか、有効期限が切れています。");
        }

        List<Path> uploadedFiles;
        try (var paths = Files.walk(tempDirectory)) {
            uploadedFiles = paths
                    .filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                    .filter(path -> ANSWER_FILE_PATTERN.matcher(
                            path.getFileName().toString()).matches())
                    .sorted(Comparator.comparing(path ->
                            tempDirectory.relativize(path).toString()))
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException("アップロードファイルを読み込めませんでした。", e);
        }

        List<AnswerFileRecord> records = findAnswerFiles();
        List<AnswerFileSummary> answerFiles = new ArrayList<>();
        for (Path uploadedFile : uploadedFiles) {
            String relativePath = tempDirectory.relativize(uploadedFile)
                    .toString()
                    .replace("\\", "/");
            for (AnswerFileRecord record : records) {
                if (relativePath.equals(record.filePath())
                        && isAuthorized(record, userId)) {
                    answerFiles.add(record.summary(standardInputAnalysisService));
                }
            }
        }
        return List.copyOf(answerFiles);
    }

    public AnswerFile getAnswerFile(int answerFileId, String userId) {
        AnswerFileRecord record = findAnswerFile(answerFileId);
        requireAuthorized(record, userId);

        List<TestcaseData> testcases = namedJdbc.query("""
            SELECT args::text AS args, stdin, expected_output, is_public
            FROM task_testcase
            WHERE answer_file_id = :answer_file_id
            ORDER BY sort_order
            """, Map.of("answer_file_id", answerFileId), (rs, rowNum) -> {
                List<String> args;
                try {
                    args = objectMapper.readValue(
                            rs.getString("args"),
                            new TypeReference<List<String>>() { });
                } catch (IOException e) {
                    throw new IllegalStateException(
                            "保存済みテストケースの引数を読み込めませんでした。", e);
                }
                return new TestcaseData(
                        args,
                        rs.getString("stdin"),
                        rs.getString("expected_output"),
                        rs.getBoolean("is_public"));
            });

        return new AnswerFile(
                record.answerFileId(),
                record.fileName(),
                record.filePath(),
                extensionOf(record.fileName()),
                record.nendo(),
                record.classId(),
                record.kamoku(),
                record.kadaiName(),
                testcases);
    }

    @Transactional
    public void saveTestcases(
            int answerFileId,
            String userId,
            List<TestcaseInput> testcases) {
        AnswerFileRecord record = findAnswerFile(answerFileId);
        requireAuthorized(record, userId);
        List<TestcaseInput> validatedTestcases = validateTestcases(testcases);

        namedJdbc.update("""
            DELETE FROM task_testcase
            WHERE answer_file_id = :answer_file_id
            """, Map.of("answer_file_id", answerFileId));

        for (int index = 0; index < validatedTestcases.size(); index++) {
            TestcaseInput testcase = validatedTestcases.get(index);
            Map<String, Object> params = new HashMap<>();
            params.put("answer_file_id", answerFileId);
            params.put("args", writeArgs(testcase.args()));
            params.put("stdin", testcase.stdin());
            params.put("expected_output", testcase.expectedOutput());
            params.put("is_public", testcase.isPublic());
            params.put("sort_order", index + 1);
            namedJdbc.update("""
                INSERT INTO task_testcase
                    (answer_file_id, args, stdin, expected_output, is_public, sort_order)
                VALUES
                    (:answer_file_id, CAST(:args AS jsonb), :stdin,
                    :expected_output, :is_public, :sort_order)
                """, params);
        }
    }

    public List<String> generateExpectedOutputs(
            int answerFileId,
            String userId,
            List<TestcaseInput> testcases) {
        AnswerFileRecord record = findAnswerFile(answerFileId);
        requireAuthorized(record, userId);
        List<TestcaseInput> validatedTestcases = validateTestcases(testcases);
        String extension = extensionOf(record.fileName());
        if ("sql".equals(extension)) {
            throw new IllegalArgumentException(
                    "SQLファイルの期待出力は自動生成できません。");
        }

        List<String> outputs = new ArrayList<>();
        for (TestcaseInput testcase : validatedTestcases) {
            outputs.add(programExecutionService.execute(
                    record.sourceCode(),
                    extension,
                    testcase.args(),
                    testcase.stdin()));
        }
        return List.copyOf(outputs);
    }

    private List<AnswerFileRecord> findAnswerFiles() {
        return namedJdbc.query("""
            SELECT af.answer_file_id, af.file_name, af.file_path, af.source_code,
                tm.nendo, tm.class_id, tm.kamoku, tm.kadai_name
            FROM task_answer_file af
            JOIN task_m tm ON tm.task_id = af.task_id
            WHERE tm.is_deleted = FALSE
            ORDER BY af.file_path, af.answer_file_id
            """, Map.of(), (rs, rowNum) -> new AnswerFileRecord(
                rs.getInt("answer_file_id"),
                rs.getString("file_name"),
                rs.getString("file_path"),
                rs.getString("source_code"),
                rs.getInt("nendo"),
                rs.getString("class_id"),
                rs.getString("kamoku"),
                rs.getString("kadai_name")));
    }

    private AnswerFileRecord findAnswerFile(int answerFileId) {
        List<AnswerFileRecord> records = namedJdbc.query("""
            SELECT af.answer_file_id, af.file_name, af.file_path, af.source_code,
                tm.nendo, tm.class_id, tm.kamoku, tm.kadai_name
            FROM task_answer_file af
            JOIN task_m tm ON tm.task_id = af.task_id
            WHERE af.answer_file_id = :answer_file_id
            AND tm.is_deleted = FALSE
            """, Map.of("answer_file_id", answerFileId), (rs, rowNum) ->
                new AnswerFileRecord(
                        rs.getInt("answer_file_id"),
                        rs.getString("file_name"),
                        rs.getString("file_path"),
                        rs.getString("source_code"),
                        rs.getInt("nendo"),
                        rs.getString("class_id"),
                        rs.getString("kamoku"),
                        rs.getString("kadai_name")));
        if (records.isEmpty()) {
            throw new IllegalArgumentException("模範解答ファイルが見つかりません。");
        }
        return records.get(0);
    }

    private void requireAuthorized(AnswerFileRecord record, String userId) {
        if (!userRepository.isTeacherAssignedToClass(
                userId, record.nendo(), record.classId())) {
            throw new SecurityException("担当していないクラスのファイルにはアクセスできません。");
        }
    }

    private boolean isAuthorized(AnswerFileRecord record, String userId) {
        return userRepository.isTeacherAssignedToClass(
                userId, record.nendo(), record.classId());
    }

    private List<TestcaseInput> validateTestcases(List<TestcaseInput> testcases) {
        if (testcases == null || testcases.isEmpty() || testcases.size() > MAX_TESTCASES) {
            throw new IllegalArgumentException(
                    "テストケースは1件以上5件以下で設定してください。");
        }

        List<TestcaseInput> validated = new ArrayList<>();
        for (TestcaseInput testcase : testcases) {
            if (testcase == null
                    || testcase.args() == null
                    || testcase.stdin() == null
                    || testcase.expectedOutput() == null
                    || testcase.args().stream().anyMatch(arg -> arg == null)) {
                throw new IllegalArgumentException("テストケースの内容が正しくありません。");
            }
            validated.add(new TestcaseInput(
                    List.copyOf(testcase.args()),
                    testcase.stdin(),
                    testcase.expectedOutput(),
                    testcase.isPublic()));
        }
        return List.copyOf(validated);
    }

    private String writeArgs(List<String> args) {
        try {
            return objectMapper.writeValueAsString(args);
        } catch (IOException e) {
            throw new IllegalStateException("テストケースの引数を保存できませんでした。", e);
        }
    }

    private Path resolveTempDirectory(String tempId) {
        if (tempId == null || tempId.isBlank()) {
            throw new IllegalArgumentException("アップロード情報が指定されていません。");
        }
        String normalizedTempId;
        try {
            normalizedTempId = UUID.fromString(tempId).toString();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("アップロード情報が正しくありません。", e);
        }
        if (!normalizedTempId.equalsIgnoreCase(tempId)) {
            throw new IllegalArgumentException("アップロード情報が正しくありません。");
        }

        Path tempRoot = TEMP_ROOT.toAbsolutePath().normalize();
        Path tempDirectory = tempRoot.resolve(normalizedTempId).normalize();
        if (!tempDirectory.startsWith(tempRoot)) {
            throw new IllegalArgumentException("アップロード情報が正しくありません。");
        }
        return tempDirectory;
    }

    private String extensionOf(String fileName) {
        int extensionSeparator = fileName.lastIndexOf('.');
        if (extensionSeparator < 0) {
            throw new IllegalArgumentException("ファイル形式を判定できません。");
        }
        return fileName.substring(extensionSeparator + 1).toLowerCase(Locale.ROOT);
    }

    public record TestcaseInput(
            List<String> args,
            String stdin,
            String expectedOutput,
            boolean isPublic) {
    }

    public record TestcaseData(
            List<String> args,
            String stdin,
            String expectedOutput,
            boolean isPublic) {
    }

    public record AnswerFileSummary(
            int answerFileId,
            String fileName,
            String filePath,
            String extension,
            List<StandardInputAnalysisService.StandardInputUsage> standardInputs,
            int nendo,
            String classId,
            String kamoku,
            String kadaiName) {
    }

    public record AnswerFile(
            int answerFileId,
            String fileName,
            String filePath,
            String extension,
            int nendo,
            String classId,
            String kamoku,
            String kadaiName,
            List<TestcaseData> testcases) {
    }

    private record AnswerFileRecord(
            int answerFileId,
            String fileName,
            String filePath,
            String sourceCode,
            int nendo,
            String classId,
            String kamoku,
            String kadaiName) {

        private AnswerFileSummary summary(
                StandardInputAnalysisService standardInputAnalysisService) {
            String extension =
                    fileName.substring(fileName.lastIndexOf('.') + 1);
            return new AnswerFileSummary(
                    answerFileId,
                    fileName,
                    filePath,
                    extension.toLowerCase(Locale.ROOT),
                    standardInputAnalysisService.analyze(sourceCode, extension),
                    nendo,
                    classId,
                    kamoku,
                    kadaiName);
        }
    }
}
