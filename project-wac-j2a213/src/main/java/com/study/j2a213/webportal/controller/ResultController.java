package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map; 

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.study.j2a213.webportal.repository.ResultRepository;
import com.study.j2a213.webportal.result.Result;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {"http://127.0.0.1:5501", "http://localhost:5501"})
public class ResultController {

    @Autowired 
    private ResultRepository resultRepository;

    @PostMapping("/search-orders")
     public List<Map<String, Object>> searchOrders(@RequestBody Result request) {
        
        System.out.println("年度: " + request.getYearNo());
        System.out.println("クラス: " + request.getClassNo());
        System.out.println("生徒番号: " + request.getStudentNo());
        System.out.println("課題番号: " + request.getTaskNo());
        
        int nendo = request.getYearNo();
        
        String[] taskParts = request.getTaskNo().split("_task");
        String kamoku = taskParts[0];
        int kadaiNo = Integer.parseInt(taskParts[1]);
        
        return resultRepository.getResultList(
            nendo,
            request.getClassNo(),
            request.getStudentNo(),
            kamoku,
            kadaiNo
        );
    }
}
