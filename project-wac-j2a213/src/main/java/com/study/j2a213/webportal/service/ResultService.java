package com.study.j2a213.webportal.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.repository.ConnectRepository;
import com.study.j2a213.webportal.repository.ResultRepository;

@Transactional
@Service 
public class ResultService {

    @Autowired
    private ResultRepository resultRepository;

    @Autowired
    private ConnectRepository connectRepository;


    public List<Map<String, Object>> getTaskKList(int nendo, String class_id, int syusseki, String kamoku, int kadai_no) {

        List<Map<String, Object>> dmList = resultRepository.getResultList(nendo, class_id, syusseki, kamoku, kadai_no);

        List<Map<String, Object>> taskKList = new ArrayList<>();

        for (Map<String, Object> row : dmList) {
            String userId = (String) row.get("user_id");
            int taskId = ((Number) row.get("task_id")).intValue();

            List<Map<String, Object>> kRows = connectRepository.findId(userId, taskId);
            taskKList.addAll(kRows);
        }

        return taskKList;
    }
}
