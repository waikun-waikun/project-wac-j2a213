package com.study.j2a213.webportal.service;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.bean.TokenGenerator;
import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.repository.UserRepository.PasswordResetTokenRecord;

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

            if (userRepository.savePasswordResetToken(
                    user.user_id(), rawToken, expiresAt, "login")) {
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

    public Optional<PasswordResetTokenRecord> findValidToken(String rawToken) {
        return userRepository.findValidTokenByRawToken(rawToken);
    }

    /**
     * トークンを検証したうえでパスワードを更新し、トークンを使用済みにする。
     */
    @Transactional
    public boolean resetPassword(String rawToken, String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            return false;
        }

        // トークンを検証したうえでパスワードを更新
        return resetPassword(rawToken, newPassword, "login", null, null);
    }

    /**
     * 用途と本人確認を行い、パスワードを更新してトークンを使用済みにします。
     */
    @Transactional
    public boolean resetPassword(
            String rawToken,
            String newPassword,
            String expected_purpose,
            String expected_user_id,
            String current_password) {
        if (newPassword == null
                || newPassword.isBlank()
                || (!"login".equals(expected_purpose) && !"management".equals(expected_purpose))) {
            return false;
        }

        return userRepository.findValidTokenByRawToken(rawToken)
                .filter(token_record -> expected_purpose.equals(token_record.purpose()))
                .filter(token_record -> "login".equals(token_record.purpose())
                        || (expected_user_id != null
                                && expected_user_id.equals(token_record.userId())))
                .map(token_record -> userRepository.updatePasswordAndConsumeToken(
                        token_record.userId(),
                        rawToken,
                        newPassword,
                        token_record.purpose(),
                        current_password))
                .orElse(false);
    }

    /**
     * ユーザーIDから有効ユーザーを検索し、リセット用トークンを保存してリンクを送信する。
     */
    public void requestPasswordResetByUserId(String userId) {
        requestPasswordResetByUserId(userId, "login");
    }

    /**
     * ユーザーIDから有効ユーザーを検索し、リセット用トークンを保存してリンクを送信する。
     * purposeは"login"または"management"である必要があります。
     */
    public void requestPasswordResetByUserId(String userId, String purpose) {
        if (userId == null || userId.isBlank()) {
            return;
        }
        if (!"login".equals(purpose) && !"management".equals(purpose)) {
            throw new IllegalArgumentException("パスワード再設定の用途が不正です。");
        }

        // ユーザーIDから有効ユーザーを検索
        userRepository.findEnabledUserByUserId(userId.trim()).ifPresent(user -> {
            // トークンを生成して保存
            String rawToken = tokenGenerator.generateRawToken();
            // トークンの有効期限を設定(nowから30分)
            LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(EXPIRE_MINUTES);

            // トークンを保存し、保存に成功した場合のみメール送信
            if (userRepository.savePasswordResetToken(
                    user.user_id(), rawToken, expiresAt, purpose)) {
                resetMailSender.sendResetLink(user.email(), rawToken, EXPIRE_MINUTES);
            }
        });
    }

    public boolean isEnabledUser(String userId) {
        return userRepository.findEnabledUserByUserId(userId).isPresent();
    }
}