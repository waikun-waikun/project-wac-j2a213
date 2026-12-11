package com.study.j2a213.webportal.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.study.j2a213.webportal.service.PasswordResetService;

@Controller
public class PassController {

    @Autowired
    private PasswordResetService passwordResetService;

    @GetMapping("/pass")
    public String getPass() {
        return "resetpass";
    }

    /**
     * ユーザーIDを入力してパスワードリセットのリクエストを行う。
     */
    @PostMapping("/pass")
    public String requestReset(@RequestParam("user_id") String userId, Model model) {
        passwordResetService.requestPasswordResetByUserId(userId);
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
            Model model) {
        boolean valid = passwordResetService.isTokenValid(token);
        model.addAttribute("token", token);
        model.addAttribute("tokenValid", valid);
        if (!valid) {
            model.addAttribute("errormessage", "再設定用URLが無効か、有効期限が切れています。");
        }
        return "newpass";
    }

    // パスワード再設定のフォームから送信された新しいパスワードを受け取り、トークンが有効であればパスワードを更新する。
    @PostMapping("/reset")
    public String changePassword(
            @RequestParam(name = "token", required = false) String token,
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "new") String newPassword,
            @RequestParam(name = "check") String confirmPassword,
            Model model) {
        model.addAttribute("token", token);
        model.addAttribute("from", from);

        if (!passwordResetService.isTokenValid(token)) {
            model.addAttribute("tokenValid", false);
            model.addAttribute("errormessage", "再設定用URLが無効か、有効期限が切れています。");
            return "newpass";
        }

        model.addAttribute("tokenValid", true);

        if (newPassword == null || newPassword.length() < 4) {
            model.addAttribute("errormessage", "新しいパスワードは4文字以上で入力してください。");
            return "newpass";
        }

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("errormessage", "確認用パスワードが一致しません。");
            return "newpass";
        }

        if (!passwordResetService.resetPassword(token, newPassword)) {
            model.addAttribute("tokenValid", false);
            model.addAttribute("errormessage", "パスワードの更新に失敗しました。最初からやり直してください。");
            return "newpass";
        }

        model.addAttribute("completed", true);
        return "newpass";
    }
}