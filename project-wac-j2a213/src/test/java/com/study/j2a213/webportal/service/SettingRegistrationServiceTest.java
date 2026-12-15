package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.study.j2a213.webportal.repository.UserRepository;

class SettingRegistrationServiceTest {

    private static final Path TEMP_ROOT =
            Path.of(System.getProperty("java.io.tmpdir"), "webportal-setting");

    private Path uploadDirectory;

    @BeforeEach
    void createUploadedAnswerFiles() throws IOException {
        uploadDirectory = TEMP_ROOT.resolve(UUID.randomUUID().toString());
        for (String classId : List.of("J2A", "J2B")) {
            Path answerDirectory = uploadDirectory.resolve(
                    Path.of("2026年", classId, "解答"));
            Files.createDirectories(answerDirectory);
            Files.writeString(answerDirectory.resolve("A_ans.py"), "print('A')\n");
            Files.writeString(answerDirectory.resolve("B_ans.py"), "print('B')\n");
        }
    }

    @AfterEach
    void removeUploadedAnswerFiles() throws IOException {
        if (uploadDirectory == null || !Files.exists(uploadDirectory)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(uploadDirectory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    @Test
    void registersEachFileInEverySelectedClassWithSequentialNumbers()
            throws IOException {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.isTeacherAssignedToClass(
                anyString(),
                anyInt(),
                anyString()))
                .thenReturn(true);
        when(jdbc.queryForObject(
                contains("SELECT COALESCE"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(3);
        when(jdbc.queryForObject(
                contains("INSERT INTO task_m"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(101, 102, 103, 104);

        SettingRegistrationService service = new SettingRegistrationService(
                jdbc,
                new SettingService(),
                userRepository,
                new AnswerFileStorageService(
                        TEMP_ROOT.resolve("answer-files").toString()));

        SettingRegistrationService.RegistrationResult result =
                service.registerTasks(
                        "teacher1",
                        List.of(
                                new SettingRegistrationService.ClassSelection(
                                        2026, "J2A"),
                                new SettingRegistrationService.ClassSelection(
                                        2026, "J2B")),
                        uploadDirectory.getFileName().toString());

        assertEquals(4, result.tasks().size());
        assertEquals(
                List.of(3, 4, 3, 4),
                result.tasks().stream()
                        .map(SettingRegistrationService.RegisteredTask::kadaiNo)
                        .toList());
        assertEquals(
                List.of("A", "B", "A", "B"),
                result.tasks().stream()
                        .map(SettingRegistrationService.RegisteredTask::kadaiName)
                        .toList());
        assertEquals(
                List.of("J2A", "J2A", "J2B", "J2B"),
                result.tasks().stream()
                        .map(SettingRegistrationService.RegisteredTask::classId)
                        .toList());
        assertEquals(
                List.of("Python", "Python", "Python", "Python"),
                result.tasks().stream()
                        .map(SettingRegistrationService.RegisteredTask::kamoku)
                        .toList());
        assertEquals(
                List.of(
                        "2026年/J2A/解答/A_ans.py",
                        "2026年/J2A/解答/B_ans.py",
                        "2026年/J2B/解答/A_ans.py",
                        "2026年/J2B/解答/B_ans.py"),
                result.tasks().stream()
                        .map(SettingRegistrationService.RegisteredTask::relativePath)
                        .toList());

        verify(userRepository, times(2))
                .isTeacherAssignedToClass(anyString(), anyInt(), anyString());
        verify(jdbc, times(2))
                .queryForObject(
                        contains("SELECT COALESCE"),
                        anyMap(),
                        eq(Integer.class));
        verify(jdbc, times(4))
                .update(contains("INSERT INTO task_answer_file"), anyMap());
    }

    @Test
    void rejectsAnySelectedClassNotAssignedToTeacher() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.isTeacherAssignedToClass(
                "teacher1",
                2026,
                "J2B"))
                .thenReturn(false);

        SettingRegistrationService service = new SettingRegistrationService(
                jdbc,
                new SettingService(),
                userRepository,
                new AnswerFileStorageService(
                        TEMP_ROOT.resolve("answer-files").toString()));

        assertThrows(
                SecurityException.class,
                () -> service.registerTasks(
                        "teacher1",
                        List.of(new SettingRegistrationService.ClassSelection(
                                2026, "J2B")),
                        uploadDirectory.getFileName().toString()));
    }
}
