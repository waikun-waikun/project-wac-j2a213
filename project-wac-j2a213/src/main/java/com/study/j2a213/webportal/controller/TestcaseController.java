package com.study.j2a213.webportal.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.ArgumentAnalysisService;
import com.study.j2a213.webportal.service.ProgramExecutionService.ProgramExecutionException;
import com.study.j2a213.webportal.service.ProgramExecutionService;
import com.study.j2a213.webportal.service.SettingRegistrationService;
import com.study.j2a213.webportal.service.TestcaseService;
import com.study.j2a213.webportal.service.TestcaseService.CompletionFileInput;
import com.study.j2a213.webportal.service.TestcaseService.TestcaseCompletionException;
import com.study.j2a213.webportal.service.TestcaseService.TestcaseInput;

@RestController
@CrossOrigin(origins = {
    "http://127.0.0.1:5501",
    "http://localhost:5501"
}, allowCredentials = "true")
public class TestcaseController {

    private final TestcaseService testcaseService;
    private final LoginService loginService;
    private final SettingRegistrationService registrationService;
    private final ProgramExecutionService programExecutionService;
    private final ArgumentAnalysisService argumentAnalysisService;

    public TestcaseController(
            TestcaseService testcaseService,
            LoginService loginService,
            SettingRegistrationService registrationService,
            ProgramExecutionService programExecutionService,
            ArgumentAnalysisService argumentAnalysisService) {
        this.testcaseService = testcaseService;
        this.loginService = loginService;
        this.registrationService = registrationService;
        this.programExecutionService = programExecutionService;
        this.argumentAnalysisService = argumentAnalysisService;
    }

