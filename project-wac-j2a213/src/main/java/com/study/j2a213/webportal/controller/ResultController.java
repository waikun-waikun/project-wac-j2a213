package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.study.j2a213.webportal.repository.CodeTabRepository;
import com.study.j2a213.webportal.repository.ResultRepository;
import com.study.j2a213.webportal.result.CodeTab;
import com.study.j2a213.webportal.result.Result;

@RestController
@RequestMapping("/api")
public class ResultController {

    @Autowired 
    private ResultRepository resultRepository;

    @Autowired
    private CodeTabRepository codeTabRepository;

    @PostMapping("/search-orders")
    public List<Map<String, Object>> searchOrders(@RequestBody Result request) {
        int nendo = request.getYearNo();
        int syusseki = Integer.parseInt(request.getStudentNo()); 

        String[] taskParts = request.getTaskNo().split("_task");
        String kamoku = taskParts[0];
        int kadaiNo = Integer.parseInt(taskParts[1]);

        return resultRepository.getResultList(
            nendo,
            request.getClassNo(),
            syusseki, 
            kamoku,
            kadaiNo
        );
    }

           @PostMapping("/history")
    public List<CodeTab> getHistory(@RequestBody Result request) {
        String normalizedClass = request.getClassNo().toLowerCase();
        int syusseki = Integer.parseInt(request.getStudentNo());

        String targetId = request.getYearNo() + "_" 
                        + normalizedClass + "_" 
                        + syusseki + "_" 
                        + request.getTaskNo();

        //コンソール確認用                
        System.out.println("検索するtargetId: " + targetId); 
        return codeTabRepository.findByTargetId(targetId);
    }

}
