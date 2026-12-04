package com.study.j2a213.webportal.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.bean.WebPortal_UserData;
import com.study.j2a213.webportal.repository.UserRepository;

import jakarta.servlet.http.HttpSession;

@Transactional
@Service
public class LoginService {

  private final String SESSION_USER_DATA_KEY = "userData";

  /** セッションオブジェクト */
  @Autowired
  private HttpSession session;

  /** ユーザーリポジトリ */
  @Autowired
  private UserRepository userRepository;

  /**
   * ログイン処理を行います。
   *
   * @param user_id   ユーザーID
   * @param password パスワード
   * @return ログイン成功時はtrue、失敗時はfalse
   */
  public boolean login(String user_id, String password) {

    WebPortal_UserData userData = userRepository.login(user_id, password);

    if (userData == null) {
      return false;
    }

    // セッションにユーザー情報を保存
    session.setAttribute(SESSION_USER_DATA_KEY, userData);
    ;

    return true;
  }

  /**
   * ログアウト処理を行います
   */
  public void logout() {
    // ログイン情報を破棄
    session.invalidate();
  }

  /**
   * ログイン中のユーザーのユーザーIDを取得します。
   *
   * @return ログイン中のユーザーのユーザーID
   */
  public String getLoginUserId() {
    WebPortal_UserData userData = (WebPortal_UserData) session.getAttribute(SESSION_USER_DATA_KEY);

    if (userData == null) {
      return "Unknown User";
    }
    return userData.user_id();
  }

  /**
   * ログイン中かどうかを確認します。
   *
   * @return ログイン中の場合true
   */
  public boolean isLogin() {
    WebPortal_UserData userData = (WebPortal_UserData) session.getAttribute(SESSION_USER_DATA_KEY);
    return userData != null;
  }
}
