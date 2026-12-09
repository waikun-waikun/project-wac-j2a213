package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.study.j2a213.webportal.repository.SubmitRepository;
import com.study.j2a213.webportal.service.LoginService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;



@Controller 

public class SubmitController {

    @Autowired 
    private SubmitRepository submitRepository;

    @Autowired 
    private LoginService loginService;
    
    @GetMapping("/submission")
    public String submit(Model model) {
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

    //------------------------------------------------------------------------

    @GetMapping("/submission_class")
    public String submit_class() {
        return "submission_mng_class";
    }
}