package com.study.j2a213.webportal.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@Profile("smtp")
public class SmtpResetMailSender implements ResetMailSender {

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String resetBaseUrl;

    public SmtpResetMailSender(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String fromAddress,
            @Value("${app.password-reset.base-url:http://localhost:8080/reset-password}") String resetBaseUrl) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.resetBaseUrl = resetBaseUrl;
    }

    @Override
    public void sendResetLink(String toEmail, String rawToken, int expireMinutes) {
        String resetUrl = resetBaseUrl + "?token=" + rawToken;

        SimpleMailMessage message = new SimpleMailMessage();
        if (fromAddress != null && !fromAddress.isBlank()) {
            message.setFrom(fromAddress);
        }
        message.setTo(toEmail);
        message.setSubject("【Swack】パスワード再設定のご案内");
        message.setText("""
                パスワード再設定のリクエストを受け付けました。
                以下のリンクから %d 分以内に新しいパスワードを設定してください。

                %s
                """.formatted(expireMinutes, resetUrl));

        mailSender.send(message);
    }
}