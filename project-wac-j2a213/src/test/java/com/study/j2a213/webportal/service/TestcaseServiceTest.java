package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.service.TestcaseService.CompletionFileInput;
import com.study.j2a213.webportal.service.TestcaseService.TestcaseCompletionException;

class TestcaseServiceTest {

    private NamedParameterJdbcTemplate namedJdbc;
    private UserRepository userRepository;
    private ProgramExecutionService executionService;
    private TestcaseService service;

    @BeforeEach
    void setUp() {
        namedJdbc = mock(NamedParameterJdbcTemplate.class);
        userRepository = mock(UserRepository.class);
        executionService = mock(ProgramExecutionService.class);
        service = new TestcaseService(
                namedJdbc,
                userRepository,
                executionService,
                new ObjectMapper(),
                new ArgumentAnalysisService());
        when(userRepository.isTeacherAssignedToClass(
                anyString(), eq(2026), eq("J2A")))
                .thenReturn(true);
        when(namedJdbc.queryForObject(
                contains("MAX(version)"), anyMap(), eq(Integer.class)))
                .thenReturn(1);
        when(namedJdbc.queryForObject(
                contains("INSERT INTO task_testcase_set"),
                anyMap(),
                eq(Long.class)))
                .thenReturn(501L);
    }

    @Test
    void completesWithoutTestcasesWhenNoArgumentsAreRequired() throws Exception {
        stubAnswerFiles(List.of(new AnswerFileRow(
                11, 101, "Hello_ans.py", "print('hello')")));
        when(executionService.execute(
                "print('hello')", "py", List.of(), ""))
                .thenReturn("hello");

        service.completeTestcases(
                List.of(new CompletionFileInput(11, List.of())),
                "teacher1");

        verify(executionService).execute(
                "print('hello')", "py", List.of(), "");
        verify(namedJdbc, never()).update(
                contains("INSERT INTO task_testcase"),
                anyMap());
        verify(namedJdbc).queryForObject(
                contains("INSERT INTO task_testcase_set"),
                anyMap(),
                eq(Long.class));
    }

    @Test
    void reportsMissingArgumentsAndDoesNotSavePartialResults() throws Exception {
        String source = "import sys\nprint(sys.argv[1])";
        stubAnswerFiles(List.of(new AnswerFileRow(
                12, 102, "Argument_ans.py", source)));
        when(executionService.execute(source, "py", List.of(), ""))
                .thenThrow(new ProgramExecutionService.ProgramExecutionException(
                        "Pythonプログラムが異常終了しました。"));

        TestcaseCompletionException error = assertThrows(
                TestcaseCompletionException.class,
                () -> service.completeTestcases(
                        List.of(new CompletionFileInput(12, List.of())),
                        "teacher1"));

        assertEquals(12, error.issues().get(0).answerFileId());
        assertEquals(1, error.issues().get(0).requiredArgumentCount());
        verify(namedJdbc, never()).update(
                contains("INSERT INTO task_testcase_set"),
                anyMap());
    }

    @Test
    void completesSqlWithoutCreatingTestcaseHistory() throws Exception {
        stubAnswerFiles(List.of(new AnswerFileRow(
                16, 106, "CreateTable_ans.sql", "CREATE TABLE sample (id INT)")));

        service.completeTestcases(
                List.of(new CompletionFileInput(16, List.of())),
                "teacher1");

        verify(executionService, never()).execute(
                anyString(), anyString(), any(), anyString());
        verify(namedJdbc, never()).queryForObject(
                contains("INSERT INTO task_testcase_set"),
                anyMap(),
                eq(Long.class));
        verify(namedJdbc, never()).update(
                contains("INSERT INTO task_testcase"),
                anyMap());
    }

    @Test
    void preservesAllThreeArgumentsWhenGeneratingExpectedOutput()
            throws Exception {
        String source = """
            import sys
            print("こんにちは" + sys.argv[1] + sys.argv[2] + sys.argv[3])
            """;
        List<String> arguments = List.of("あ", "9", "3");
        stubAnswerFiles(List.of(new AnswerFileRow(
                17, 107, "Arguments_ans.py", source)));
        when(executionService.execute(source, "py", arguments, ""))
                .thenReturn("こんにちはあ93");

        service.completeTestcases(
                List.of(new CompletionFileInput(
                        17,
                        List.of(new TestcaseService.TestcaseInput(
                                arguments, "", "", true)))),
                "teacher1");

        verify(executionService).execute(source, "py", arguments, "");
        ArgumentCaptor<Map<String, Object>> savedParameters =
                ArgumentCaptor.forClass(Map.class);
        verify(namedJdbc).update(
                contains("INSERT INTO task_testcase"),
                savedParameters.capture());
        assertEquals(
                "[\"あ\",\"9\",\"3\"]",
                savedParameters.getValue().get("args"));
    }

