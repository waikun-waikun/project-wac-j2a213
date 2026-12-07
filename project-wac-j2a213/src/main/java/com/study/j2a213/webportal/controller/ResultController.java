package com.study.j2a213.webportal.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.study.j2a213.webportal.result.Result;

@RestController
@RequestMapping("/api")
public class ResultController {

    @PostMapping("/search-orders")
    public Result searchOrders(@RequestBody Result request) {
        
        // コンソールに受信内容を表示して確認
        System.out.println("年度: " + request.getYearNo());
        System.out.println("生徒番号: " + request.getStudentNo());
        System.out.println("課題番号: " + request.getTaskNo());

        // データベースの処理記述部分

        return request;
    }
}
