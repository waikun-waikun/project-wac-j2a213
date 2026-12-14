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

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TestcaseService {

    private static final Path TEMP_ROOT =
            Path.of(System.getProperty("java.io.tmpdir"), "webportal-setting");
    private static final int MAX_ARGUMENT_COUNT = 100;
    private static final int MAX_TEXT_LENGTH = 1_000_000;

    private final NamedParameterJdbcTemplate jdbc;
    private final SettingService settingService;
    private final ProgramExecutionService programExecutionService;
    private final ObjectMapper objectMapper;

    public TestcaseService(
            NamedParameterJdbcTemplate jdbc,
            SettingService settingService,
            ProgramExecutionService programExecutionService,
            ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.settingService = settingService;
        this.programExecutionService = programExecutionService;
        this.objectMapper = objectMapper;
    }

    public List<AnswerFileSummary> listAnswerFiles(String tempId, String userId) {
        Path tempDirectory = resolveTempDirectory(tempId);
        List<AnswerFileSummary> answerFiles = new ArrayList<>();

        try {
            for (Path path : settingService.Setting(tempDirectory.toString())) {
                Path normalizedPath = path.toAbsolutePath().normalize();
                if (!normalizedPath.startsWith(tempDirectory)
                        || !Files.isRegularFile(
                                normalizedPath, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }

                String fileName = normalizedPath.getFileName().toString();
                String relativePath = tempDirectory.relativize(normalizedPath)
                        .toString()
                        .replace("\\", "/");
                Map<String, Object> params = new HashMap<>();
                params.put("file_name", fileName);
                params.put("file_path", relativePath);
                params.put("user_id", userId);

                List<Map<String, Object>> rows = jdbc.queryForList("""
                    SELECT
                        af.answer_file_id,
                        af.file_name,
                        af.file_path,
                        tm.task_id,
                        tm.nendo,
                        tm.class_id,
                        tm.kadai_name,
                        tm.kamoku
                    FROM task_answer_file af
                    JOIN task_m tm ON tm.task_id = af.task_id
                    WHERE af.file_name = :file_name
                      AND af.file_path = :file_path
                      AND EXISTS (
                          SELECT 1
                          FROM user_d ud
                          JOIN user_m um ON um.user_id = ud.user_id
                          WHERE ud.user_id = :user_id
                            AND ud.nendo = tm.nendo
                            AND ud.class_id = tm.class_id
                            AND ud.is_current = TRUE
                            AND um.role = 'TEACHER'
                            AND um.enabled = TRUE
                      )
                    ORDER BY tm.nendo DESC, tm.class_id, tm.task_id
                    """, params);

                for (Map<String, Object> row : rows) {
                    answerFiles.add(new AnswerFileSummary(
                            number(row, "answer_file_id"),
                            (String) row.get("file_name"),
                            (String) row.get("file_path"),
                            extension(fileName),
                            number(row, "task_id"),
                            number(row, "nendo"),
                            (String) row.get("class_id"),
                            (String) row.get("kamoku"),
                            (String) row.get("kadai_name")));
                }
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("模範解答ファイル一覧を取得できませんでした。", e);
        }

        answerFiles.sort(Comparator
                .comparing(AnswerFileSummary::filePath)
                .thenComparing(AnswerFileSummary::nendo, Comparator.reverseOrder())
                .thenComparing(AnswerFileSummary::classId));
        return List.copyOf(answerFiles);
    }

    public AnswerFileDetails getAnswerFile(int answerFileId, String userId) {
        AnswerFileRecord answerFile = requireAnswerFile(answerFileId, userId);
        return new AnswerFileDetails(
                answerFile.answerFileId(),
                answerFile.taskId(),
                answerFile.fileName(),
                answerFile.filePath(),
                answerFile.extension(),
                answerFile.nendo(),
                answerFile.classId(),
                answerFile.kamoku(),
                answerFile.kadaiName(),
                findTestcases(answerFileId));
    }

    @Transactional
    public void saveTestcases(
            int answerFileId,
            String userId,
            List<TestcaseInput> testcases) {
        requireAnswerFile(answerFileId, userId);
        validateTestcases(testcases);

        jdbc.update("""
            DELETE FROM task_testcase
            WHERE answer_file_id = :answer_file_id
            """, Map.of("answer_file_id", answerFileId));

        for (int index = 0; index < testcases.size(); index++) {
            TestcaseInput testcase = testcases.get(index);
            Map<String, Object> params = new HashMap<>();
            params.put("answer_file_id", answerFileId);
            params.put("args", writeArguments(testcase.args()));
            params.put("stdin", testcase.stdin());
            params.put("expected_output", testcase.expectedOutput());
            params.put("is_public", testcase.isPublic());
            params.put("sort_order", index + 1);

            jdbc.update("""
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
        AnswerFileRecord answerFile = requireAnswerFile(answerFileId, userId);
        validateTestcases(testcases);
        if ("sql".equals(answerFile.extension())) {
            throw new IllegalArgumentException(
                    "SQLの期待出力は、実行結果を確認して手入力してください。");
        }

        return testcases.stream()
                .map(testcase -> programExecutionService.execute(
                        answerFile.sourceCode(),
                        answerFile.extension(),
                        testcase.args(),
                        testcase.stdin()))
                .toList();
    }

    private List<Testcase> findTestcases(int answerFileId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
            SELECT case_id, args::text AS args_text, stdin, expected_output,
                   is_public, sort_order
            FROM task_testcase
            WHERE answer_file_id = :answer_file_id
            ORDER BY sort_order
            """, Map.of("answer_file_id", answerFileId));

        return rows.stream()
                .map(row -> new Testcase(
                        number(row, "case_id"),
                        readArguments((String) row.get("args_text")),
                        (String) row.get("stdin"),
                        (String) row.get("expected_output"),
                        (Boolean) row.get("is_public"),
                        number(row, "sort_order")))
                .toList();
    }

    private AnswerFileRecord requireAnswerFile(int answerFileId, String userId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
            SELECT af.answer_file_id, af.task_id, af.file_name, af.file_path,
                   af.source_code, tm.nendo, tm.class_id, tm.kamoku, tm.kadai_name
            FROM task_answer_file af
            JOIN task_m tm ON tm.task_id = af.task_id
            WHERE af.answer_file_id = :answer_file_id
              AND EXISTS (
                  SELECT 1
                  FROM user_d ud
                  JOIN user_m um ON um.user_id = ud.user_id
                  WHERE ud.user_id = :user_id
                    AND ud.nendo = tm.nendo
                    AND ud.class_id = tm.class_id
                    AND ud.is_current = TRUE
                    AND um.role = 'TEACHER'
                    AND um.enabled = TRUE
              )
            """, Map.of(
                    "answer_file_id", answerFileId,
                    "user_id", userId));

        if (rows.size() != 1) {
            throw new SecurityException(
                    "模範解答ファイルが存在しないか、編集する権限がありません。");
        }

        Map<String, Object> row = rows.get(0);
        return new AnswerFileRecord(
                number(row, "answer_file_id"),
                number(row, "task_id"),
                (String) row.get("file_name"),
                (String) row.get("file_path"),
                (String) row.get("source_code"),
                extension((String) row.get("file_name")),
                number(row, "nendo"),
                (String) row.get("class_id"),
                (String) row.get("kamoku"),
                (String) row.get("kadai_name"));
    }

    private Path resolveTempDirectory(String tempId) {
        if (tempId == null) {
            throw new IllegalArgumentException("一時保存IDが指定されていません。");
        }

        final String normalizedId;
        try {
            normalizedId = UUID.fromString(tempId).toString();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("一時保存IDの形式が正しくありません。", e);
        }
        if (!normalizedId.equalsIgnoreCase(tempId)) {
            throw new IllegalArgumentException("一時保存IDの形式が正しくありません。");
        }

        Path root = TEMP_ROOT.toAbsolutePath().normalize();
        Path directory = root.resolve(normalizedId).normalize();
        if (!directory.startsWith(root)
                || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)
                || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException(
                    "アップロード情報が見つからないか、有効期限が切れています。");
        }
        return directory;
    }

    private void validateTestcases(List<TestcaseInput> testcases) {
        if (testcases == null || testcases.isEmpty() || testcases.size() > 5) {
            throw new IllegalArgumentException("テストケースは1～5件で設定してください。");
        }
        for (TestcaseInput testcase : testcases) {
            if (testcase == null
                    || testcase.args() == null
                    || testcase.args().size() > MAX_ARGUMENT_COUNT
                    || testcase.args().stream().anyMatch(argument ->
                            argument == null || argument.length() > MAX_TEXT_LENGTH)
                    || exceedsLimit(testcase.stdin())
                    || exceedsLimit(testcase.expectedOutput())) {
                throw new IllegalArgumentException("テストケースの入力内容が上限を超えています。");
            }
        }
    }

    private boolean exceedsLimit(String value) {
        return value == null || value.length() > MAX_TEXT_LENGTH;
    }

    private String writeArguments(List<String> arguments) {
        try {
            return objectMapper.writeValueAsString(arguments);
        } catch (IOException e) {
            throw new IllegalStateException("コマンドライン引数を保存できませんでした。", e);
        }
    }

    private List<String> readArguments(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (IOException e) {
            throw new IllegalStateException("保存済みコマンドライン引数を読み込めませんでした。", e);
        }
    }

    private int number(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).intValue();
    }

    private String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) {
            throw new IllegalArgumentException("ファイル形式を判定できません。");
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public record AnswerFileSummary(
            int answerFileId,
            String fileName,
            String filePath,
            String extension,
            int taskId,
            int nendo,
            String classId,
            String kamoku,
            String kadaiName) {
    }

    public record AnswerFileDetails(
            int answerFileId,
            int taskId,
            String fileName,
            String filePath,
            String extension,
            int nendo,
            String classId,
            String kamoku,
            String kadaiName,
            List<Testcase> testcases) {
    }

    public record Testcase(
            int caseId,
            List<String> args,
            String stdin,
            String expectedOutput,
            boolean isPublic,
            int sortOrder) {
    }

    public record TestcaseInput(
            List<String> args,
            String stdin,
            String expectedOutput,
            boolean isPublic) {
    }

    private record AnswerFileRecord(
            int answerFileId,
            int taskId,
            String fileName,
            String filePath,
            String sourceCode,
            String extension,
            int nendo,
            String classId,
            String kamoku,
            String kadaiName) {
    }
}
