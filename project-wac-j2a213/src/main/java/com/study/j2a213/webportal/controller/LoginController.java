package com.study.j2a213.webportal.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.study.j2a213.webportal.service.LoginService;

import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class LoginController {

  @Autowired
  private LoginService loginService;

  @GetMapping("/login")
  public String getLogin() {
    return "redirect:/index";
  }

  /**
   * ログイン処理を行う
   *
   * @param user_id  ユーザーID
   * @param password パスワード
   * @param model    モデルオブジェクト
   * @return ログイン成功時はトップページ、失敗時はログイン画面
   */

  @PostMapping("/login")
  public String login(
      @RequestParam(name = "user_id") String user_id,
      @RequestParam(name = "password") String password,
      Model model) {
    // ログイン処理
    if (!loginService.login(user_id, password)) {
      model.addAttribute("errormessage", "ユーザー名またはパスワードが違います。");
      return "/index";
    }

    if (user_id.substring(0, 1).equals("t")) {
      return "redirect:/submission";
    }
    return "redirect:/teisyutu";
  }

  /**
   * ログアウト処理を行う
   *
   * @return ログイン画面
   */

  @GetMapping("/logout")
  public String logout() {
    // ログアウト処理
    loginService.logout();

    return "redirect:/index";
  }

}
