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
        String user_id = "s00000002";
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
        // テストデータなのですっ
        String user_id = "t00000002";

        List<Map<String, Object>> nendoList = submitRepository.getNendoList(user_id);

        model.addAttribute("nendos", nendoList);

        int nendo = Integer.parseInt(String.valueOf(nendoList.get(0)).substring(7, 11));

        model.addAttribute("current_nendo", nendo);

        List<Map<String, Object>> classList = submitRepository.getClassList(user_id, nendo);

        model.addAttribute("classes", classList);

        List<Map<String, Object>> subjectList = submitRepository.getSubjectList2(user_id, nendo);

        model.addAttribute("subs", subjectList);

        List<Map<String, Object>> taskList = submitRepository.getTaskList2(user_id, nendo);

        model.addAttribute("tasks", taskList);

        List<Map<String, Object>> memberList = submitRepository.getMemberList(user_id, nendo);

        model.addAttribute("members", memberList);

        List<Map<String, Object>> resultList = submitRepository.getResultList(user_id, nendo);

        model.addAttribute("results", resultList);

        return "submission_teacher";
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

        String user_id = "text";
        int nendo = 0;
        int selectedNendo = 0;

        model.addAttribute("current_nendo", nendo);

        List<Map<String, Object>> classList = submitRepository.getClassList(user_id, nendo);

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