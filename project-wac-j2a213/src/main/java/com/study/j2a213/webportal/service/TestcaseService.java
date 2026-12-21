package com.study.j2a213.webportal.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.j2a213.webportal.service.ProgramExecutionService.ProgramExecutionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.bean.TestCaseDto;
import com.study.j2a213.webportal.repository.UserRepository;

@Service
public class TestcaseService {

    private static final int MAX_TESTCASES = 5;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final NamedParameterJdbcTemplate namedJdbc;
    private final UserRepository userRepository;
    private final ProgramExecutionService programExecutionService;
    private final ObjectMapper objectMapper;
    private final ArgumentAnalysisService argumentAnalysisService;

    public TestcaseService(
            NamedParameterJdbcTemplate namedJdbc,
            UserRepository userRepository,
            ProgramExecutionService programExecutionService,
            ObjectMapper objectMapper,
            ArgumentAnalysisService argumentAnalysisService) {
        this.namedJdbc = namedJdbc;
        this.userRepository = userRepository;
        this.programExecutionService = programExecutionService;
        this.objectMapper = objectMapper;
        this.argumentAnalysisService = argumentAnalysisService;
    }

    // 指定した answer_file_id のテストケースを sort_order 順に取得
    public List<TestCaseDto> getTestCasesByAnswerFileId(Integer answerFileId) {
        String sql = """
            SELECT case_id, sort_order, stdin, expected_output, is_public
            FROM task_testcase tc
            WHERE answer_file_id = ?
              AND (
                  testcase_set_id = (
                      SELECT testcase_set_id
                      FROM task_testcase_set
                      WHERE answer_file_id = tc.answer_file_id
                      ORDER BY version DESC, testcase_set_id DESC
                      LIMIT 1
                  )
                  OR (
                      testcase_set_id IS NULL
                      AND NOT EXISTS (
                          SELECT 1 FROM task_testcase_set
                          WHERE answer_file_id = tc.answer_file_id
                      )
                  )
              )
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

    public List<AnswerFileSummary> listAnswerFiles(
            List<Integer> answerFileIds,
            String userId) {
        if (answerFileIds == null
                || answerFileIds.isEmpty()
                || answerFileIds.stream().anyMatch(
                        id -> id == null || id < 1)) {
            throw new IllegalArgumentException(
                    "登録済みの模範解答ファイルが指定されていません。");
        }

        List<Integer> uniqueIds = answerFileIds.stream().distinct().toList();
        return findAnswerFiles(uniqueIds).stream()
                .filter(record -> isAuthorized(record, userId))
                .map(AnswerFileRecord::summary)
                .toList();
    }

    public AnswerFile getAnswerFile(int answerFileId, String userId) {
        AnswerFileRecord record = findAnswerFile(answerFileId);
        requireAuthorized(record, userId);

        List<TestcaseData> testcases = "sql".equals(
                extensionOf(record.fileName()))
                ? List.of()
                : namedJdbc.query("""
                    SELECT args::text AS args, stdin, expected_output, is_public
                    FROM task_testcase tc
                    WHERE answer_file_id = :answer_file_id
                      AND (
                          testcase_set_id = (
                              SELECT testcase_set_id
                              FROM task_testcase_set
                              WHERE answer_file_id = tc.answer_file_id
                              ORDER BY version DESC, testcase_set_id DESC
                              LIMIT 1
                          )
                          OR (
                              testcase_set_id IS NULL
                              AND NOT EXISTS (
                                  SELECT 1 FROM task_testcase_set
                                  WHERE answer_file_id = tc.answer_file_id
                              )
                          )
                      )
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
                testcases,
                record.sourceCode(),
                argumentAnalysisService.analyze(
                        record.sourceCode(),
                        extensionOf(record.fileName())));
    }

    @Transactional
    public void saveTestcases(
            int answerFileId,
            String userId,
            List<TestcaseInput> testcases) {
        AnswerFileRecord record = findAnswerFile(answerFileId);
        requireAuthorized(record, userId);
        List<TestcaseInput> validatedTestcases =
                validateTestcases(testcases, true);

        if ("sql".equals(extensionOf(record.fileName()))) {
            if (!validatedTestcases.isEmpty()) {
                throw new IllegalArgumentException(
                        "SQL課題にはテストケースを保存できません。");
            }
            return;
        }

        replaceTestcases(answerFileId, validatedTestcases);
    }

    private void replaceTestcases(
            int answerFileId,
            List<TestcaseInput> validatedTestcases) {
        Map<String, Object> params = Map.of("answer_file_id", answerFileId);
        namedJdbc.queryForObject("""
            SELECT answer_file_id
            FROM task_answer_file
            WHERE answer_file_id = :answer_file_id
            FOR UPDATE
            """, params, Integer.class);
        Integer version = namedJdbc.queryForObject("""
            SELECT COALESCE(MAX(version), 0) + 1
            FROM task_testcase_set
            WHERE answer_file_id = :answer_file_id
            """, params, Integer.class);
        if (version == null) {
            throw new IllegalStateException("テストケースの版番号を取得できませんでした。");
        }
        Map<String, Object> setParams = new HashMap<>(params);
        setParams.put("version", version);
        Long testcaseSetId = namedJdbc.queryForObject("""
            INSERT INTO task_testcase_set (answer_file_id, version)
            VALUES (:answer_file_id, :version)
            RETURNING testcase_set_id
            """, setParams, Long.class);
        if (testcaseSetId == null) {
            throw new IllegalStateException("テストケースの版を保存できませんでした。");
        }

        for (int index = 0; index < validatedTestcases.size(); index++) {
            TestcaseInput testcase = validatedTestcases.get(index);
            Map<String, Object> testcaseParams = new HashMap<>();
            testcaseParams.put("answer_file_id", answerFileId);
            testcaseParams.put("testcase_set_id", testcaseSetId);
            testcaseParams.put("args", writeArgs(testcase.args()));
            testcaseParams.put("stdin", testcase.stdin());
            testcaseParams.put("expected_output", testcase.expectedOutput());
            testcaseParams.put("is_public", testcase.isPublic());
            testcaseParams.put("sort_order", index + 1);
            namedJdbc.update("""
                INSERT INTO task_testcase
                    (answer_file_id, testcase_set_id, args, stdin,
                     expected_output, is_public, sort_order)
                VALUES
                    (:answer_file_id, :testcase_set_id, CAST(:args AS jsonb),
                     :stdin, :expected_output, :is_public, :sort_order)
                """, testcaseParams);
        }
    }

    public List<String> generateExpectedOutputs(
            int answerFileId,
            String userId,
            List<TestcaseInput> testcases) {
        AnswerFileRecord record = findAnswerFile(answerFileId);
        requireAuthorized(record, userId);
        List<TestcaseInput> validatedTestcases =
                validateTestcases(testcases, false);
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

    @Transactional
    public void completeTestcases(
            List<CompletionFileInput> files,
            String userId) {
        if (files == null || files.isEmpty()
                || files.stream().anyMatch(file -> file == null
                        || file.answerFileId() < 1)
                || files.stream().map(CompletionFileInput::answerFileId)
                        .distinct().count() != files.size()) {
            throw new IllegalArgumentException(
                    "完了する模範解答ファイルが正しく指定されていません。");
        }

        List<Integer> answerFileIds = files.stream()
                .map(CompletionFileInput::answerFileId)
                .toList();
        List<AnswerFileRecord> records = findAnswerFiles(answerFileIds);
        if (records.size() != answerFileIds.size()) {
            throw new IllegalArgumentException(
                    "模範解答ファイルが見つからないか、すでに破棄されています。");
        }

        Map<Integer, AnswerFileRecord> recordsById = new HashMap<>();
        for (AnswerFileRecord record : records) {
            requireAuthorized(record, userId);
            recordsById.put(record.answerFileId(), record);
        }

        List<CompletionIssue> issues = new ArrayList<>();
        Map<Integer, List<TestcaseInput>> completedTestcases = new HashMap<>();
        for (CompletionFileInput file : files) {
            AnswerFileRecord record = recordsById.get(file.answerFileId());
            List<TestcaseInput> testcases = file.testcases() == null
                    ? List.of()
                    : file.testcases();
            int issueCountBefore = issues.size();

            try {
                String extension = extensionOf(record.fileName());
                if ("sql".equals(extension)) {
                    if (!testcases.isEmpty()) {
                        throw new IllegalArgumentException(
                                "SQL課題にテストケースは設定できません。");
                    }
                    completedTestcases.put(record.answerFileId(), List.of());
                    continue;
                } else {
                    ArgumentAnalysisService.ArgumentAnalysis analysis =
                            argumentAnalysisService.analyze(
                                    record.sourceCode(), extension);
                    if (testcases.isEmpty()) {
                        String output;
                        try {
                            output = programExecutionService.execute(
                                    record.sourceCode(), extension, List.of(), "");
                        } catch (ProgramExecutionException e) {
                            issues.add(new CompletionIssue(
                                    record.answerFileId(),
                                    analysis.count(),
                                    ("required".equals(analysis.status())
                                            || "unknown".equals(analysis.status())
                                            ? missingInputMessage(analysis.count())
                                            : "模範解答を実行できませんでした。"
                                                    + "ソースコードと実行環境を確認してください。")
                                            + " 詳細: " + e.getMessage()));
                            continue;
                        }
                        if (analysis.required()
                                || ("unknown".equals(analysis.status())
                                        && output.isBlank())) {
                            issues.add(new CompletionIssue(
                                    record.answerFileId(),
                                    analysis.count(),
                                    missingInputMessage(analysis.count())));
                            continue;
                        }
                        completedTestcases.put(record.answerFileId(), List.of());
                    } else {
                        List<TestcaseInput> validated =
                                validateTestcases(testcases, false);
                        List<TestcaseInput> generated = new ArrayList<>();
                        for (TestcaseInput testcase : validated) {
                            if (analysis.required()
                                    && testcase.args().size() < analysis.count()) {
                                issues.add(new CompletionIssue(
                                        record.answerFileId(),
                                        analysis.count(),
                                        missingInputMessage(analysis.count())));
                                continue;
                            }
                            try {
                                String output = programExecutionService.execute(
                                        record.sourceCode(),
                                        extension,
                                        testcase.args(),
                                        testcase.stdin());
                                if ("unknown".equals(analysis.status())
                                        && testcase.args().isEmpty()
                                        && output.isBlank()) {
                                    issues.add(new CompletionIssue(
                                            record.answerFileId(),
                                            analysis.count(),
                                            missingInputMessage(analysis.count())));
                                    continue;
                                }
                                generated.add(new TestcaseInput(
                                        testcase.args(),
                                        testcase.stdin(),
                                        output,
                                        testcase.isPublic()));
                            } catch (ProgramExecutionException e) {
                                issues.add(new CompletionIssue(
                                        record.answerFileId(),
                                        analysis.count(),
                                        "模範解答を実行できませんでした。"
                                                + "ソースコードと入力値を確認してください。"
                                                + " 詳細: " + e.getMessage()));
                            }
                        }
                        if (issues.size() == issueCountBefore) {
                            completedTestcases.put(
                                    record.answerFileId(),
                                    List.copyOf(generated));
                        }
                    }
                }
            } catch (IllegalArgumentException e) {
                issues.add(new CompletionIssue(
                        record.answerFileId(),
                        0,
                        e.getMessage()));
            } catch (ProgramExecutionException e) {
                issues.add(new CompletionIssue(
                        record.answerFileId(),
                        0,
                        "模範解答を引数なしで実行できませんでした。"
                                + "テストケースに引数や標準入力を設定してください。"
                                + " 詳細: " + e.getMessage()));
            }
        }

        if (!issues.isEmpty()) {
            throw new TestcaseCompletionException(issues);
        }

        for (Integer answerFileId : answerFileIds) {
            AnswerFileRecord record = recordsById.get(answerFileId);
            if (!"sql".equals(extensionOf(record.fileName()))) {
                replaceTestcases(
                        answerFileId,
                        completedTestcases.get(answerFileId));
            }
        }
    }

    @Transactional
    public void discardPendingTasks(
            List<Integer> answerFileIds,
            String userId) {
        if (answerFileIds == null || answerFileIds.isEmpty()) {
            return;
        }
        List<Integer> uniqueIds = answerFileIds.stream()
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        if (uniqueIds.size() != answerFileIds.size()) {
            throw new IllegalArgumentException(
                    "破棄する模範解答ファイルの一覧が正しくありません。");
        }

        List<AnswerFileRecord> records = findAnswerFiles(uniqueIds);
        if (records.size() != uniqueIds.size()) {
            throw new IllegalArgumentException(
                    "破棄対象の課題が見つからないか、すでに処理されています。");
        }
        records.forEach(record -> requireAuthorized(record, userId));

        List<Integer> taskIds = records.stream()
                .map(AnswerFileRecord::taskId)
                .distinct()
                .toList();
        Map<String, Object> params = Map.of("task_ids", taskIds);
        Integer submissionCount = namedJdbc.queryForObject("""
            SELECT COUNT(*)
            FROM task_k
            WHERE task_id IN (:task_ids)
            """, params, Integer.class);
        if (submissionCount != null && submissionCount > 0) {
            throw new IllegalStateException(
                    "提出済みの課題が含まれるため破棄できません。課題管理画面から対応してください。");
        }

        namedJdbc.update("""
            DELETE FROM task_testcase_set
            WHERE answer_file_id IN (:answer_file_ids)
            """, Map.of("answer_file_ids", uniqueIds));
        int updatedTasks = namedJdbc.update("""
            UPDATE task_m
            SET is_deleted = TRUE,
                deleted_at = CURRENT_TIMESTAMP
            WHERE task_id IN (:task_ids)
              AND is_deleted = FALSE
              AND NOT EXISTS (
                  SELECT 1
                  FROM task_k
                  WHERE task_k.task_id = task_m.task_id
              )
            """, params);
        if (updatedTasks != taskIds.size()) {
            throw new IllegalStateException(
                    "課題を安全に破棄できませんでした。画面を再読み込みしてください。");
        }
    }

    private String missingInputMessage(int requiredArgumentCount) {
        String argumentMessage = requiredArgumentCount > 0
                ? "コマンドライン引数を" + requiredArgumentCount + "個以上"
                : "コマンドライン引数または標準入力を";
        return "模範解答から期待出力を取得できませんでした。"
                + argumentMessage
                + "設定して、テストケースを追加してください。";
    }

    private List<AnswerFileRecord> findAnswerFiles(List<Integer> answerFileIds) {
        return namedJdbc.query("""
            SELECT af.answer_file_id, af.task_id, af.file_name, af.file_path, af.source_code,
                   tm.nendo, tm.class_id, tm.kamoku, tm.kadai_name
            FROM task_answer_file af
            JOIN task_m tm ON tm.task_id = af.task_id
            WHERE tm.is_deleted = FALSE
              AND af.answer_file_id IN (:answer_file_ids)
            ORDER BY af.file_path, af.answer_file_id
            """, Map.of("answer_file_ids", answerFileIds), (rs, rowNum) -> new AnswerFileRecord(
                rs.getInt("answer_file_id"),
                rs.getInt("task_id"),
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
            SELECT af.answer_file_id, af.task_id, af.file_name, af.file_path, af.source_code,
                   tm.nendo, tm.class_id, tm.kamoku, tm.kadai_name
            FROM task_answer_file af
            JOIN task_m tm ON tm.task_id = af.task_id
            WHERE af.answer_file_id = :answer_file_id
              AND tm.is_deleted = FALSE
            """, Map.of("answer_file_id", answerFileId), (rs, rowNum) ->
                new AnswerFileRecord(
                        rs.getInt("answer_file_id"),
                        rs.getInt("task_id"),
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

    private List<TestcaseInput> validateTestcases(
            List<TestcaseInput> testcases,
            boolean allowEmpty) {
        if (testcases == null
                || (!allowEmpty && testcases.isEmpty())
                || testcases.size() > MAX_TESTCASES) {
            throw new IllegalArgumentException(
                    allowEmpty
                            ? "テストケースは0件以上5件以下で設定してください。"
                            : "テストケースは1件以上5件以下で設定してください。");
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
            List<String> normalizedArguments = new ArrayList<>();
            for (String argument : testcase.args()) {
                String[] lines = argument.split("\\r\\n|\\r|\\n", -1);
                for (int index = 0; index < lines.length; index++) {
                    normalizedArguments.add(lines[index]);
                }
            }
            while (!normalizedArguments.isEmpty()
                    && normalizedArguments.get(normalizedArguments.size() - 1).isEmpty()) {
                normalizedArguments.remove(normalizedArguments.size() - 1);
            }
            validated.add(new TestcaseInput(
                    List.copyOf(normalizedArguments),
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

    public record CompletionFileInput(
            int answerFileId,
            List<TestcaseInput> testcases) {
    }

    public record CompletionIssue(
            int answerFileId,
            int requiredArgumentCount,
            String message) {
    }

    public static class TestcaseCompletionException extends RuntimeException {
        private final List<CompletionIssue> issues;

        public TestcaseCompletionException(List<CompletionIssue> issues) {
            super(issues.get(0).message());
            this.issues = List.copyOf(issues);
        }

        public List<CompletionIssue> issues() {
            return issues;
        }
    }

    public record AnswerFileSummary(
            int answerFileId,
            String fileName,
            String filePath,
            String extension,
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
            List<TestcaseData> testcases,
            String sourceCode,
            ArgumentAnalysisService.ArgumentAnalysis argumentAnalysis) {
    }

    private record AnswerFileRecord(
            int answerFileId,
            int taskId,
            String fileName,
            String filePath,
            String sourceCode,
            int nendo,
            String classId,
            String kamoku,
            String kadaiName) {

        private AnswerFileSummary summary() {
            return new AnswerFileSummary(
                    answerFileId,
                    fileName,
                    filePath,
                    fileName.substring(fileName.lastIndexOf('.') + 1)
                            .toLowerCase(Locale.ROOT),
                    nendo,
                    classId,
                    kamoku,
                    kadaiName);
        }
    }
}
