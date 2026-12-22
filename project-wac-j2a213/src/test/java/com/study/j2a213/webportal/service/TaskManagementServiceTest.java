package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.study.j2a213.webportal.repository.UserRepository;

class TaskManagementServiceTest {

    @Test
    void softDeleteAndRestoreUseExistingDeletedColumns() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.isTeacherAssignedToClass("teacher1", 2026, "J2A"))
                .thenReturn(true);
        when(jdbc.update(contains("SET is_deleted = TRUE"), anyMap()))
                .thenReturn(2);
        when(jdbc.update(contains("SET is_deleted = FALSE"), anyMap()))
                .thenReturn(2);
        when(jdbc.query(
                contains("SELECT tm.task_id"),
                anyMap(),
                any(org.springframework.jdbc.core.RowMapper.class)))
                .thenAnswer(invocation -> List.of(101, 102));

        TaskManagementService service = new TaskManagementService(
                jdbc,
                userRepository,
                new AnswerFileStorageService(
                        System.getProperty("java.io.tmpdir")));

        assertEquals(
                2,
                service.softDeleteTasks(
                        "teacher1",
                        2026,
                        "J2A",
                        "Java",
                        List.of(101, 102)));
        assertEquals(
                2,
                service.restoreTasks("teacher1", List.of(101, 102)));
    }

    @Test
    void rejectsTaskOperationForUnauthorisedClass() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.isTeacherAssignedToClass(
                "teacher1", 2026, "OTHER"))
                .thenReturn(false);

        TaskManagementService service = new TaskManagementService(
                jdbc,
                userRepository,
                new AnswerFileStorageService(
                        System.getProperty("java.io.tmpdir")));

        assertThrows(
                SecurityException.class,
                () -> service.softDeleteSubject(
                        "teacher1", 2026, "OTHER", "Java"));
    }

    @Test
    void savesTaskOrderByReplacingKadaiNumbers() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.isTeacherAssignedToClass("teacher1", 2026, "J2A"))
                .thenReturn(true);
        when(jdbc.queryForList(contains("SELECT task_id"), anyMap(), eq(Integer.class)))
                .thenReturn(List.of(101, 102, 103));
        when(jdbc.update(contains("SET kadai_no = 100000"), anyMap()))
                .thenReturn(3);
        when(jdbc.update(contains("SET kadai_no = :kadai_no"), anyMap()))
                .thenReturn(1);

        TaskManagementService service = new TaskManagementService(
                jdbc,
                userRepository,
                new AnswerFileStorageService(
                        System.getProperty("java.io.tmpdir")));

        assertEquals(
                3,
                service.saveTaskOrder(
                        "teacher1",
                        2026,
                        "J2A",
                        "Java",
                        List.of(103, 101, 102)));
    }

    @Test
    void purgeSkipsYoungDeletedTasksAndDeletesExpiredAnswerFile()
            throws Exception {
        Path root = Files.createTempDirectory("task-purge-test");
        Path answerDirectory = Files.createDirectories(
                root.resolve("2026年/J2A/解答"));
        Path answerFile = answerDirectory.resolve("Practice_ans.java");
        Files.writeString(answerFile, "class Practice {}\n");

        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(jdbc.queryForList(
                contains("deleted_at <= :cutoff"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(List.of(101));
        when(jdbc.query(
                contains("SELECT af.file_path"),
                anyMap(),
                any(org.springframework.jdbc.core.RowMapper.class)))
                .thenAnswer(invocation -> List.of(
                        "2026年/J2A/解答/Practice_ans.java"));
        when(jdbc.queryForObject(
                contains("WHERE file_path = :file_path"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(0);
        when(jdbc.update(anyString(), anyMap())).thenReturn(1);

        TaskManagementService service = new TaskManagementService(
                jdbc,
                userRepository,
                new AnswerFileStorageService(root.toString()));

        assertEquals(1, service.purgeExpiredTasks());
        assertTrue(Files.notExists(answerFile));

        Files.deleteIfExists(answerDirectory);
        Files.deleteIfExists(root.resolve("2026年/J2A"));
        Files.deleteIfExists(root.resolve("2026年"));
        Files.deleteIfExists(root);
    }

    @Test
    void answerFileStorageRejectsPathsOutsideStorageRoot() {
        AnswerFileStorageService service =
                new AnswerFileStorageService(
                        System.getProperty("java.io.tmpdir"));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.resolveStoredAnswerFile(
                        "../../outside/file.java"));
    }
}
