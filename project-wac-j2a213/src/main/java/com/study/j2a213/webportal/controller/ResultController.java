
package com.study.j2a213.webportal.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.j2a213.webportal.bean.CaseResultDto;
import com.study.j2a213.webportal.bean.TestCaseDto;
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

        String rawTaskNo = request.getTaskNo();
    if (rawTaskNo == null) {
        return new ArrayList<>();
    }

    String[] taskParts = rawTaskNo.split("_(task|Practice)");
    if (taskParts.length < 2) {
        System.err.println("想定外のtaskNo形式です: " + rawTaskNo);
        return new ArrayList<>();
    }

    String kamoku = taskParts[0];
    int kadaiNo = Integer.parseInt(taskParts[1]);

    System.out.println("検索条件 => nendo:" + nendo + ", class:" + request.getClassNo() + ", syusseki:" + syusseki + ", kamoku:" + kamoku + ", kadaiNo:" + kadaiNo);



    List<Map<String, Object>> list = resultRepository.getResultList(
        nendo,
        request.getClassNo(),
        syusseki,
        kamoku,
        kadaiNo
    );

    if (!list.isEmpty()) {
    Object taskIdObj = list.get(0).get("task_id");
    if (taskIdObj != null) {
        int taskId = Integer.parseInt(taskIdObj.toString());
        List<TestCaseDto> testCases = resultRepository.getTestCaseList(taskId);
        list.get(0).put("testCases", testCases);

    }
}

    return list;
}



private final ObjectMapper objectMapper = new ObjectMapper();

@PostMapping("/history")
    public List<CodeTab> getHistory(@RequestBody Result request) {
        int nendo = request.getYearNo();
        int syusseki = Integer.parseInt(request.getStudentNo());

        String rawTaskNo = request.getTaskNo();
        if (rawTaskNo == null) {
            return new ArrayList<>();
        }

        String[] taskParts = rawTaskNo.split("_(task|Practice)");
        if (taskParts.length < 2) {
            System.err.println("想定外のtaskNo形式です: " + rawTaskNo);
            return new ArrayList<>();
        }

        String kamoku = taskParts[0];
        int kadaiNo = Integer.parseInt(taskParts[1]);

        List<CodeTab> historyList = codeTabRepository.findHistoryFromTaskK(
            nendo,
            request.getClassNo(),
            syusseki,
            kamoku,
            kadaiNo
        );

        return historyList.stream().map(tab -> {
            List<CaseResultDto> caseResults = parseExecutionResults(tab.executionResult());
            return new CodeTab(
                tab.id(),
                tab.targetId(),
                tab.version(),
                tab.codeContent(),
                tab.executionResult(),
                tab.submittedAt(),
                caseResults
            );
        }).toList();
    }

private List<CaseResultDto> parseExecutionResults(String executionResult) {
    List<CaseResultDto> list = new ArrayList<>();
    if (executionResult == null || executionResult.isBlank()) {
        return list;
    }

    try {
        // ["8", "30", "2"] のようなJSON配列であれば要素ごとに分解する
        if (executionResult.trim().startsWith("[")) {
            List<String> outputs = objectMapper.readValue(
                executionResult,
                new TypeReference<List<String>>() {}
            );
            for (int i = 0; i < outputs.size(); i++) {
                CaseResultDto dto = new CaseResultDto();
                dto.setSort_order(i + 1);
                dto.setOutput(outputs.get(i));
                list.add(dto);
            }
            return list;
        }

    } catch (Exception e) {
        System.err.println("JSONパース失敗（通常文字列として処理します）: " + e.getMessage());
    }

    CaseResultDto dto = new CaseResultDto();
    dto.setSort_order(1);
    dto.setOutput(executionResult);
    list.add(dto);
    return list;
}




}
