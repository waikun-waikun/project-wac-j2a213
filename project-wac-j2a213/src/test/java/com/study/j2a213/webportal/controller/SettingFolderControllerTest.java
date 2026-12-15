package com.study.j2a213.webportal.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.SettingRegistrationService;

class SettingFolderControllerTest {

    private static final Path TEMP_ROOT =
            Path.of(System.getProperty("java.io.tmpdir"), "webportal-setting");

    private Path uploadDirectory;

    @AfterEach
    void removeUploadDirectory() throws IOException {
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
    void derivesSubjectFromTopLevelDroppedFolder() throws IOException {
        SettingRegistrationService registrationService =
                mock(SettingRegistrationService.class);
        LoginService loginService = mock(LoginService.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(loginService.isLogin()).thenReturn(true);
        when(loginService.getLoginUserRole()).thenReturn("TEACHER");
        when(loginService.getLoginUserId()).thenReturn("teacher1");
        when(userRepository.findTeacherClasses("teacher1"))
                .thenReturn(List.of(
                        new UserRepository.AssignedClass(2026, "J2A")));

        SettingFolderController controller = new SettingFolderController(
                registrationService,
                loginService,
                userRepository);
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "Practice1_ans.java",
                "text/plain",
                "print('ok')".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        ResponseEntity<Map<String, Object>> response =
                controller.uploadAnswerFiles(
                        List.of(file),
                        List.of("pokemon/java/Judge/Practice1_ans.java"));

        assertEquals(200, response.getStatusCode().value());
        Map<?, ?> fileSubjects =
                (Map<?, ?>) response.getBody().get("fileSubjects");
        assertEquals("pokemon", fileSubjects.get("Practice1_ans.java"));
        String tempId = (String) response.getBody().get("tempId");
        uploadDirectory = TEMP_ROOT.resolve(UUID.fromString(tempId).toString());
        verify(loginService).setPendingUploadTempId(tempId);
    }
}
