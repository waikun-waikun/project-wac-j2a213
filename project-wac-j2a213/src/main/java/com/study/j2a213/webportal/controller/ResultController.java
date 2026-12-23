package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.study.j2a213.webportal.result.CodeTab;
import com.study.j2a213.webportal.result.Result;
import com.study.j2a213.webportal.service.ResultService;

@RestController
@RequestMapping("/api")
public class ResultController {

    @Autowired
    private ResultService resultService;

    @PostMapping("/search-orders")
    public List<Map<String, Object>> searchOrders(@RequestBody Result request) {
        return resultService.getOrderResults(request);
    }

    @PostMapping("/history")
    public List<CodeTab> getHistory(@RequestBody Result request) {
        return resultService.getCodeHistory(request);
    }
}
