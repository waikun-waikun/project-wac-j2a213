package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.study.j2a213.webportal.repository.SubmitRepository;
import org.springframework.web.bind.annotation.RequestParam;


@Controller 

public class SubmitController {

    @Autowired 
    private SubmitRepository submitRepository;
    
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

    /*
    @GetMapping("/teisyutu")
    public String teisyutu() {
        return "teisyutu";
    }
    
    @GetMapping("/logout")
    public String logout() {
        return "index";
    }
    */
}