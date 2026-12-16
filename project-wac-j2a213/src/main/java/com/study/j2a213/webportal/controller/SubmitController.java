package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.study.j2a213.webportal.repository.SubmitRepository;
import com.study.j2a213.webportal.service.LoginService;

@Controller 

public class SubmitController {

    private final SubmitRepository submitRepository;
    private final LoginService loginService;

    public SubmitController(
            SubmitRepository submitRepository,
            LoginService loginService) {
        this.submitRepository = submitRepository;
        this.loginService = loginService;
    }
    
    @GetMapping("/submission_student")
    public String submission_student(Model model) {
        // テストデータなのですっ
        String user_id = "s00000001";
        int nendo = 2026;

        List<Map<String, Object>> subjectList = submitRepository.getSubjectList(user_id, nendo);

        model.addAttribute("subs", subjectList);

        List<Map<String, Object>> taskList = submitRepository.getTaskList(user_id, nendo);

        model.addAttribute("tasks", taskList);

        return "submission_mng";
    }

    @PostMapping("/sub_teisyutu")
    public String sub_teisyutu() {
        return "teisyutu";
    }

    @GetMapping("/sub_logout")
    public String sub_logout() {
        // loginService.logout();

        return "index";
    }

    @PostMapping("/sub_result")
    public String sub_result() {
        return "studentResult";
    }

    @GetMapping("/teacherResult")
    public String teacher_result() {
        return "teacherResult";
    }

    //------------------------------------------------------------------------

    @GetMapping("/submission_teacher")
    public String submission_teacher(Model model) {
        return showTeacherDashboard(null, model);
    }

    @PostMapping("/submission_teacher")
    public String submission_teacher_post(
            @RequestParam(name = "nendo", required = false) Integer nendo,
            Model model) {
        return showTeacherDashboard(nendo, model);
    }

    private String showTeacherDashboard(Integer requestedNendo, Model model) {
        if (!loginService.isLogin()
                || !"TEACHER".equalsIgnoreCase(loginService.getLoginUserRole())) {
            return "redirect:/login";
        }

        String userId = loginService.getLoginUserId();
        List<Map<String, Object>> nendoList =
                submitRepository.getNendoList(userId);
        model.addAttribute("nendos", nendoList);

        if (nendoList.isEmpty()) {
            model.addAttribute("selectedNendo", null);
            model.addAttribute("classes", List.of());
            model.addAttribute("subs", List.of());
            model.addAttribute("tasks", List.of());
            model.addAttribute("members", List.of());
            model.addAttribute("results", List.of());
            return "submission_teacher";
        }

        int selectedNendo = nendoList.stream()
                .map(row -> ((Number) row.get("nendo")).intValue())
                .filter(year ->
                        requestedNendo != null && year == requestedNendo.intValue())
                .findFirst()
                .orElseGet(() -> ((Number) nendoList.get(0).get("nendo")).intValue());
        model.addAttribute("selectedNendo", selectedNendo);

        model.addAttribute(
                "classes",
                submitRepository.getClassList(userId, selectedNendo));
        model.addAttribute(
                "subs",
                submitRepository.getSubjectList2(userId, selectedNendo));
        model.addAttribute(
                "tasks",
                submitRepository.getTaskList2(userId, selectedNendo));
        model.addAttribute(
                "members",
                submitRepository.getMemberList(userId, selectedNendo));
        model.addAttribute(
                "results",
                submitRepository.getResultList(userId, selectedNendo));

        return "submission_teacher";
    }
}