    @GetMapping("/Setting/testcases/files")
    public ResponseEntity<Map<String, Object>> listAnswerFiles(
            @RequestParam(value = "answerFileIds", required = false)
                    List<Integer> answerFileIds,
            @RequestParam(value = "tempId", required = false) String tempId) {
        if (!loginService.isLogin()) {
            return failure(HttpStatus.UNAUTHORIZED, "ログインしてください。");
        }

        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            if (tempId != null && !tempId.isBlank()) {
                response.put("files", stagedFileList(tempId));
            } else {
                response.put("files", testcaseService.listAnswerFiles(
                        answerFileIds == null ? List.of() : answerFileIds,
                        loginService.getLoginUserId()));
            }
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @GetMapping("/Setting/testcases")
    public ResponseEntity<Map<String, Object>> getTestcases(
            @RequestParam("answerFileId") int answerFileId,
            @RequestParam(value = "tempId", required = false) String tempId) {
        if (!loginService.isLogin()) {
            return failure(HttpStatus.UNAUTHORIZED, "ログインしてください。");
        }

        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            if (tempId != null && !tempId.isBlank()) {
                SettingRegistrationService.StagedAnswerFileData staged =
                        stagedFile(tempId, answerFileId);
                String extension = extensionOf(staged.fileName());
                response.put("answerFile", Map.of(
                        "testcases", List.of(),
                        "answerFileId", answerFileId,
                        "sourceCode", staged.sourceCode(),
                        "argumentAnalysis", argumentAnalysisService.analyze(
                                staged.sourceCode(), extension)));
            } else {
                response.put("answerFile", testcaseService.getAnswerFile(
                        answerFileId, loginService.getLoginUserId()));
            }
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PostMapping("/Setting/testcases/save")
    public ResponseEntity<Map<String, Object>> saveTestcases(
            @RequestBody SaveRequest request) {
        if (!loginService.isLogin()) {
            return failure(HttpStatus.UNAUTHORIZED, "ログインしてください。");
        }

        try {
            if (request.tempId() != null && !request.tempId().isBlank()) {
                stagedFile(request.tempId(), request.answerFileId());
            } else {
            testcaseService.saveTestcases(
                    request.answerFileId(),
                    loginService.getLoginUserId(),
                    request.testcases());
            }
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "テストケースを保存しました。");
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PostMapping("/Setting/testcases/run")
    public ResponseEntity<Map<String, Object>> generateExpectedOutputs(
            @RequestBody SaveRequest request) {
        if (!loginService.isLogin()) {
            return failure(HttpStatus.UNAUTHORIZED, "ログインしてください。");
        }

        try {
            List<String> outputs;
            if (request.tempId() != null && !request.tempId().isBlank()) {
                SettingRegistrationService.StagedAnswerFileData staged =
                        stagedFile(request.tempId(), request.answerFileId());
                String extension = extensionOf(staged.fileName());
                if ("sql".equals(extension)) {
                    throw new IllegalArgumentException(
                            "SQLファイルの期待出力は自動生成できません。");
                }
                outputs = request.testcases().stream()
                        .map(testcase -> programExecutionService.execute(
                                staged.sourceCode(),
                                extension,
                                testcase.args(),
                                testcase.stdin()))
                        .toList();
            } else {
                outputs = testcaseService.generateExpectedOutputs(
                        request.answerFileId(),
                        loginService.getLoginUserId(),
                        request.testcases());
            }
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("expectedOutputs", outputs);
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (ProgramExecutionException e) {
            return failure(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
        }
    }

    @PostMapping("/Setting/testcases/complete")
    @Transactional
    public ResponseEntity<Map<String, Object>> completeTestcases(
            @RequestBody CompletionRequest request) {
        if (!loginService.isLogin()) {
            return failure(HttpStatus.UNAUTHORIZED, "ログインしてください。");
        }
        if (!"TEACHER".equalsIgnoreCase(loginService.getLoginUserRole())) {
            return failure(HttpStatus.FORBIDDEN, "教師アカウントでログインしてください。");
        }
        if (request == null || request.files() == null
                || request.files().stream().anyMatch(file -> file == null)) {
            return failure(
                    HttpStatus.BAD_REQUEST,
                    "完了する模範解答ファイルが正しく指定されていません。");
        }

        if (request.tempId() != null && !request.tempId().isBlank()) {
            return completeStagedTestcases(request);
        }

        List<Integer> pendingIds = loginService.getPendingAnswerFileIds();
        Set<Integer> requestedIds = new HashSet<>();
        request.files().forEach(file -> requestedIds.add(file.answerFileId()));
        if (!pendingIds.isEmpty()
                && !Set.copyOf(pendingIds).equals(requestedIds)) {
            return failure(
                    HttpStatus.FORBIDDEN,
                    "今回登録した模範解答ファイルをすべて選択してください。");
        }

        try {
            testcaseService.completeTestcases(
                    request.files(), loginService.getLoginUserId());
            loginService.clearPendingAnswerFileIds();
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "課題設定を完了しました。");
            response.put("completedFileCount", request.files().size());
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (TestcaseCompletionException e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", e.getMessage());
            response.put("issues", e.issues());
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(response);
        }
    }

    @DeleteMapping("/Setting/testcases/discard")
    public ResponseEntity<Map<String, Object>> discardPendingTestcases() {
        if (!loginService.isLogin()) {
            return failure(HttpStatus.UNAUTHORIZED, "ログインしてください。");
        }
        if (!"TEACHER".equalsIgnoreCase(loginService.getLoginUserRole())) {
            return failure(HttpStatus.FORBIDDEN, "教師アカウントでログインしてください。");
        }

        try {
            LoginService.PendingTaskRegistration pending =
                    loginService.getPendingTaskRegistration();
            if (pending != null) {
                deleteStagedDirectory(pending.tempId());
                loginService.clearPendingTaskRegistration();
                loginService.clearPendingUploadTempId();
                loginService.clearPendingAnswerFileIds();
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                return ResponseEntity.ok(response);
            }
            testcaseService.discardPendingTasks(
                    loginService.getPendingAnswerFileIds(),
                    loginService.getLoginUserId());
            loginService.clearPendingAnswerFileIds();
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            return failure(HttpStatus.CONFLICT, e.getMessage());
        } catch (IOException e) {
            return failure(HttpStatus.INTERNAL_SERVER_ERROR,
                    "一時保存した課題設定を破棄できませんでした。");
        }
    }

    private List<SettingRegistrationService.StagedAnswerFileData> stagedFiles(
            String tempId) {
        LoginService.PendingTaskRegistration pending =
                loginService.getPendingTaskRegistration();
        if (pending == null || !tempId.equals(pending.tempId())) {
            throw new IllegalArgumentException(
                    "テストケース設定の一時情報が見つかりません。");
        }
        List<SettingRegistrationService.ClassSelection> classes =
                pending.classes().stream()
                        .map(selectedClass ->
                                new SettingRegistrationService.ClassSelection(
                                        selectedClass.nendo(),
                                        selectedClass.classId()))
                        .toList();
        try {
            return registrationService.inspectStagedTasks(
                    loginService.getLoginUserId(),
                    classes,
                    pending.tempId(),
                    pending.fileSubjects());
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "一時保存した模範解答を読み込めませんでした。", e);
        }
    }

    private SettingRegistrationService.StagedAnswerFileData stagedFile(
            String tempId,
            int answerFileId) {
        List<SettingRegistrationService.StagedAnswerFileData> files =
                stagedFiles(tempId);
        int index = answerFileId - 1;
        if (index < 0 || index >= files.size()) {
            throw new IllegalArgumentException(
                    "模範解答ファイルが正しく指定されていません。");
        }
        return files.get(index);
    }

    private List<Map<String, Object>> stagedFileList(String tempId) {
        List<SettingRegistrationService.StagedAnswerFileData> files =
                stagedFiles(tempId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (int index = 0; index < files.size(); index++) {
            SettingRegistrationService.StagedAnswerFileData file =
                    files.get(index);
            Map<String, Object> item = new HashMap<>();
            item.put("answerFileId", index + 1);
            item.put("fileName", file.fileName());
            item.put("filePath", "pending/" + file.fileName());
            item.put("extension", extensionOf(file.fileName()));
            item.put("nendo", file.nendo());
            item.put("classId", file.classId());
            item.put("kamoku", file.subjectName());
            item.put("kadaiName", fileNameWithoutExtension(file.fileName()));
            result.add(item);
        }
        return result;
    }

    private ResponseEntity<Map<String, Object>> completeStagedTestcases(
            CompletionRequest request) {
        try {
            List<SettingRegistrationService.StagedAnswerFileData> staged =
                    stagedFiles(request.tempId());
            if (request.files().size() != staged.size()) {
                throw new IllegalArgumentException(
                        "全ての模範解答ファイルをテストケース設定に含めてください。");
            }

            Map<String, List<TestcaseInput>> testcasesByFile =
                    new HashMap<>();
            for (CompletionFileInput file : request.files()) {
                int index = file.answerFileId() - 1;
                if (index < 0 || index >= staged.size()) {
                    throw new IllegalArgumentException(
                            "模範解答ファイルが正しく指定されていません。");
                }
                SettingRegistrationService.StagedAnswerFileData stagedFile =
                        staged.get(index);
                String extension = extensionOf(stagedFile.fileName());
                List<TestcaseInput> generated = new ArrayList<>();
                List<TestcaseInput> testcases = file.testcases() == null
                        ? List.of()
                        : file.testcases();
                if ("sql".equals(extension)) {
                    if (!testcases.isEmpty()) {
                        throw new IllegalArgumentException(
                                "SQL課題にテストケースは設定できません。");
                    }
                } else if (testcases.isEmpty()) {
                    programExecutionService.execute(
                            stagedFile.sourceCode(), extension, List.of(), "");
                } else {
                    for (TestcaseInput testcase : testcases) {
                        String output = programExecutionService.execute(
                                stagedFile.sourceCode(),
                                extension,
                                testcase.args(),
                                testcase.stdin());
                        generated.add(new TestcaseInput(
                                testcase.args(),
                                testcase.stdin(),
                                output,
                                testcase.isPublic()));
                    }
                }
                testcasesByFile.put(
                        stagedFile.fileName(),
                        List.copyOf(generated));
            }

            LoginService.PendingTaskRegistration pending =
                    loginService.getPendingTaskRegistration();
            List<SettingRegistrationService.ClassSelection> classes =
                    pending.classes().stream()
                            .map(selectedClass ->
                                    new SettingRegistrationService.ClassSelection(
                                            selectedClass.nendo(),
                                            selectedClass.classId()))
                            .toList();
            SettingRegistrationService.RegistrationResult registered =
                    registrationService.registerTasks(
                            loginService.getLoginUserId(),
                            classes,
                            pending.tempId(),
                            pending.fileSubjects());

            for (SettingRegistrationService.RegisteredTask task :
                    registered.tasks()) {
                String fileName = task.relativePath()
                        .substring(task.relativePath().lastIndexOf('/') + 1);
                List<TestcaseInput> testcases =
                        testcasesByFile.getOrDefault(fileName, List.of());
                testcaseService.saveTestcases(
                        task.answerFileId(),
                        loginService.getLoginUserId(),
                        testcases);
            }

            loginService.clearPendingTaskRegistration();
            loginService.clearPendingUploadTempId();
            loginService.clearPendingAnswerFileIds();
            deleteStagedDirectory(pending.tempId());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "課題設定を完了しました。");
            response.put(
                    "completedFileCount",
                    registered.tasks().size());
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IOException e) {
            return failure(HttpStatus.INTERNAL_SERVER_ERROR,
                    "課題設定を保存できませんでした。");
        } catch (ProgramExecutionException e) {
            return failure(HttpStatus.UNPROCESSABLE_ENTITY,
                    "模範解答を実行できませんでした。 詳細: " + e.getMessage());
        }
    }

    private String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0
                ? ""
                : fileName.substring(dot + 1).toLowerCase();
    }

    private String fileNameWithoutExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? fileName : fileName.substring(0, dot);
    }

    private void deleteStagedDirectory(String tempId) throws IOException {
        Path root = Path.of(
                System.getProperty("java.io.tmpdir"),
                "webportal-setting").toAbsolutePath().normalize();
        Path directory = root.resolve(tempId).normalize();
        if (directory.startsWith(root)
                && Files.isDirectory(directory)) {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder())
                        .toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private ResponseEntity<Map<String, Object>> failure(
            HttpStatus status,
            String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(status).body(response);
    }

    public record SaveRequest(
            int answerFileId,
            List<TestcaseInput> testcases,
            String tempId) {
    }

    public record CompletionRequest(
            List<CompletionFileInput> files,
            String tempId) {
    }
}
