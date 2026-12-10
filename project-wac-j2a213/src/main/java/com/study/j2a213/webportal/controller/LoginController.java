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
      HttpSession session,
      Model model) {
    // ログイン処理
    if (!loginService.login(user_id, password)) {
      model.addAttribute("errormessage", "ユーザー名またはパスワードが違います。");
      return "/index";
    }

    session.setAttribute("userId",user_id);

    if (user_id.substring(0, 1).equals("t")) {
      return "submission";
    }
    return "teisyutu";
  }

  /**
   * ログアウト処理を行う
   *
   * @return ログイン画面
   */

  @GetMapping("/logout")
  public String logout(HttpSession session) {
    // ログアウト処理
    session.invalidate();
    loginService.logout();

    return "/index";
  }

}
