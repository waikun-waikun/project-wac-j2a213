package com.study.j2a213.webportal.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.study.j2a213.webportal.service.LoginService;

@Controller
public class LoginController {

    private final LoginService loginService;

    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

    @GetMapping("/login")
    public String getLogin() {
        // すでに有効なアカウントでログイン済みの場合は各ホーム画面へ飛ばすことも可能
        if (loginService.isLogin()) {
            String role = loginService.getLoginUserRole();
            if ("ADMIN".equalsIgnoreCase(role)) return "redirect:/settings";
            if ("TEACHER".equalsIgnoreCase(role)) return "redirect:/submission_teacher";
            if ("STUDENT".equalsIgnoreCase(role)) return "redirect:/teisyutu";
        }
        return "/index";
    }

    /**
     * ログイン処理を行う
     */
    @PostMapping("/login")
    public String login(
            @RequestParam(name = "user_id") String user_id,
            @RequestParam(name = "password") String password,
            Model model) {

        // 認証・セッション保存（userId基準）はすべて LoginService に任せる
        if (!loginService.login(user_id, password)) {
            model.addAttribute(
                    "errormessage",
                    "ユーザー名またはパスワードが違います。");
            return "/index";
        }

        // DBの最新状態から有効なロールを取得して振り分け
        String role = loginService.getLoginUserRole();
        if ("ADMIN".equalsIgnoreCase(role)) {
            return "redirect:/settings";
        }
        if ("TEACHER".equalsIgnoreCase(role)) {
            return "redirect:/submission_teacher";
        }
        if ("STUDENT".equalsIgnoreCase(role)) {
            return "redirect:/teisyutu";
        }

        // 想定外の権限だった場合はセッションを破棄してログインさせない
        loginService.logout();
        model.addAttribute("errormessage", "このアカウントの遷移先を判定できません。");
        return "/index";
    }

    /**
     * ログアウト処理
     */
    @GetMapping("/logout")
    public String logout() {
        // セッションを無効化してログアウト
        loginService.logout();
        return "redirect:/login";
    }
}
