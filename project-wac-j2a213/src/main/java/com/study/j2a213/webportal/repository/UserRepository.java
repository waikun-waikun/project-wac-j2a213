package com.study.j2a213.webportal.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.study.j2a213.webportal.bean.WebPortal_UserData;

@Repository
public class UserRepository {
  @Autowired
  private NamedParameterJdbcTemplate jdbc;
  @Autowired
  private PasswordEncoder passwordEncoder;

  /**
   * 入力されたユーザーIDとパスワードにマッチするユーザーデータを取得します。
   *
   * @param user_id  取得するユーザーデータのユーザーID
   * @param password 取得するユーザーデータのパスワード
   * @return 入力されたユーザーIDのユーザーデータ（存在しない場合はnull）
   */
  public WebPortal_UserData login(String user_id, String password) {
    // ログインチェック
    final String SQL_LOGIN = "SELECT user_name, email, role, enabled " +
        "FROM user_m " +
        "WHERE user_id = :user_id " +
        "AND password = :password " +
        "AND enabled = true";

    password = passwordEncoder.encode(password);

    // パラメーターを格納するためのマップを作製
    Map<String, Object> params = new HashMap<>();
    params.put("user_id", user_id);
    params.put("password", password);

    // データベースのクエリを実行し、結果を取得
    List<Map<String, Object>> resultList = jdbc.queryForList(SQL_LOGIN, params);

    WebPortal_UserData userData = null;
    if (resultList.size() == 1) {
      Map<String, Object> item = resultList.get(0);
      String userName = (String) item.get("user_name");
      String email = (String) item.get("email");
      String role = (String) item.get("role");
      boolean enabled = (boolean) item.get("enabled");
      userData = new WebPortal_UserData(user_id, "****", userName, role, enabled);
    }
    return userData;
  }
}
