package com.study.j2a213.webportal.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Repository;

import com.study.j2a213.webportal.bean.TokenGenerator;
import com.study.j2a213.webportal.bean.UserData;

@Repository
public class UserRepository {
  @Autowired
  private NamedParameterJdbcTemplate jdbc;
  @Autowired
  private BCryptPasswordEncoder passwordEncoder;
  @Autowired
  private TokenGenerator tokenGenerator;

  /**
   * 入力されたユーザーIDとパスワードにマッチするユーザーデータを取得します。
   *
   * @param user_id  取得するユーザーデータのユーザーID
   * @param password 取得するユーザーデータのパスワード
   * @return 入力されたユーザーIDのユーザーデータ（存在しない場合はnull）
   */
  public UserData login(String user_id, String password) {
    // ログインチェック
    final String SQL_LOGIN = "SELECT user_name, password, email, role, enabled " +
        "FROM user_m " +
        "WHERE user_id = :user_id " +
        "AND enabled = true;";

    // パラメーターを格納するためのマップを作製
    Map<String, Object> params = new HashMap<>();
    params.put("user_id", user_id);

    // データベースのクエリを実行し、結果を取得
    List<Map<String, Object>> resultList = jdbc.queryForList(SQL_LOGIN, params);

    if (resultList.size() != 1) {
      return null;
    }

    Map<String, Object> item = resultList.get(0);
    String PasswordHash = (String) item.get("password");

    // 入力された生パスワードと、DBに保存されているBCryptハッシュを照合
    if (PasswordHash == null || !passwordEncoder.matches(password, PasswordHash)) {
      return null;
    }
    String userName = (String) item.get("user_name");
    String email = (String) item.get("email");
    String role = (String) item.get("role");
    boolean enabled = (boolean) item.get("enabled");
    UserData userData = new UserData(user_id, "****", userName, email, role, enabled);

    return userData;
  }

  public boolean setToken(String user_id, String rawToken) {
    final String SQL_SET_LOGIN_NOW = "insert into token (user_id, login_at, token) values (:user_id, NOW(),:token)"
        +
        " ON CONFLICT (user_id) DO UPDATE SET login_at = EXCLUDED.login_at, token = EXCLUDED.token;";

    String tokenHash = tokenGenerator.sha256Hex(rawToken);

    // パラメーターを格納するためのマップを作製
    Map<String, Object> params = new HashMap<>();
    params.put("user_id", user_id);
    params.put("token", tokenHash);
    int updatedRows = jdbc.update(SQL_SET_LOGIN_NOW, params);
    return updatedRows == 1;
  }

  public record PasswordResetTokenRecord(
      String userId,
      String tokenHash,
      LocalDateTime expiresAt,
      boolean used) {
  }

  public Optional<UserData> findEnabledUserByEmail(String email) {
    final String SQL = """
        SELECT user_id, password, user_name, email, role, enabled
        FROM user_m
        WHERE email = :email
          AND enabled = true
        """;

    Map<String, Object> params = new HashMap<>();
    params.put("email", email);

    List<Map<String, Object>> rows = jdbc.queryForList(SQL, params);
    if (rows.size() != 1) {
      return Optional.empty();
    }

    Map<String, Object> row = rows.get(0);
    return Optional.of(new UserData(
        (String) row.get("user_id"),
        "****",
        (String) row.get("user_name"),
        (String) row.get("email"),
        (String) row.get("role"),
        (boolean) row.get("enabled")));
  }

  /**
   * パスワードリセット用のトークンを保存する。
   * 既にトークンが存在する場合は上書きする。
   */
  public boolean savePasswordResetToken(String userId, String rawToken, LocalDateTime expiresAt) {
    final String SQL = """
        INSERT INTO password_reset_token (user_id, token_hash, expires_at, used, created_at)
        VALUES (:user_id, :token_hash, :expires_at, false, NOW())
        ON CONFLICT (user_id) DO UPDATE
        SET token_hash = EXCLUDED.token_hash,
            expires_at = EXCLUDED.expires_at,
            used = false,
            created_at = NOW()
        """;

    Map<String, Object> params = new HashMap<>();
    params.put("user_id", userId);
    params.put("token_hash", tokenGenerator.sha256Hex(rawToken));
    params.put("expires_at", Timestamp.valueOf(expiresAt));

    return jdbc.update(SQL, params) == 1;
  }

