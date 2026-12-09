package com.study.j2a213.webportal.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@Profile("api")
public class HttpsApiResetMailSender implements ResetMailSender {

    private final RestTemplate restTemplate;
    private final String apiUrl;
    private final String apiKey;
    private final String fromAddress;
    private final String resetBaseUrl;

    public HttpsApiResetMailSender(
            RestTemplate restTemplate,
            @Value("${app.mail.api.url}") String apiUrl,
            @Value("${app.mail.api.key}") String apiKey,
            @Value("${app.mail.from}") String fromAddress,
            @Value("${app.password-reset.base-url:http://localhost:8080/reset-password}") String resetBaseUrl) {
        this.restTemplate = restTemplate;
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.fromAddress = fromAddress;
        this.resetBaseUrl = resetBaseUrl;
    }

    @Override
    public void sendResetLink(String toEmail, String rawToken, int expireMinutes) {
        String resetUrl = resetBaseUrl + "?token=" + rawToken;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        // 利用する API の仕様に合わせてキー名（from / to / subject / text など）を調整する
        Map<String, Object> body = Map.of(
                "from", fromAddress,
                "to", List.of(toEmail),
                "subject", "【Swack】パスワード再設定のご案内",
                "text", """
                        パスワード再設定のリクエストを受け付けました。
                        以下のリンクから %d 分以内に新しいパスワードを設定してください。

                        %s
                        """.formatted(expireMinutes, resetUrl));

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(apiUrl, request, String.class);

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new IllegalStateException("メールAPI送信に失敗しました: " + response.getStatusCode());
        }
    }
}