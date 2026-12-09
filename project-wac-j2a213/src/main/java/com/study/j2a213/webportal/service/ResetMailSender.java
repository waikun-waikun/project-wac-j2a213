package com.study.j2a213.webportal.service;

public interface ResetMailSender {
    void sendResetLink(String toEmail, String rawToken, int expireMinutes);
}