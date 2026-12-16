package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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

    private Path storageRoot;
    private Path uploadDirectory;
    private String tempId;

    @BeforeEach
    void createAnswerFiles() throws IOException {
        storageRoot = Files.createTempDirectory("webportal-answer-storage");
        tempId = UUID.randomUUID().toString();
        uploadDirectory = TEMP_ROOT.resolve(tempId);
        Files.createDirectories(uploadDirectory);
        Files.writeString(uploadDirectory.resolve("A_ans.py"), "print('A')\n");
        Files.writeString(uploadDirectory.resolve("B_ans.py"), "print('B')\n");
    }

    @AfterEach
    void removeAnswerFiles() throws IOException {
        for (Path directory : List.of(storageRoot, uploadDirectory)) {
            if (directory != null && Files.exists(directory)) {
                try (Stream<Path> paths = Files.walk(directory)) {
                    for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                        Files.deleteIfExists(path);
                    }
                }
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
        when(jdbc.queryForObject(
                contains("INSERT INTO task_answer_file"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(201, 202, 203, 204);

        SettingRegistrationService service = new SettingRegistrationService(
                jdbc,
                userRepository,
                new AnswerFileStorageService(
                        storageRoot.toString()));

        SettingRegistrationService.RegistrationResult result =
                service.registerTasks(
                        "teacher1",
                        List.of(
                                new SettingRegistrationService.ClassSelection(
                                        2026, "J2A"),
                                new SettingRegistrationService.ClassSelection(
                                        2026, "J2B")),
                        tempId);

        assertEquals(4, result.tasks().size());
        assertEquals(
                List.of(201, 202, 203, 204),
                result.tasks().stream()
                        .map(SettingRegistrationService.RegisteredTask::answerFileId)
                        .toList());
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
        assertEquals(
                "print('A')\n",
                Files.readString(storageRoot.resolve(
                        Path.of("2026年", "J2A", "解答", "A_ans.py"))));
        assertTrue(Files.isDirectory(
                storageRoot.resolve(Path.of("2026年", "J2A", "Python", "A"))));
        assertEquals(
                "print('B')\n",
                Files.readString(storageRoot.resolve(
                        Path.of("2026年", "J2B", "解答", "B_ans.py"))));
        assertTrue(Files.isDirectory(
                storageRoot.resolve(Path.of("2026年", "J2B", "Python", "B"))));

        verify(userRepository, times(2))
                .isTeacherAssignedToClass(anyString(), anyInt(), anyString());
        verify(jdbc, times(2))
                .queryForObject(
                        contains("SELECT COALESCE"),
                        anyMap(),
                        eq(Integer.class));
        verify(jdbc, times(4))
                .queryForObject(
                        contains("INSERT INTO task_answer_file"),
                        anyMap(),
                        eq(Integer.class));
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
                userRepository,
                new AnswerFileStorageService(
                        storageRoot.toString()));

        assertThrows(
                SecurityException.class,
                () -> service.registerTasks(
                        "teacher1",
                        List.of(new SettingRegistrationService.ClassSelection(
                                2026, "J2B")),
                        tempId));
    }

    @Test
    void usesUploadedFolderNamesAsSubjects() throws IOException {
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
                .thenReturn(1);
        when(jdbc.queryForObject(
                contains("INSERT INTO task_m"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(101, 102);
        when(jdbc.queryForObject(
                contains("INSERT INTO task_answer_file"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(201, 202);

        SettingRegistrationService service = new SettingRegistrationService(
                jdbc,
                userRepository,
                new AnswerFileStorageService(storageRoot.toString()));

        SettingRegistrationService.RegistrationResult result =
                service.registerTasks(
                        "teacher1",
                        List.of(
                                new SettingRegistrationService.ClassSelection(
                                        2026, "J2A")),
                        tempId,
                        Map.of(
                                "A_ans.py", "生物",
                                "B_ans.py", "化学"));

        assertEquals(
                List.of("生物", "化学"),
                result.tasks().stream()
                        .map(SettingRegistrationService.RegisteredTask::kamoku)
                        .toList());
    }

    @Test
    void rejectsAnswerFilenameAlreadyRegisteredInDatabase() throws IOException {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.isTeacherAssignedToClass(
                "teacher1",
                2026,
                "J2A"))
                .thenReturn(true);
        when(jdbc.queryForObject(
                contains("SELECT COUNT(*)"),
                anyMap(),
                eq(Integer.class)))
                .thenReturn(1);

        Path existingFile = storageRoot.resolve(
                Path.of("2026年", "J2A", "解答", "A_ans.py"));
        Files.createDirectories(existingFile.getParent());
        Files.writeString(existingFile, "existing\n");

        SettingRegistrationService service = new SettingRegistrationService(
                jdbc,
                userRepository,
                new AnswerFileStorageService(storageRoot.toString()));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.registerTasks(
                        "teacher1",
                        List.of(new SettingRegistrationService.ClassSelection(
                                2026, "J2A")),
                        tempId));
        assertEquals("existing\n", Files.readString(existingFile));
        verify(jdbc).queryForObject(
                contains("SELECT COUNT(*)"),
                anyMap(),
                eq(Integer.class));
    }
}
