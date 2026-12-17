package com.study.j2a213.webportal.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.SettingRegistrationService;

@RestController
@CrossOrigin(origins = {
    "http://127.0.0.1:5501",
    "http://localhost:5501"
}, allowCredentials = "true")
public class SettingFolderController {

    private static final Path TEMP_ROOT =
            Path.of(System.getProperty("java.io.tmpdir"), "webportal-setting");

    private final SettingRegistrationService registrationService;
    private final LoginService loginService;
    private final UserRepository userRepository;

    public SettingFolderController(
            SettingRegistrationService registrationService,
            LoginService loginService,
            UserRepository userRepository) {
        this.registrationService = registrationService;
        this.loginService = loginService;
        this.userRepository = userRepository;
    }

    @PostMapping(
        value = "/Setting/answer-upload",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Map<String, Object>> uploadAnswerFiles(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(value = "filePaths", required = false)
                    List<String> filePaths) {
        if (!loginService.isLogin()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(error("ログインしてください。"));
        }
        if (!"TEACHER".equalsIgnoreCase(loginService.getLoginUserRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("教師アカウントでログインしてください。"));
        }
        if (userRepository.findTeacherClasses(loginService.getLoginUserId()).isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("教師の担当クラスがありません。"));
        }

        Path tempDirectory = null;
        try {
            if (files == null || files.isEmpty()) {
                throw new IllegalArgumentException(
                        "模範解答ファイルを選択してください。");
            }
            if (filePaths != null && filePaths.size() != files.size()) {
                throw new IllegalArgumentException(
                        "ファイルとフォルダー情報の件数が一致しません。");
            }

            String tempId = UUID.randomUUID().toString();
            Files.createDirectories(TEMP_ROOT);
            tempDirectory = TEMP_ROOT.resolve(tempId);
            Files.createDirectory(tempDirectory);

            Set<String> uniqueNames = new HashSet<>();
            List<String> fileNames = new ArrayList<>();
            Map<String, String> fileSubjects = new LinkedHashMap<>();
            for (int index = 0; index < files.size(); index++) {
                MultipartFile file = files.get(index);
                String originalName = file.getOriginalFilename();
                if (originalName == null || originalName.isBlank()) {
                    throw new IllegalArgumentException(
                            "ファイル名を取得できませんでした。");
                }

                String normalizedName = originalName.replace('\\', '/');
                String fileName = normalizedName.substring(
                        normalizedName.lastIndexOf('/') + 1);
                if (!fileName.matches("(?i)^.+_ans\\.(java|py|sql)$")) {
                    throw new IllegalArgumentException(
                            "「*_ans.java / *_ans.py / *_ans.sql」形式のファイルを選択してください。");
                }
                if (!uniqueNames.add(fileName.toLowerCase(Locale.ROOT))) {
                    throw new IllegalArgumentException(
                            "同じ名前の模範解答ファイルが複数あります。");
                }

                Path destination = tempDirectory.resolve(fileName).normalize();
                if (!destination.startsWith(tempDirectory)) {
                    throw new IllegalArgumentException("不正なファイル名です。");
                }
                try (var input = file.getInputStream()) {
                    Files.copy(input, destination);
                }
                fileNames.add(fileName);
                String relativePath = filePaths == null
                        ? fileName
                        : filePaths.get(index);
                fileSubjects.put(
                        fileName,
                        subjectNameFromPath(relativePath, fileName));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("tempId", tempId);
            response.put("files", fileNames);
            response.put("fileSubjects", fileSubjects);
            loginService.setPendingUploadTempId(tempId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            deleteTemporaryDirectory(tempDirectory);
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        } catch (IOException e) {
            deleteTemporaryDirectory(tempDirectory);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("模範解答ファイルのアップロードに失敗しました。"));
        }
    }

    @DeleteMapping("/Setting/answer-upload")
    public ResponseEntity<Map<String, Object>> discardAnswerFiles(
            @RequestParam("tempId") String tempId) {
        if (!loginService.isLogin()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(error("ログインしてください。"));
        }
        if (!"TEACHER".equalsIgnoreCase(loginService.getLoginUserRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("教師アカウントでログインしてください。"));
        }
        if (!loginService.isPendingUploadTempId(tempId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("この一時保存ファイルは破棄できません。"));
        }

        try {
            String normalizedTempId = UUID.fromString(tempId).toString();
            if (!normalizedTempId.equalsIgnoreCase(tempId)) {
                throw new IllegalArgumentException(
                        "一時保存IDの形式が正しくありません。");
            }

            Path root = TEMP_ROOT.toAbsolutePath().normalize();
            Path directory = root.resolve(normalizedTempId).normalize();
            if (!directory.startsWith(root)) {
                throw new IllegalArgumentException(
                        "一時保存先が正しくありません。");
            }
            if (Files.exists(directory, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                try (var paths = Files.walk(directory)) {
                    for (Path path : paths.sorted(
                            java.util.Comparator.reverseOrder()).toList()) {
                        Files.deleteIfExists(path);
                    }
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            loginService.clearPendingUploadTempId();
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("一時保存した模範解答ファイルを破棄できませんでした。"));
        }
    }

    @PostMapping(
        value = "/Setting/register-task",
        consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, Object>> registerTask(
            @Valid @RequestBody TaskRegistrationRequest request) {

        if (!loginService.isLogin()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(error("ログインしてください。"));
        }
        if (!"TEACHER".equalsIgnoreCase(loginService.getLoginUserRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("教師アカウントでログインしてください。"));
        }
        if (!loginService.isPendingUploadTempId(request.tempId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("アップロードした一時保存情報が見つかりません。"));
        }
        if (!loginService.getPendingAnswerFileIds().isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(error("前回の課題設定を完了または破棄してください。"));
        }

        try {
            List<SettingRegistrationService.ClassSelection> classes =
                    request.classes().stream()
                            .map(selectedClass ->
                                    new SettingRegistrationService.ClassSelection(
                                            selectedClass.nendo(),
                                            selectedClass.classId()))
                            .toList();

            List<SettingRegistrationService.StagedAnswerFileData> stagedFiles =
                    registrationService.inspectStagedTasks(
                            loginService.getLoginUserId(),
                            classes,
                            request.tempId(),
                            request.fileSubjects());
            loginService.setPendingTaskRegistration(
                    request.tempId(),
                    classes.stream()
                            .map(selectedClass ->
                                    new LoginService.PendingTaskClass(
                                            selectedClass.nendo(),
                                            selectedClass.classId()))
                            .toList(),
                    request.fileSubjects());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("taskCount", stagedFiles.size() * classes.size());
            response.put("tempId", request.tempId());
            response.put("fileCount", stagedFiles.size());
            return ResponseEntity.ok(response);

        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error(e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(error(e.getMessage()));

        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(error(
                            "同じ課題番号が登録済みか、登録内容がデータベース制約に違反しています。"));

        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("模範解答ファイルの読み込みに失敗しました。"));
        }
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }

    private void deleteTemporaryDirectory(Path directory) {
        if (directory == null || !Files.exists(directory)) {
            return;
        }
        try (var paths = Files.walk(directory)) {
            paths.sorted((left, right) -> right.compareTo(left))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    });
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void deleteUploadedDirectory(String tempId) {
        Path root = TEMP_ROOT.toAbsolutePath().normalize();
        Path directory = root.resolve(UUID.fromString(tempId).toString()).normalize();
        if (directory.startsWith(root)) {
            deleteTemporaryDirectory(directory);
        }
    }

    private String subjectNameFromPath(String relativePath, String fileName) {
        if (relativePath == null || relativePath.isBlank()) {
            return defaultSubjectName(fileName);
        }

        String normalized = relativePath.replace('\\', '/')
                .replaceFirst("^/+", "");
        String[] segments = normalized.split("/");
        if (segments.length == 0
                || segments[segments.length - 1].isBlank()
                || !fileName.equals(segments[segments.length - 1])) {
            throw new IllegalArgumentException(
                    "ファイルのフォルダー情報が正しくありません。");
        }
        for (String segment : segments) {
            if (segment.isBlank() || ".".equals(segment) || "..".equals(segment)) {
                throw new IllegalArgumentException(
                        "ファイルのフォルダー情報が正しくありません。");
            }
        }
        if (segments.length == 1) {
            return defaultSubjectName(fileName);
        }
        return validateSubjectName(segments[0]);
    }

    private String defaultSubjectName(String fileName) {
        int extensionSeparator = fileName.lastIndexOf('.');
        if (extensionSeparator < 0) {
            throw new IllegalArgumentException("ファイル形式を判定できません。");
        }
        return switch (fileName.substring(extensionSeparator + 1)
                .toLowerCase(Locale.ROOT)) {
            case "java" -> "Java";
            case "py" -> "Python";
            case "sql" -> "SQL";
            default -> throw new IllegalArgumentException(
                    "対応していないファイル形式です。");
        };
    }

    private String validateSubjectName(String subjectName) {
        String normalized = subjectName.trim();
        if (normalized.isBlank()
                || normalized.length() > 50
                || normalized.contains("/")
                || normalized.contains("\\")
                || normalized.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(
                    "科目名は1～50文字で設定してください。");
        }
        return normalized;
    }

    public record TaskRegistrationRequest(
            @NotEmpty List<@Valid ClassSelectionRequest> classes,
            @NotBlank String tempId,
            Map<String, String> fileSubjects) {
        public TaskRegistrationRequest(
                List<ClassSelectionRequest> classes,
                String tempId) {
            this(classes, tempId, Map.of());
        }
    }

    public record ClassSelectionRequest(
            @Min(2000) @Max(9999) int nendo,
            @NotBlank @Size(max = 4) String classId) {
    }
}
