package com.study.j2a213.webportal.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PassController {
    // @Autowired
    // private PassService passService;

    @GetMapping("/pass")
    public String getPass() {
        return "resetpass";
    }

    /**
     * パスワード変更処理を行う
     *
     * @param user_id      ユーザーID
     * @param old_password 現在のパスワード
     * @param new_password 新しいパスワード
     * @param model        モデルオブジェクト
     * @return パスワード変更成功時はトップページ、失敗時はパスワード変更画面
     */
    // @PostMapping("/pass")
    // public String changePassword(
    // @RequestParam(name = "user_id") String user_id,
    // @RequestParam(name = "old_password") String old_password,
    // @RequestParam(name = "new_password") String new_password,
    // Model model) {
    // // パスワード変更処理
    // if (!passService.changePassword(user_id, old_password, new_password)) {
    // model.addAttribute("errormessage", "ユーザー名またはパスワードが違います。");
    // return "pass";
    // }
    // return "redirect:/";
    // }
}