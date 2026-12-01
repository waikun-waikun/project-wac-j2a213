package com.study.j2a213.webportal.user;

import com.study.j2a213.webportal.bmi.BmiController;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.study.j2a213.webportal.user.LoginService;

@Controller
public class LoginController {

  @Autowired
  private LoginService loginService;

  @GetMapping("/login")
  public String getLogin() {
    return "login";
  }

  /**
   * ログイン処理を行う
   *
   * @param userId   ユーザーID
   * @param password パスワード
   * @param model    モデルオブジェクト
   * @return ログイン成功時はトップページ、失敗時はログイン画面
   */

  @PostMapping("/login")
  public String login(
      @RequestParam(name = "user_id") String userId,
      @RequestParam(name = "password") String password,
      Model model) {
    // ログイン処理
    if (!loginService.login(userId, password)) {
      model.addAttribute("errorMessage", "ユーザー名またはパスワードが違います。");
      return "login";
    }
    return "redirect:/";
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

    return "login";
  }

}
