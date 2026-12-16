
package com.study.j2a213.webportal.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.study.j2a213.webportal.service.LoginService;

import jakarta.servlet.http.HttpSession;

@Controller
public class LoginController {

    @Autowired
    private LoginService loginService;

    @GetMapping("/login")
    public String getLogin() {
        return "/index";
    }

    /**
     * ログイン処理を行う
     */
    @PostMapping("/login")
    public String login(
            @RequestParam(name = "user_id") String user_id,
            @RequestParam(name = "password") String password,
            HttpSession session,
            Model model) {

        // ログイン処理
        if (!loginService.login(user_id, password)) {
            model.addAttribute(
                    "errormessage",
                    "ユーザー名またはパスワードが違います。");
            return "/index";
        }

        session.setAttribute("userId", user_id);

        // 教師アカウントの場合
        if (user_id.startsWith("t")) {
            return "redirect:/submission_teacher";
        }

        // 学生アカウントの場合
        return "teisyutu";
    }

    /**
     * ログアウト処理
     */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        // セッションを無効化してログアウト
        session.invalidate();
        loginService.logout();

        return "/index";
    }
}
