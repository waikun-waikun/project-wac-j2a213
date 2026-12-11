package com.study.j2a213.webportal.service;

import java.time.Instant;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Service
@Profile("gmail")
public class GmailOAuthService {

    static final String TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token";

    private final RestTemplate restTemplate;
    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;

    private volatile CachedAccessToken cachedAccessToken;

    public GmailOAuthService(
            RestTemplate restTemplate,
            @Value("${app.mail.gmail.client-id:}") String clientId,
            @Value("${app.mail.gmail.client-secret:}") String clientSecret,
            @Value("${app.mail.gmail.refresh-token:}") String refreshToken) {
        this.restTemplate = restTemplate;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
    }

    // アクセストークンを取得する。キャッシュが有効な場合はキャッシュを返す。
    public String getAccessToken() {
        // 期限の1分前までの有効なキャッシュがあればそれを返す
        CachedAccessToken cached = cachedAccessToken;
        if (cached != null && cached.expiresAt().isAfter(Instant.now().plusSeconds(60))) {
            return cached.value();
        }

        // キャッシュが無効な場合は、同期してアクセストークンを更新する
        synchronized (this) {
            cached = cachedAccessToken;
            if (cached != null && cached.expiresAt().isAfter(Instant.now().plusSeconds(60))) {
                return cached.value();
            }

            return refreshAccessToken();
        }
    }

    // アクセストークンを更新する。キャッシュは更新される。
    private String refreshAccessToken() {
        // クライアントIDとクライアントシークレットが設定されているかを確認する。未設定の場合は例外を投げる。
        requireClientConfiguration();
        if (refreshToken.isBlank()) {
            throw new IllegalStateException("MAIL_GMAIL_REFRESH_TOKENを設定してください。");
        }

        // アクセストークンを取得するためのリクエストを作成する
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("refresh_token", refreshToken);
        form.add("grant_type", "refresh_token");

        // POSTリクエストを送信。
        JsonNode response = postTokenRequest(form);
        // 受け取ったJSONからアクセストークンを取得する。
        String accessToken = response.path("access_token").asText();
        if (accessToken.isBlank()) {
            throw new IllegalStateException("Googleからアクセストークンが返されませんでした。");
        }

        // expires_in(有効期限)の値を取得し、現在時刻に足してキャッシュに保存する
        long expiresIn = response.path("expires_in").asLong(3600);
        CachedAccessToken refreshed = new CachedAccessToken(
                accessToken, Instant.now().plusSeconds(expiresIn));
        cachedAccessToken = refreshed;
        return refreshed.value();
    }

    private JsonNode postTokenRequest(MultiValueMap<String, String> form) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        JsonNode response = restTemplate.postForObject(
                TOKEN_ENDPOINT, new HttpEntity<>(form, headers), JsonNode.class);
        if (response == null) {
            throw new IllegalStateException("GoogleのOAuthトークン応答が空でした。");
        }
        return response;
    }

    // クライアントIDとクライアントシークレットが設定されているかを確認する。未設定の場合は例外を投げる。
    private void requireClientConfiguration() {
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException(
                    "MAIL_GMAIL_CLIENT_IDとMAIL_GMAIL_CLIENT_SECRETを設定してください。");
        }
    }

    private record CachedAccessToken(String value, Instant expiresAt) {
    }
}
