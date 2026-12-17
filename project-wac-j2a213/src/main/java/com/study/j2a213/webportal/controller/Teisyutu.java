package com.study.j2a213.webportal.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.study.j2a213.webportal.service.AnswerFileStorageService;
import com.study.j2a213.webportal.service.JudgeService;

import jakarta.servlet.http.HttpSession;

@Controller
@CrossOrigin(origins = "http://127.0.0.1:5501")
public class Teisyutu {
    @Autowired
    private JudgeService judge;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AnswerFileStorageService answerFileStorageService;

    @GetMapping("/teisyutu")
    // @ResponseBody
    public String index() {
        // return "forward:/sample01.html";
        return "teisyutu";
    }

    @PostMapping("/upload")
    @ResponseBody
    public String handleFileUpload(@RequestParam("uploadFile") MultipartFile file,
            HttpSession session) {
        String studentIdString = (String) session.getAttribute("userId");

        if (!file.isEmpty()) {
            try {
                String originalName = file.getOriginalFilename();
                if (originalName == null) {
                    return "ファイル名を取得できませんでした";
                }
                String fileName = originalName.replace('\\', '/');
                fileName = fileName.substring(fileName.lastIndexOf('/') + 1);
                int extensionIndex = fileName.lastIndexOf('.');
                if (extensionIndex <= 0) {
                    return "対応していないファイル形式です";
                }
                String front = fileName.substring(0, extensionIndex);
                String back = fileName.substring(extensionIndex).toLowerCase(Locale.ROOT);
                if (!List.of(".java", ".py", ".sql").contains(back)) {
                    return "対応していないファイル形式です";
                }
                String answerName = front + "_ans" + back;

                Set<String> taskNames = new LinkedHashSet<>();
                taskNames.add(front.trim());
                if (front.toLowerCase(Locale.ROOT).endsWith("_ans")) {
                    taskNames.add(front.substring(0, front.length() - 4).trim());
                }
                taskNames.remove("");

                Set<String> answerNames = new LinkedHashSet<>();
                for (String taskName : taskNames) {
                    answerNames.add(taskName + "_ans" + back);
                }
                answerNames.add(answerName);

                Map<String, Object> student = jdbcTemplate.queryForMap(
                        "SELECT nendo,class_id,syusseki FROM user_d WHERE user_id = ? AND is_current = true",
                        studentIdString);
                int nendo = ((Number) student.get("nendo")).intValue();
                String classId = student.get("class_id").toString();
                int attendanceNumber = ((Number) student.get("syusseki")).intValue();
                String answerPath = answerFileStorageService.resolveAnswerFile(
                        nendo, classId, answerName).toString();

                List<Object> answerParams = new ArrayList<>();
                answerParams.add(nendo);
                answerParams.add(classId);
                for (String answerNameCandidate : answerNames) {
                    answerParams.add(answerNameCandidate.toLowerCase(Locale.ROOT));
                }
                String answerPlaceholders = String.join(
                        ",",
                        answerNames.stream().map(name -> "?").toList());
                List<Map<String, Object>> taskRows = jdbcTemplate.queryForList(
                        "SELECT tm.task_id, tm.kamoku, af.file_name FROM task_m tm " +
                                "JOIN task_answer_file af ON af.task_id = tm.task_id " +
                                "WHERE tm.nendo = ? AND tm.class_id = ? " +
                                "AND tm.is_deleted = FALSE " +
                                "AND LOWER(af.file_name) IN (" + answerPlaceholders + ")",
                        answerParams.toArray());

                if (taskRows.isEmpty()) {
                    List<Object> taskNameParams = new ArrayList<>();
                    taskNameParams.add(nendo);
                    taskNameParams.add(classId);
                    for (String taskNameCandidate : taskNames) {
                        taskNameParams.add(taskNameCandidate.toLowerCase(Locale.ROOT));
                    }
                    String taskNamePlaceholders = String.join(
                            ",",
                            taskNames.stream().map(name -> "?").toList());
                    taskRows = jdbcTemplate.queryForList(
                            "SELECT task_id, kamoku FROM task_m " +
                                    "WHERE nendo = ? AND class_id = ? " +
                                    "AND LOWER(TRIM(kadai_name)) IN (" + taskNamePlaceholders + ") " +
                                    "AND is_deleted = FALSE",
                            taskNameParams.toArray());
                }
                if (taskRows.size() != 1) {
                    return taskRows.isEmpty()
                            ? "対応する課題が見つかりませんでした"
                            : "同じファイル名の課題が複数あるため特定できませんでした";
                }

                Map<String, Object> task = taskRows.get(0);
                int taskId = ((Number) task.get("task_id")).intValue();
                String kamoku = task.get("kamoku").toString();

                Integer count = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM task_k WHERE user_id = ? AND task_id = ?",
                        Integer.class, studentIdString, taskId);
                int submitCount = (count != null ? count : 0) + 1;

                String newFileName = String.format(
                        "%02d_%d_%s", attendanceNumber, submitCount, fileName);
                java.nio.file.Path destination = answerFileStorageService.resolveStudentSubmissionPath(
                        nendo, classId, kamoku, front, newFileName);
                while (java.nio.file.Files.exists(destination)) {
                    submitCount++;
                    newFileName = String.format(
                            "%02d_%d_%s", attendanceNumber, submitCount, fileName);
                    destination = answerFileStorageService.resolveStudentSubmissionPath(
                            nendo, classId, kamoku, front, newFileName);
                }

                java.nio.file.Files.createDirectories(destination.getParent());
                file.transferTo(destination);

                judge.Judge(destination.toString(), answerPath, back, taskId);

            } catch (IOException e) {
                e.printStackTrace();
                return "error";
            }
        }

        return "success";
        // return "error";
    }

    @GetMapping("/studentResult.html")
    public String studentResult() {
        return "studentResult";
    }

    @GetMapping("/teisyutu.html")
    public String teisyutuHtml(@RequestParam(name = "mode", required = false) String mode) {
        return "teisyutu";
    }
}
