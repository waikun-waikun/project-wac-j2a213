package com.study.j2a213.webportal.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class LogResetMailSender implements ResetMailSender {

    private static final Logger log = LoggerFactory.getLogger(LogResetMailSender.class);
    private final String resetBaseUrl;

    public LogResetMailSender(
            @Value("${app.password-reset.base-url:http://localhost:8080/reset-password}") String resetBaseUrl) {
        this.resetBaseUrl = resetBaseUrl;
    }

    @Override
    public void sendResetLink(String toEmail, String rawToken, int expireMinutes) {
        String resetUrl = resetBaseUrl + "?token=" + rawToken;
        log.info("[DEV MAIL] to={}, expireMinutes={}, url={}", toEmail, expireMinutes, resetUrl);
    }
}