
package com.study.j2a213.webportal.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.study.j2a213.webportal.Judge.akino;
import com.study.j2a213.webportal.service.LoginService;

import jakarta.servlet.http.HttpSession;

@Controller
public class LoginController {

    private final LoginService loginService;

    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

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
        akino akino = new akino();
        akino.akino();

        // ログイン処理
        if (!loginService.login(user_id, password)) {
            model.addAttribute(
                    "errormessage",
                    "ユーザー名またはパスワードが違います。");
            return "/index";
        }

        session.setAttribute("userId", user_id);

        String role = loginService.getLoginUserRole();
        if ("TEACHER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role)) {
            return "redirect:/submission_teacher";
        }

        if ("STUDENT".equalsIgnoreCase(role)) {
            return "redirect:/teisyutu";
        }

        model.addAttribute("errormessage", "このアカウントの遷移先を判定できません。");
        return "/index";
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
