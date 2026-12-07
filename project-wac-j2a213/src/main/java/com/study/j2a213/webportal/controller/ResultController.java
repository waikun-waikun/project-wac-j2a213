package com.study.j2a213.webportal.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.study.j2a213.webportal.repository.ResultRepository;
import com.study.j2a213.webportal.result.Result;

@RestController
@RequestMapping("/api")
public class ResultController {

    @Autowired 
    private ResultRepository resultRepository;

    @PostMapping("/search-orders")
    public Result searchOrders(@RequestBody Result request) {
        
        // コンソールに受信内容を表示して確認
        System.out.println("年度: " + request.getYearNo());
        System.out.println("生徒番号: " + request.getStudentNo());
        System.out.println("課題番号: " + request.getTaskNo());
        
        return request;
    }
    
}
