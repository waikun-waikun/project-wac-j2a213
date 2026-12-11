package com.study.j2a213.webportal.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Properties;

import com.study.j2a213.webportal.bean.UserData;
import java.util.Optional;
import com.study.j2a213.webportal.repository.UserRepository;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@Profile("gmail")
public class GmailApiResetMailSender implements ResetMailSender {
    private static final String SEND_ENDPOINT = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";

    private final RestTemplate restTemplate;
    private final GmailOAuthService gmailOAuthService;
    private final String fromAddress;
    private final String resetBaseUrl;
    private final UserRepository userRepository;

    public GmailApiResetMailSender(
            RestTemplate restTemplate,
            GmailOAuthService gmailOAuthService,
            @Value("${app.mail.gmail.from:}") String fromAddress,
            @Value("${app.password-reset.base-url:http://localhost:8080/reset}") String resetBaseUrl,
            UserRepository userRepository) {
        this.restTemplate = restTemplate;
        this.gmailOAuthService = gmailOAuthService;
        this.fromAddress = fromAddress;
        this.resetBaseUrl = resetBaseUrl;
        this.userRepository = userRepository;
    }

    @Override
    public void sendResetLink(String toEmail, String rawToken, int expireMinutes) {
        if (fromAddress.isBlank()) {
            throw new IllegalStateException("MAIL_GMAIL_FROMに送信元Gmailアドレスを設定してください。");
        }

        // resetBaseUrlの末尾にクエリパラメータ ?token=... を付与し、URL エンコードした文字列を返す
        String resetUrl = UriComponentsBuilder.fromUriString(resetBaseUrl)
                .queryParam("token", rawToken)
                .build()
                .encode()
                .toUriString();

        Optional<UserData> userData = userRepository.findEnabledUserByEmail(toEmail);

        String greeting = userData
                .map(UserData::user_name)
                .map(userName -> "こんにちは、" + userName + "さん。")
                .orElse("こんにちは。");

        String text = """
                %1$s

                パスワード再設定のリクエストを受け付けました。
                以下のリンクから %2$d 分以内に新しいパスワードを設定してください。

                ※本メールは送信専用のため、このメールにご返信いただいてもお答えできません。

                %3$s
                """.formatted(greeting, expireMinutes, resetUrl);

        String rawMessage = createRawMessage(toEmail, text);

        // Gmail API でメールを送信するためのリクエストを作成し、アクセストークンを付与して送信する
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(gmailOAuthService.getAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, String>> request = new HttpEntity<>(Map.of("raw", rawMessage), headers);
        restTemplate.postForEntity(SEND_ENDPOINT, request, String.class);
    }

    private String createRawMessage(String toEmail, String text) {
        try {
            // 空のメール枠を作る
            MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));

            // 送信元・宛先・件名・本文を入れる
            message.setFrom(new InternetAddress(fromAddress, true));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail, false));
            message.setSubject("パスワード再設定のご案内", StandardCharsets.UTF_8.name());
            message.setText(text, StandardCharsets.UTF_8.name());

            // メールの内容を確定させる
            message.saveChanges();

            // バイト列にして、Gmail API 用の文字列に変換
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            message.writeTo(buffer);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer.toByteArray());
        } catch (MessagingException | IOException e) {
            throw new IllegalArgumentException("Gmail API用のメールを作成できませんでした。", e);
        }
    }
}
