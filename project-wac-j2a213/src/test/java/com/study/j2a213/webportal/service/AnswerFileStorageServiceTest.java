package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class AnswerFileStorageServiceTest {

    @Test
    void resolvesYearAndClassSpecificAnswerAndSubmissionPaths() {
        Path root = Path.of(
                System.getProperty("java.io.tmpdir"), "webportal-files");
        AnswerFileStorageService service =
                new AnswerFileStorageService(root.toString());

        assertEquals(
                root.toAbsolutePath().normalize().resolve(
                        Path.of("2026年", "J2A1", "解答", "Practice1_ans.py")),
                service.resolveAnswerFile(2026, "J2A1", "Practice1_ans.py"));
        assertEquals(
                root.toAbsolutePath().normalize().resolve(
                        Path.of("2026年", "J2A1", "Python", "Practice1", "01_1_Practice1.py")),
                service.resolveStudentSubmissionPath(
                        2026,
                        "J2A1",
                        "Python",
                        "Practice1",
                        "01_1_Practice1.py"));
        assertEquals(
                root.toAbsolutePath().normalize().resolve(
                        Path.of("2026年", "J2A1", "pokemon", "Practice1")),
                service.resolveTaskDirectory(
                        2026, "J2A1", "pokemon", "Practice1"));
    }

    @Test
    void findsAnswerFilesFromTheSelectedYearAndClassDirectory() throws IOException {
        Path root = Files.createTempDirectory("answer-file-storage-test");
        try {
            Path answerDirectory = root.resolve(
                    Path.of("2026年", "J2A1", "解答"));
            Files.createDirectories(answerDirectory);
            Path answerFile = answerDirectory.resolve("Practice1_ans.py");
            Files.writeString(answerFile, "print('answer')\n");
            Files.writeString(answerDirectory.resolve("notes.txt"), "ignore");
            Path nestedDirectory = Files.createDirectory(
                    answerDirectory.resolve("nested"));
            Files.writeString(
                    nestedDirectory.resolve("Nested_ans.py"),
                    "print('nested')\n");

            AnswerFileStorageService service =
                    new AnswerFileStorageService(root.toString());

            assertEquals(
                    List.of(answerFile),
                    service.findAnswerFiles(2026, "J2A1"));
            assertTrue(service.findAnswerFiles(2025, "J2A1").isEmpty());
        } finally {
            try (Stream<Path> paths = Files.walk(root)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    @Test
    void rejectsInvalidYearWhenResolvingAnswerDirectory() {
        AnswerFileStorageService service =
                new AnswerFileStorageService(
                        System.getProperty("java.io.tmpdir"));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.resolveAnswerDirectory(1999, "J2A1"));
    }
}
