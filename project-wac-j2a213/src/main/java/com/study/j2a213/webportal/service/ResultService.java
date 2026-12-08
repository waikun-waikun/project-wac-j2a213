package com.study.j2a213.webportal.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.repository.ResultRepository;

import jakarta.servlet.http.HttpSession;

@Transactional
@Service 
public class ResultService {
    
    private final String SESSION_USER_DATA_KEY = "task";

    @Autowired
    private HttpSession session;

    @Autowired 
    private ResultRepository resultRepository;

    

}
