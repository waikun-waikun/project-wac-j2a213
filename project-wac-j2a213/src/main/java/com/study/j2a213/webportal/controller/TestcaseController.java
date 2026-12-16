package com.study.j2a213.webportal.controller;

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

import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.ProgramExecutionService.ProgramExecutionException;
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

    public TestcaseController(
            TestcaseService testcaseService,
            LoginService loginService) {
        this.testcaseService = testcaseService;
        this.loginService = loginService;
    }

    @GetMapping("/Setting/testcases/files")
    public ResponseEntity<Map<String, Object>> listAnswerFiles(
            @RequestParam("answerFileIds") List<Integer> answerFileIds) {
        if (!loginService.isLogin()) {
            return failure(HttpStatus.UNAUTHORIZED, "ログインしてください。");
        }

        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("files", testcaseService.listAnswerFiles(
                    answerFileIds, loginService.getLoginUserId()));
            return ResponseEntity.ok(response);
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @GetMapping("/Setting/testcases")
    public ResponseEntity<Map<String, Object>> getTestcases(
            @RequestParam("answerFileId") int answerFileId) {
        if (!loginService.isLogin()) {
            return failure(HttpStatus.UNAUTHORIZED, "ログインしてください。");
        }

        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("answerFile", testcaseService.getAnswerFile(
                    answerFileId, loginService.getLoginUserId()));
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
            testcaseService.saveTestcases(
                    request.answerFileId(),
                    loginService.getLoginUserId(),
                    request.testcases());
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
            List<String> outputs = testcaseService.generateExpectedOutputs(
                    request.answerFileId(),
                    loginService.getLoginUserId(),
                    request.testcases());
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
            List<TestcaseInput> testcases) {
    }

    public record CompletionRequest(List<CompletionFileInput> files) {
    }
}
