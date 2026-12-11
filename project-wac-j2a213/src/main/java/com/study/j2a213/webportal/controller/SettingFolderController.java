
package com.study.j2a213.webportal.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.ArgumentAnalysisService;
import com.study.j2a213.webportal.service.SettingRegistrationService;
import com.study.j2a213.webportal.service.SettingService;

@RestController
@CrossOrigin(origins = {
    "http://127.0.0.1:5501",
    "http://localhost:5501"
}, allowCredentials = "true")
public class SettingFolderController {

    private final SettingService settingService;
    private final SettingRegistrationService registrationService;
    private final LoginService loginService;
    private final ArgumentAnalysisService argumentAnalysisService;

    public SettingFolderController(
            SettingService settingService,
            SettingRegistrationService registrationService,
            LoginService loginService,
            ArgumentAnalysisService argumentAnalysisService) {
        this.settingService = settingService;
        this.registrationService = registrationService;
        this.loginService = loginService;
        this.argumentAnalysisService = argumentAnalysisService;
    }

    // 一時保存先
    private static final Path TEMP_ROOT =
            Path.of(System.getProperty("java.io.tmpdir"), "webportal-setting");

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

        try {
            List<SettingRegistrationService.ClassSelection> classes =
                    request.classes().stream()
                            .map(selectedClass ->
                                    new SettingRegistrationService.ClassSelection(
                                            selectedClass.nendo(),
                                            selectedClass.classId()))
                            .toList();

            SettingRegistrationService.RegistrationResult result =
                    registrationService.registerTasks(
                            loginService.getLoginUserId(),
                            classes,
                            request.tempId());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("taskCount", result.tasks().size());
            response.put("tasks", result.tasks());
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


    @GetMapping("/Setting/files")
    public ResponseEntity<Map<String, Object>> getUploadedFiles(
            @RequestParam("tempId") String tempId) {

        String normalizedTempId = normalizeTempId(tempId);

        if (normalizedTempId == null) {
            return ResponseEntity.badRequest()
                    .body(error("一時保存IDの形式が正しくありません。"));
        }

        Path tempRoot = TEMP_ROOT.toAbsolutePath().normalize();
        Path tempDirectory = tempRoot.resolve(normalizedTempId).normalize();

        if (!tempDirectory.startsWith(tempRoot)) {
            return ResponseEntity.badRequest()
                    .body(error("不正な一時保存IDです。"));
        }

        if (!Files.isDirectory(tempRoot, LinkOption.NOFOLLOW_LINKS)
                || !Files.isDirectory(tempDirectory, LinkOption.NOFOLLOW_LINKS)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(error("アップロード情報が見つからないか、有効期限が切れています。"));
        }

        try {
            List<Path> extractedFiles =
                    settingService.Setting(tempDirectory.toString());

            List<Map<String, Object>> files = new ArrayList<>();

            for (Path path : extractedFiles) {
                Path normalizedPath = path.toAbsolutePath().normalize();

                if (!normalizedPath.startsWith(tempDirectory)
                        || !Files.isRegularFile(normalizedPath, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }

                String fileName = normalizedPath.getFileName().toString();
                String relativePath = tempDirectory.relativize(normalizedPath)
                        .toString()
                        .replace("\\", "/");
                String extension = fileName.substring(fileName.lastIndexOf('.') + 1)
                        .toLowerCase(Locale.ROOT);
                String sourceCode = argumentAnalysisService.supportsSourceSize(
                        Files.size(normalizedPath))
                                ? Files.readString(normalizedPath)
                                : null;

                Map<String, Object> item = new HashMap<>();
                item.put("fileName", fileName);
                item.put("relativePath", relativePath);
                item.put("extension", extension);
                item.put(
                        "argumentAnalysis",
                        argumentAnalysisService.analyze(sourceCode, extension));
                files.add(item);
            }

            files.sort((left, right) ->
                    String.valueOf(left.get("relativePath"))
                            .compareTo(String.valueOf(right.get("relativePath"))));

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("tempId", normalizedTempId);
            response.put("targetCount", files.size());
            response.put("files", files);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("アップロードファイル一覧の取得中にエラーが発生しました。"));
        }
    }


    @PostMapping(
        value = "/Setting/folder-upload",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Map<String, Object>> uploadFolder(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam("relativePaths") List<String> relativePaths) {

        Path tempDirectory = null;

        try {

            if (files == null || files.isEmpty()
                    || relativePaths == null
                    || files.size() != relativePaths.size()) {

                return ResponseEntity.badRequest()
                        .body(error("送信されたファイル情報が正しくありません。"));
            }

            String tempId = UUID.randomUUID().toString();

            Files.createDirectories(TEMP_ROOT);

            tempDirectory = TEMP_ROOT.resolve(tempId);
            Files.createDirectories(tempDirectory);

            for (int i = 0; i < files.size(); i++) {

                MultipartFile file = files.get(i);
                String relativePath = relativePaths.get(i);

                // 相対パスの検査
                Path relative = validateRelativePath(relativePath);

                // サーバー側でも課題ファイルか検査
                if (!isTargetFile(relative)) {
                    throw new IllegalArgumentException(
                            "課題ファイルではないファイルが送信されました。");
                }

                Path destination =
                        tempDirectory.resolve(relative).normalize();

                if (!destination.startsWith(tempDirectory)) {
                    throw new IllegalArgumentException(
                            "不正なファイルパスです。");
                }

                if (Files.exists(destination)) {
                    throw new IllegalArgumentException(
                            "同じパスのファイルが複数あります。");
                }

                Files.createDirectories(destination.getParent());

                try (var input = file.getInputStream()) {
                    Files.copy(input, destination);
                }
            }

            // 既存のSettingServiceで再検査
            List<Path> extractedFiles =
                    settingService.Setting(tempDirectory.toString());

            List<Map<String, String>> targets = new ArrayList<>();

            for (Path path : extractedFiles) {

                Map<String, String> item = new HashMap<>();

                item.put(
                    "fileName",
                    path.getFileName().toString()
                );

                item.put(
                    "relativePath",
                    tempDirectory.relativize(path)
                            .toString()
                            .replace("\\", "/")
                );

                targets.add(item);
            }

            Map<String, Object> response = new HashMap<>();

            response.put("success", true);
            response.put("tempId", tempId);
            response.put("receivedCount", files.size());
            response.put("targetCount", targets.size());
            response.put("targets", targets);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {

            deleteTemporaryDirectory(tempDirectory);

            return ResponseEntity.badRequest()
                    .body(error(e.getMessage()));

        } catch (Exception e) {

            e.printStackTrace();

            deleteTemporaryDirectory(tempDirectory);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("フォルダーの検査中にエラーが発生しました。"));
        }
    }


    // 相対パスの安全性を確認
    private Path validateRelativePath(String path) {

        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException(
                    "ファイルの相対パスがありません。");
        }

        String normalizedText = path.replace("\\", "/");

        if (normalizedText.startsWith("/")
                || normalizedText.matches("^[a-zA-Z]:.*")) {

            throw new IllegalArgumentException(
                    "不正なファイルパスです。");
        }

        Path relative = Path.of(normalizedText).normalize();

        if (relative.isAbsolute()
                || relative.startsWith("..")
                || relative.toString().isBlank()) {

            throw new IllegalArgumentException(
                    "不正なファイルパスです。");
        }

        return relative;
    }


    // 課題ファイルかどうか確認
    private boolean isTargetFile(Path path) {

        String fileName = path.getFileName().toString();

        return fileName.matches("(?i)^.+_ans\\.(java|py|sql)$");
    }

    // UUID形式の一時保存IDだけを受け付ける
    private String normalizeTempId(String tempId) {

        if (tempId == null) {
            return null;
        }

        try {
            String normalizedTempId = UUID.fromString(tempId).toString();
            return normalizedTempId.equalsIgnoreCase(tempId)
                    ? normalizedTempId
                    : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }


    // エラー応答
    private Map<String, Object> error(String message) {

        Map<String, Object> response = new HashMap<>();

        response.put("success", false);
        response.put("message", message);

        return response;
    }


    // 一時フォルダーを削除
    private void deleteTemporaryDirectory(Path directory) {

        if (directory == null || !Files.exists(directory)) {
            return;
        }

        try (var paths = Files.walk(directory)) {

            paths.sorted((a, b) -> b.compareTo(a))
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

    public record TaskRegistrationRequest(
            @NotEmpty List<@Valid ClassSelectionRequest> classes,
            @NotBlank String tempId) {
    }

    public record ClassSelectionRequest(
            @Min(2000) @Max(9999) int nendo,
            @NotBlank @Size(max = 4) String classId) {
    }
}
