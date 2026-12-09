package com.study.j2a213.webportal.service;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.study.j2a213.webportal.bean.TokenGenerator;
import com.study.j2a213.webportal.repository.UserRepository;

@Service
public class PasswordResetService {

    private static final int EXPIRE_MINUTES = 30;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokenGenerator tokenGenerator;

    @Autowired
    private ResetMailSender resetMailSender;

    /**
     * メールアドレスから有効ユーザーを検索し、リセット用トークンを保存してリンクを送信する。
     * 存在しないメールアドレスでも呼び出し元には同じ挙動を返し、存在有無を漏らさない。
     */
    public void requestPasswordReset(String email) {
        if (email == null || email.isBlank()) {
            return;
        }

        userRepository.findEnabledUserByEmail(email.trim()).ifPresent(user -> {
            String rawToken = tokenGenerator.generateRawToken();
            LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(EXPIRE_MINUTES);

            if (userRepository.savePasswordResetToken(user.user_id(), rawToken, expiresAt)) {
                resetMailSender.sendResetLink(user.email(), rawToken, EXPIRE_MINUTES);
            }
        });
    }

    /**
     * トークンが有効かを確認する。
     */
    public boolean isTokenValid(String rawToken) {
        return userRepository.findValidTokenByRawToken(rawToken).isPresent();
    }

    /**
     * トークンを検証したうえでパスワードを更新し、トークンを使用済みにする。
     */
    public boolean resetPassword(String rawToken, String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            return false;
        }

        // トークンを検証したうえでパスワードを更新
        return userRepository.findValidTokenByRawToken(rawToken)
                .map(tokenRecord -> userRepository.updatePasswordAndConsumeToken(
                        tokenRecord.userId(), rawToken, newPassword))
                .orElse(false);
    }

    /**
     * ユーザーIDから有効ユーザーを検索し、リセット用トークンを保存してリンクを送信する。
     */
    public void requestPasswordResetByUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return;
        }

        // ユーザーIDから有効ユーザーを検索
        userRepository.findEnabledUserByUserId(userId.trim()).ifPresent(user -> {
            // トークンを生成して保存
            String rawToken = tokenGenerator.generateRawToken();
            // トークンの有効期限を設定(nowから30分)
            LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(EXPIRE_MINUTES);

            // トークンを保存し、保存に成功した場合のみメール送信
            if (userRepository.savePasswordResetToken(user.user_id(), rawToken, expiresAt)) {
                resetMailSender.sendResetLink(user.email(), rawToken, EXPIRE_MINUTES);
            }
        });
    }
}