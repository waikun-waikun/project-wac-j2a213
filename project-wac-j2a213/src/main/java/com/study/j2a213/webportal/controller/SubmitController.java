package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.study.j2a213.webportal.repository.SubmitRepository;

@Controller 

public class SubmitController {

    @Autowired 
    private SubmitRepository submitRepository;
    
    @GetMapping("/")
    public String submit(Model model) {
        List<Map<String, Object>> userList = submitRepository.getList("j2A1");

        model.addAttribute("users", userList);

        return "submission_mng";
    }
    
}