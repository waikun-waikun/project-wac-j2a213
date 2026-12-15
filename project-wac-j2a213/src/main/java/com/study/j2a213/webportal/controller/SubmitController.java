package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import com.study.j2a213.webportal.repository.SubmitRepository;
import com.study.j2a213.webportal.service.LoginService;

@Controller 

public class SubmitController {

    @Autowired 
    private SubmitRepository submitRepository;

    @Autowired 
    private LoginService loginService;
    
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
        // テストデータなのですっ
        String user_id = "t00000001";
        int nendo = 2026;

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

        System.out.println(resultList);

        return "submission_teacher";
    }
}