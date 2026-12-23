package com.study.j2a213.webportal.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.study.j2a213.webportal.repository.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class SettingsAccessInterceptor implements HandlerInterceptor {
    public static final String CSRF_REQUEST_ATTRIBUTE = "settings_csrf_token";
    private static final String CSRF_SESSION_ATTRIBUTE = "settingsCsrfToken";

    private final UserRepository user_repository;

    public SettingsAccessInterceptor(UserRepository user_repository) {
        this.user_repository = user_repository;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        // session_user_idがString型でない場合や空文字の場合は401エラーを返す
        Object session_user_id = session.getAttribute("userId");
        if (!(session_user_id instanceof String user_id) || user_id.isBlank()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        // DBから最新の有効なロールを取得（enabled = false や存在しない場合は null が返る）
        String role = user_repository.findEnabledRole(user_id);
        if (role == null) {
            // アカウント停止済みまたは無効なユーザーのため、セッションを破棄して 401 を返す
            session.invalidate();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        // ロールに対してアクセス可能なパスかどうかを判定する
        if (!isAllowedRole(request.getServletPath(), role)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }

        // GETリクエストの場合のCSRFトークンの検証
        if ("GET".equals(request.getMethod())) {
            String csrf_token = (String) session.getAttribute(CSRF_SESSION_ATTRIBUTE);
            if (csrf_token == null) {
                csrf_token = UUID.randomUUID().toString();
                session.setAttribute(CSRF_SESSION_ATTRIBUTE, csrf_token);
            }
            request.setAttribute(CSRF_REQUEST_ATTRIBUTE, csrf_token);
            return true;
        }

        // POSTリクエストの場合はCSRFトークンを検証する
        if (!"POST".equals(request.getMethod())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return false;
        }

        String expected_token = (String) session.getAttribute(CSRF_SESSION_ATTRIBUTE);
        String supplied_token = request.getParameter("_csrf");
        if (expected_token == null
                || supplied_token == null
                || !MessageDigest.isEqual(
                        expected_token.getBytes(StandardCharsets.UTF_8),
                        supplied_token.getBytes(StandardCharsets.UTF_8))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }

        // CSRFトークンが一致した場合は、リクエスト属性に設定して次の処理に渡す
        request.setAttribute(CSRF_REQUEST_ATTRIBUTE, expected_token);
        return true;
    }

    /**
     * 指定されたパスに対して、指定されたロールがアクセス可能かどうかを判定します。
     */
    private boolean isAllowedRole(String path, String role) {
        if (role == null) {
            return false;
        }
        if (path.equals("/admin/users") || path.startsWith("/admin/users/")) {
            return "ADMIN".equals(role);
        }
        if (path.startsWith("/settings/teacher/")) {
            return "TEACHER".equals(role) || "ADMIN".equals(role);
        }
        if (path.startsWith("/settings/admin/")) {
            return "ADMIN".equals(role);
        }
        return "STUDENT".equals(role)
                || "TEACHER".equals(role)
                || "ADMIN".equals(role);
    }
}
