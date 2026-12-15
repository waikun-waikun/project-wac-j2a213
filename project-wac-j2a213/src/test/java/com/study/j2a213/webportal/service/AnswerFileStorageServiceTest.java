package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;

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
    }

    @Test
    void parsesOnlyTheYearClassAnswerFolderLayout() {
        AnswerFileStorageService service =
                new AnswerFileStorageService(
                        System.getProperty("java.io.tmpdir"));

        assertEquals(
                new AnswerFileStorageService.AnswerLocation(
                        2026, "J2A1", "Practice1_ans.py"),
                service.parseUploadedAnswerPath(
                        "2026年/J2A1/解答/Practice1_ans.py"));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.parseUploadedAnswerPath(
                        "Python/Practice1_ans.py"));
    }
}
