package com.study.j2a213.webportal.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.TaskManagementService;

@Controller
public class TaskManagementController {

    private final LoginService loginService;
    private final TaskManagementService taskManagementService;

    public TaskManagementController(
            LoginService loginService,
            TaskManagementService taskManagementService) {
        this.loginService = loginService;
        this.taskManagementService = taskManagementService;
    }

    @GetMapping("/task-trash")
    public String trashPage() {
        if (!isTeacher()) {
            return "index";
        }
        return "task-trash";
    }

    @GetMapping("/task-order")
    public String orderPage() {
        if (!isTeacher()) {
            return "index";
        }
        return "task-order";
    }

    @GetMapping("/task-edit")
    public String editPage() {
        if (!isTeacher()) {
            return "index";
        }
        return "task-edit";
    }

    @GetMapping("/api/tasks/subjects")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> subjects() {
        if (!isTeacher()) {
            return failure(HttpStatus.UNAUTHORIZED, "教師としてログインしてください。");
        }
        try {
            return success(Map.of(
                    "subjects",
                    taskManagementService.listSubjects(
                            loginService.getLoginUserId())));
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        }
    }

    @PostMapping("/api/tasks/list")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> taskList(
            @RequestBody TaskSelectionRequest request) {
        if (!isTeacher()) {
            return failure(HttpStatus.UNAUTHORIZED, "教師としてログインしてください。");
        }
        try {
            return success(Map.of(
                    "tasks",
                    taskManagementService.listTasks(
                            loginService.getLoginUserId(),
                            request.nendo(),
                            request.classId(),
                            request.subject())));
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @GetMapping("/api/tasks/trash")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> trash() {
        if (!isTeacher()) {
            return failure(HttpStatus.UNAUTHORIZED, "教師としてログインしてください。");
        }
        try {
            return success(Map.of(
                    "tasks",
                    taskManagementService.listTrash(
                            loginService.getLoginUserId())));
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        }
    }

    @PostMapping("/api/tasks/soft-delete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> softDelete(
            @RequestBody SoftDeleteRequest request) {
        if (!isTeacher()) {
            return failure(HttpStatus.UNAUTHORIZED, "教師としてログインしてください。");
        }
        try {
            int count = request.subjectOnly()
                    ? taskManagementService.softDeleteSubject(
                            loginService.getLoginUserId(),
                            request.nendo(),
                            request.classId(),
                            request.subject())
                    : taskManagementService.softDeleteTasks(
                            loginService.getLoginUserId(),
                            request.nendo(),
                            request.classId(),
                            request.subject(),
                            request.taskIds());
            return success(Map.of(
                    "count", count,
                    "message", count + "件の課題をゴミ箱に移動しました。"));
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            return failure(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @PostMapping("/api/tasks/order")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> saveOrder(
            @RequestBody TaskOrderRequest request) {
        if (!isTeacher()) {
            return failure(HttpStatus.UNAUTHORIZED, "教師としてログインしてください。");
        }
        try {
            int count = taskManagementService.saveTaskOrder(
                    loginService.getLoginUserId(),
                    request.nendo(),
                    request.classId(),
                    request.subject(),
                    request.taskIds());
            return success(Map.of(
                    "count", count,
                    "message", "課題の表示順を保存しました。"));
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            return failure(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @PostMapping("/api/tasks/restore")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> restore(
            @RequestBody TaskIdsRequest request) {
        if (!isTeacher()) {
            return failure(HttpStatus.UNAUTHORIZED, "教師としてログインしてください。");
        }
        try {
            int count = taskManagementService.restoreTasks(
                    loginService.getLoginUserId(), request.taskIds());
            return success(Map.of(
                    "count", count,
                    "message", count + "件の課題を復元しました。"));
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PostMapping("/api/tasks/permanent-delete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> permanentDelete(
            @RequestBody TaskIdsRequest request) {
        if (!isTeacher()) {
            return failure(HttpStatus.UNAUTHORIZED, "教師としてログインしてください。");
        }
        try {
            int count = taskManagementService.permanentlyDeleteTasks(
                    loginService.getLoginUserId(), request.taskIds());
            return success(Map.of(
                    "count", count,
                    "message", count + "件の課題を完全削除しました。"));
        } catch (SecurityException e) {
            return failure(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private boolean isTeacher() {
        return loginService.isLogin()
                && ("TEACHER".equalsIgnoreCase(loginService.getLoginUserRole())
                        || "ADMIN".equalsIgnoreCase(loginService.getLoginUserRole()));
    }

    private ResponseEntity<Map<String, Object>> success(Map<String, Object> body) {
        Map<String, Object> response = new HashMap<>(body);
        response.put("success", true);
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<Map<String, Object>> failure(
            HttpStatus status,
            String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(status).body(response);
    }

    public record TaskSelectionRequest(
            int nendo,
            String classId,
            String subject) {
    }

    public record SoftDeleteRequest(
            int nendo,
            String classId,
            String subject,
            boolean subjectOnly,
            List<Integer> taskIds) {
    }

    public record TaskOrderRequest(
            int nendo,
            String classId,
            String subject,
            List<Integer> taskIds) {
    }

    public record TaskIdsRequest(List<Integer> taskIds) {
    }
}