    @Test
    void splitsNewlineSeparatedArgumentsWhenSavingTestcases() throws Exception {
        String source = "import sys\nprint(sys.argv[1] + sys.argv[2])";
        stubAnswerFiles(List.of(new AnswerFileRow(
                19, 109, "PackedArgs_ans.py", source)));
        when(executionService.execute(
                source, "py", List.of("あ", "9"), ""))
                .thenReturn("あ9");

        service.completeTestcases(
                List.of(new CompletionFileInput(
                        19,
                        List.of(new TestcaseService.TestcaseInput(
                                List.of("あ\r\n9\r\n"), "", "", true)))) ,
                "teacher1");

        verify(executionService).execute(source, "py", List.of("あ", "9"), "");
        ArgumentCaptor<Map<String, Object>> savedParameters =
                ArgumentCaptor.forClass(Map.class);
        verify(namedJdbc).update(
                contains("INSERT INTO task_testcase"),
                savedParameters.capture());
        assertEquals(
                "[\"あ\",\"9\"]",
                savedParameters.getValue().get("args"));
    }

    @Test
    void passesEveryLineOfStandardInputWhenGeneratingExpectedOutput()
            throws Exception {
        String source = """
            print(input())
            print(int(input()) - int(input()))
            """;
        String standardInput = "りんご\n9\n3\n";
        stubAnswerFiles(List.of(new AnswerFileRow(
                18, 108, "ThreeInputs_ans.py", source)));
        when(executionService.execute(source, "py", List.of(), standardInput))
                .thenReturn("りんご\n6");

        List<String> outputs = service.generateExpectedOutputs(
                18,
                "teacher1",
                List.of(new TestcaseService.TestcaseInput(
                        List.of(), standardInput, "", true)));

        assertEquals(List.of("りんご\n6"), outputs);
        verify(executionService).execute(source, "py", List.of(), standardInput);
    }

    @Test
    void attemptsEveryFileEvenWhenOneNeedsArguments() throws Exception {
        String argumentSource = "import sys\nprint(sys.argv[1])";
        String noArgumentSource = "print('ready')";
        stubAnswerFiles(List.of(
                new AnswerFileRow(
                        13, 103, "Argument_ans.py", argumentSource),
                new AnswerFileRow(
                        14, 104, "Ready_ans.py", noArgumentSource)));
        when(executionService.execute(
                argumentSource, "py", List.of(), ""))
                .thenThrow(new ProgramExecutionService.ProgramExecutionException(
                        "引数がありません。"));
        when(executionService.execute(
                noArgumentSource, "py", List.of(), ""))
                .thenReturn("ready");

        TestcaseCompletionException error = assertThrows(
                TestcaseCompletionException.class,
                () -> service.completeTestcases(
                        List.of(
                                new CompletionFileInput(13, List.of()),
                                new CompletionFileInput(14, List.of())),
                        "teacher1"));

        assertEquals(1, error.issues().size());
        verify(executionService).execute(
                argumentSource, "py", List.of(), "");
        verify(executionService).execute(
                noArgumentSource, "py", List.of(), "");
        verify(namedJdbc, never()).queryForObject(
                contains("INSERT INTO task_testcase_set"),
                anyMap(),
                eq(Long.class));
    }

    @Test
    void doesNotDiscardATaskThatAlreadyHasStudentSubmissions() throws Exception {
        stubAnswerFiles(List.of(new AnswerFileRow(
                15, 105, "Submitted_ans.py", "print('ready')")));
        when(namedJdbc.queryForObject(
                contains("SELECT COUNT(*)"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(1);

        assertThrows(
                IllegalStateException.class,
                () -> service.discardPendingTasks(List.of(15), "teacher1"));

        verify(namedJdbc, never()).update(anyString(), anyMap());
    }

    private void stubAnswerFiles(List<AnswerFileRow> rows) throws Exception {
        when(namedJdbc.query(
                anyString(),
                anyMap(),
                ArgumentMatchers.<RowMapper<Object>>any()))
                .thenAnswer(invocation -> {
                    Map<?, ?> parameters = invocation.getArgument(1);
                    Object answerFileIds = parameters.get("answer_file_ids");
                    List<?> requestedIds = answerFileIds instanceof List<?> ids
                            ? ids
                            : (parameters.get("answer_file_id") == null
                                    ? List.of()
                                    : List.of(parameters.get("answer_file_id")));
                    RowMapper<Object> rowMapper = invocation.getArgument(2);
                    List<Object> records = new ArrayList<>();
                    for (AnswerFileRow row : rows) {
                        if (!requestedIds.contains(row.answerFileId())) {
                            continue;
                        }
                        ResultSet resultSet = mock(ResultSet.class);
                        when(resultSet.getInt("answer_file_id"))
                                .thenReturn(row.answerFileId());
                        when(resultSet.getInt("task_id"))
                                .thenReturn(row.taskId());
                        when(resultSet.getInt("nendo")).thenReturn(2026);
                        when(resultSet.getString("file_name"))
                                .thenReturn(row.fileName());
                        when(resultSet.getString("file_path"))
                                .thenReturn("2026年/J2A/解答/" + row.fileName());
                        when(resultSet.getString("source_code"))
                                .thenReturn(row.sourceCode());
                        when(resultSet.getString("class_id")).thenReturn("J2A");
                        when(resultSet.getString("kamoku")).thenReturn("Python");
                        when(resultSet.getString("kadai_name"))
                                .thenReturn(row.fileName().replace("_ans.py", ""));
                        records.add(rowMapper.mapRow(resultSet, records.size()));
                    }
                    return records;
                });
    }

    private record AnswerFileRow(
            int answerFileId,
            int taskId,
            String fileName,
            String sourceCode) {
    }
}
