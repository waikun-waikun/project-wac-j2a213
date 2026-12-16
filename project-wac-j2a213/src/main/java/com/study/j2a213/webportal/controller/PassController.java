package com.study.j2a213.webportal.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.study.j2a213.webportal.repository.UserRepository.PasswordResetTokenRecord;
import com.study.j2a213.webportal.service.PasswordResetService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class PassController {

    @Autowired
    private PasswordResetService passwordResetService;

    @GetMapping("/pass")
    /**
     * パスワードリセットのリクエスト画面を表示する。
     * fromパラメータが"management"の場合は管理者用のリクエスト画面を表示する。
     */
    public String getPass(
            @RequestParam(name = "from", required = false) String from,
            HttpServletRequest request,
            Model model) {
        String normalized_from = normalizeFrom(from);
        model.addAttribute("from", normalized_from);

        if ("management".equals(normalized_from)) {
            HttpSession session = requireSession(request);
            String user_id = getSessionUserId(session);
            if (!passwordResetService.isEnabledUser(user_id)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
            model.addAttribute(
                    SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE,
                    ensureCsrfToken(session));
        }
        return "resetpass";
    }

    /**
     * ユーザーIDを入力してパスワードリセットのリクエストを行う。
     */
    @PostMapping("/pass")
    public String requestReset(
            @RequestParam(name = "user_id", required = false) String requested_user_id,
            @RequestParam(name = "from", required = false) String from,
            HttpServletRequest request,
            Model model) {
        String normalized_from = normalizeFrom(from);
        String user_id = requested_user_id;

        if ("management".equals(normalized_from)) {
            HttpSession session = requireSession(request);
            user_id = getSessionUserId(session);
            if (!passwordResetService.isEnabledUser(user_id)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
            requireCsrfToken(request, session);
            model.addAttribute(
                    SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE,
                    ensureCsrfToken(session));
        } else if (user_id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        passwordResetService.requestPasswordResetByUserId(user_id, normalized_from);
        model.addAttribute("from", normalized_from);
        model.addAttribute("message", "該当するアカウントがある場合、登録メールアドレス宛に再設定用URLを送信しました。");
        return "resetpass";
    }

    /**
     * メールに記載された再設定用URLをクリックした際に呼び出される。
     * トークンが有効かを確認し、無効な場合はエラーメッセージを表示する。
     */
    @GetMapping("/reset")
    public String getReset(
            @RequestParam(name = "token", required = false) String token,
            HttpServletRequest request,
            Model model) {
        PasswordResetTokenRecord token_record =
                passwordResetService.findValidToken(token).orElse(null);
        boolean valid = token_record != null;
        model.addAttribute("token", token);
        model.addAttribute("tokenValid", valid);
        model.addAttribute("from", valid ? token_record.purpose() : "login");
        if (valid && "management".equals(token_record.purpose())) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                model.addAttribute(
                        SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE,
                        ensureCsrfToken(session));
            }
        }
        if (!valid) {
            model.addAttribute("errormessage", "再設定用URLが無効か、有効期限が切れています。");
        }
        return "newpass";
    }

    // パスワード再設定のフォームから送信された新しいパスワードを受け取り、用途別に検証する。
    @PostMapping("/reset")
    public String changePassword(
            @RequestParam(name = "token", required = false) String token,
            @RequestParam(name = "from", required = false) String ignored_from,
            @RequestParam(name = "now", required = false) String current_password,
            @RequestParam(name = "new") String newPassword,
            @RequestParam(name = "check") String confirmPassword,
            HttpServletRequest request,
            Model model) {
        model.addAttribute("token", token);

        PasswordResetTokenRecord token_record = passwordResetService.findValidToken(token).orElse(null);
        if (token_record == null) {
            model.addAttribute("from", "login");
            model.addAttribute("tokenValid", false);
            model.addAttribute("errormessage", "再設定用URLが無効か、有効期限が切れています。");
            return "newpass";
        }

        String purpose = token_record.purpose();
        model.addAttribute("from", purpose);
        model.addAttribute("tokenValid", true);
        HttpSession session = null;
        String expected_user_id = null;

        if ("management".equals(purpose)) {
            session = requireSession(request);
            expected_user_id = getSessionUserId(session);
            if (!token_record.userId().equals(expected_user_id)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            requireCsrfToken(request, session);
            model.addAttribute(
                    SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE,
                    ensureCsrfToken(session));
            if (current_password == null || current_password.isBlank()) {
                model.addAttribute("errormessage", "現在のパスワードを入力してください。");
                return "newpass";
            }
        }

        if (newPassword == null || newPassword.length() < 4) {
            model.addAttribute("errormessage", "新しいパスワードは4文字以上で入力してください。");
            return "newpass";
        }

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("errormessage", "確認用パスワードが一致しません。");
            return "newpass";
        }

        boolean reset = passwordResetService.resetPassword(
                token,
                newPassword,
                purpose,
                expected_user_id,
                current_password);
        if (!reset) {
            if ("management".equals(purpose)) {
                model.addAttribute("errormessage", "現在のパスワードが正しくないか、パスワードの更新に失敗しました。");
                return "newpass";
            }
            model.addAttribute("tokenValid", false);
            model.addAttribute("errormessage", "パスワードの更新に失敗しました。最初からやり直してください。");
            return "newpass";
        }

        if ("management".equals(purpose) && session != null) {
            session.invalidate();
        }
        model.addAttribute("completed", true);
        return "newpass";
    }

    /**
     * fromパラメータを正規化します。"management"の場合は"management"、それ以外は"login"に変換します。
     *
     * @param from fromパラメータ
     * @return 正規化されたfromパラメータ
     */
    private String normalizeFrom(String from) {
        return "management".equals(from) ? "management" : "login";
    }

    /**
     * セッションが存在することを確認し、存在しない場合は401エラーを返します。
     *
     * @param request HTTPリクエスト
     * @return HttpSessionオブジェクト
     * @throws ResponseStatusException セッションが存在しない場合に発生します。
     */
    private HttpSession requireSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return session;
    }

    /**
     * セッションからユーザーIDを取得します。セッションにユーザーIDが存在しない場合は401エラーを返します。
     *
     * @param session HttpSessionオブジェクト
     * @return ユーザーID
     * @throws ResponseStatusException ユーザーIDがセッションに存在しない場合に発生します。
     */
    private String getSessionUserId(HttpSession session) {
        Object user_id = session.getAttribute("userId");
        if (!(user_id instanceof String id) || id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return id;
    }

    /**
     * セッションにCSRFトークンが存在するかを確認し、存在しない場合は新しいトークンを生成してセッションに保存します。
     *
     * @param session HttpSessionオブジェクト
     * @return CSRFトークン
     */
    private String ensureCsrfToken(HttpSession session) {
        String csrf_token = (String) session.getAttribute("settingsCsrfToken");
        if (csrf_token == null) {
            csrf_token = UUID.randomUUID().toString();
            session.setAttribute("settingsCsrfToken", csrf_token);
        }
        return csrf_token;
    }

    /**
     * CSRFトークンを検証します。セッションに保存されたトークンとリクエストパラメータのトークンが一致しない場合は403エラーを返します。
     *
     * @param request HTTPリクエスト
     * @param session HttpSessionオブジェクト
     * @throws ResponseStatusException トークンが一致しない場合に発生します。
     */
    private void requireCsrfToken(HttpServletRequest request, HttpSession session) {
        String expected_token = (String) session.getAttribute("settingsCsrfToken");
        String supplied_token = request.getParameter("_csrf");
        if (expected_token == null
                || supplied_token == null
                || !MessageDigest.isEqual(
                        expected_token.getBytes(StandardCharsets.UTF_8),
                        supplied_token.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
