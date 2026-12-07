package com.study.j2a213.webportal.bean;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

@Component
public class TokenGenerator {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final HexFormat HEX_FORMAT = HexFormat.of();

    /**
     * メールURLに載せる生トークン（32バイト・Base64URL）を生成する。
     * 例: "xK9mP2vL8nQ4wR7tY1zA6cB3eF5gH0jM-pS8uV2wX4y"（43文字前後・URL向け）
     */
    public String generateRawToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return BASE64_URL_ENCODER.encodeToString(bytes);
    }

    /**
     * トークン文字列をSHA-256でハッシュ化し、64文字の16進数文字列（小文字）にする。
     * 入力例: "xK9mP2vL8nQ4wR7tY1zA6cB3eF5gH0jM-pS8uV2wX4y"
     * 出力例:
     * "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"（64文字・DB保存用）
     */
    public String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HEX_FORMAT.formatHex(hashedBytes);
        } catch (NoSuchAlgorithmException e) {
            // 標準仕様でSHA-256は必ず存在するため通常は到達しない
            throw new IllegalStateException("SHA-256 algorithm is not available", e);
        }
    }
}