  /*
   * password_reset_tokenからSELECTしトークンが有効かを確認する
   */
  public Optional<PasswordResetTokenRecord> findValidTokenByRawToken(String rawToken) {
    if (rawToken == null || rawToken.isBlank()) {
      return Optional.empty();
    }

    String tokenHash = tokenGenerator.sha256Hex(rawToken);
    final String SQL = """
        SELECT user_id, token_hash, expires_at, used
        FROM password_reset_token
        WHERE token_hash = :token_hash
          AND used = false
          AND expires_at > NOW()
        """;

    Map<String, Object> params = new HashMap<>();
    params.put("token_hash", tokenHash);

    List<Map<String, Object>> rows = jdbc.queryForList(SQL, params);
    if (rows.size() != 1) {
      return Optional.empty();
    }

    Map<String, Object> row = rows.get(0);
    Timestamp expiresAtTs = (Timestamp) row.get("expires_at");
    return Optional.of(new PasswordResetTokenRecord(
        (String) row.get("user_id"),
        (String) row.get("token_hash"),
        expiresAtTs.toLocalDateTime(),
        (boolean) row.get("used")));
  }

  /**
   * トークンを検証したうえでパスワードを更新し、トークンを使用済みにする。
   */
  public boolean updatePasswordAndConsumeToken(String userId, String rawToken, String newRawPassword) {
    String tokenHash = tokenGenerator.sha256Hex(rawToken);
    String bcryptHash = passwordEncoder.encode(newRawPassword);

    // トークンを検証したうえでパスワードを更新
    final String SQL_UPDATE_USER = """
        UPDATE user_m
        SET password = :password
        WHERE user_id = :user_id
          AND enabled = true
          AND EXISTS (
              SELECT 1
              FROM password_reset_token
              WHERE user_id = :user_id
                AND token_hash = :token_hash
                AND used = false
                AND expires_at > NOW()
          )
        """;

    Map<String, Object> userParams = new HashMap<>();
    userParams.put("user_id", userId);
    userParams.put("password", bcryptHash);
    userParams.put("token_hash", tokenHash);

    int updatedUsers = jdbc.update(SQL_UPDATE_USER, userParams);
    if (updatedUsers != 1) {
      return false;
    }

    // トークンを使用済みにする
    final String SQL_CONSUME_TOKEN = """
        UPDATE password_reset_token
        SET used = true
        WHERE user_id = :user_id
          AND token_hash = :token_hash
        """;

    Map<String, Object> tokenParams = new HashMap<>();
    tokenParams.put("user_id", userId);
    tokenParams.put("token_hash", tokenHash);

    return jdbc.update(SQL_CONSUME_TOKEN, tokenParams) == 1;
  }

  /*
   * ユーザーIDから有効ユーザーを検索する。
   */
  public Optional<UserData> findEnabledUserByUserId(String userId) {
    if (userId == null || userId.isBlank()) {
      return Optional.empty();
    }

    final String SQL = """
        SELECT user_id, password, user_name, email, role, enabled
        FROM user_m
        WHERE user_id = :user_id
          AND enabled = true
        """;

    Map<String, Object> params = new HashMap<>();
    params.put("user_id", userId.trim());

    List<Map<String, Object>> rows = jdbc.queryForList(SQL, params);
    if (rows.size() != 1) {
      return Optional.empty();
    }

    Map<String, Object> row = rows.get(0);
    return Optional.of(new UserData(
        (String) row.get("user_id"),
        "****",
        (String) row.get("user_name"),
        (String) row.get("email"),
        (String) row.get("role"),
        (boolean) row.get("enabled")));
  }
}