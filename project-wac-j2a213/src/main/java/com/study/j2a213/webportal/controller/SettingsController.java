package com.study.j2a213.webportal.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

import com.study.j2a213.webportal.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class SettingsController {
    @Autowired
    private UserService userService;

    /**
     * 設定画面のホームページを表示します。
     */
    @GetMapping("/settings")
    public String home(HttpSession session, HttpServletRequest request, Model model) {
        String user_id = getSessionUserId(session);
        model.addAttribute("role", userService.getEnabledRole(user_id));
        addCsrfToken(request, model);
        return "settings/home";
    }

    /**
     * セッションからユーザーIDを取得します。
     *
     * @param session セッションオブジェクト
     * @return ユーザーID
     * @throws ResponseStatusException ユーザーIDがセッションに存在しない場合、または空文字の場合に発生します。
     */
    private String getSessionUserId(HttpSession session) {
        Object user_id = session.getAttribute("userId");
        if (!(user_id instanceof String id) || id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return id;
    }

    /**
     * CSRFトークンをモデルに追加します。
     *
     * @param request HTTPリクエストオブジェクト
     * @param model   モデルオブジェクト
     */
    private void addCsrfToken(HttpServletRequest request, Model model) {
        model.addAttribute(
                SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE,
                request.getAttribute(SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE));
    }
}
