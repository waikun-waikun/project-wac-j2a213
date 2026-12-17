package com.study.j2a213.webportal.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.bean.UserData;
import com.study.j2a213.webportal.bean.TokenGenerator;
import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.bean.Ddata;

import jakarta.servlet.http.HttpSession;

@Transactional
@Service
public class LoginService {

  private final String SESSION_USER_DATA_KEY = "userData";
  private static final String PENDING_ANSWER_FILE_IDS_KEY = "pendingAnswerFileIds";
  private static final String PENDING_UPLOAD_TEMP_ID_KEY = "pendingUploadTempId";
  private static final String PENDING_TASK_REGISTRATION_KEY =
      "pendingTaskRegistration";

  /** セッションオブジェクト */
  @Autowired
  private HttpSession session;

  /** ユーザーリポジトリ */
  @Autowired
  private UserRepository userRepository;

  /** トークン生成器 */
  @Autowired
  private TokenGenerator tokenGenerator;

  /**
   * ログイン処理を行います。
   *
   * @param user_id  ユーザーID
   * @param password パスワード
   * @return ログイン成功時はtrue、失敗時はfalse
   */
  public boolean login(String user_id, String password) {

    UserData userData = userRepository.login(user_id, password);

    if (userData == null) {
      return false;
    }

    // セッションにユーザー情報を保存
    session.setAttribute(SESSION_USER_DATA_KEY, userData);

    return true;
  }

  /**
   * ログアウト処理を行います
   */
  public void logout() {
    // ログイン情報を破棄
    if (session != null) {
      session.invalidate();
    }
  }

  /**
   * ログイン中のユーザーのユーザーIDを取得します。
   *
   * @return ログイン中のユーザーのユーザーID
   */
  public String getLoginUserId() {
    UserData userData = (UserData) session.getAttribute(SESSION_USER_DATA_KEY);

    if (userData == null) {
      return "Unknown User";
    }
    return userData.user_id();
  }

  /**
   * ログイン中のユーザーの権限を取得します。
   *
   * @return ログイン中のユーザーの権限。未ログインの場合はnull
   */
  public String getLoginUserRole() {
    UserData userData = (UserData) session.getAttribute(SESSION_USER_DATA_KEY);
    return userData == null ? null : userData.role();
  }

  public void setPendingAnswerFileIds(List<Integer> answerFileIds) {
    session.setAttribute(
        PENDING_ANSWER_FILE_IDS_KEY,
        List.copyOf(answerFileIds));
  }

  public List<Integer> getPendingAnswerFileIds() {
    Object answerFileIds = session.getAttribute(PENDING_ANSWER_FILE_IDS_KEY);
    if (answerFileIds == null) {
      return List.of();
    }
    if (!(answerFileIds instanceof List<?> values)
        || values.stream().anyMatch(value -> !(value instanceof Integer))) {
      throw new IllegalStateException("保留中の課題登録情報が正しくありません。");
    }
    return values.stream().map(Integer.class::cast).toList();
  }

  public void clearPendingAnswerFileIds() {
    session.removeAttribute(PENDING_ANSWER_FILE_IDS_KEY);
  }

  public void setPendingUploadTempId(String tempId) {
    session.setAttribute(PENDING_UPLOAD_TEMP_ID_KEY, tempId);
  }

  public boolean isPendingUploadTempId(String tempId) {
    return tempId != null && tempId.equals(
        session.getAttribute(PENDING_UPLOAD_TEMP_ID_KEY));
  }

  public void clearPendingUploadTempId() {
    session.removeAttribute(PENDING_UPLOAD_TEMP_ID_KEY);
  }

  public void setPendingTaskRegistration(
      String tempId,
      List<PendingTaskClass> classes,
      Map<String, String> fileSubjects) {
    session.setAttribute(
        PENDING_TASK_REGISTRATION_KEY,
        new PendingTaskRegistration(
            tempId,
            List.copyOf(classes),
            Map.copyOf(fileSubjects)));
  }

  public PendingTaskRegistration getPendingTaskRegistration() {
    Object value = session.getAttribute(PENDING_TASK_REGISTRATION_KEY);
    return value instanceof PendingTaskRegistration registration
        ? registration
        : null;
  }

  public void clearPendingTaskRegistration() {
    session.removeAttribute(PENDING_TASK_REGISTRATION_KEY);
  }

  /**
   * ログイン中かどうかを確認します。
   *
   * @return ログイン中の場合true
   */
  public boolean isLogin() {
    UserData userData = (UserData) session.getAttribute(SESSION_USER_DATA_KEY);
    return userData != null;
  }

  /**
   * トークンを生成してDBに保存します。
   *
   * @return トークンの生成に成功した場合はtrue、失敗した場合はfalse
   */
  public boolean addToken() {
    String rawToken = tokenGenerator.generateRawToken();
    // メールでトークンをURLに埋め込んで送信する
    return userRepository.setToken(getLoginUserId(), rawToken);
  }

  public boolean user_add(UserData userData, Ddata ddata) {
    boolean result = userRepository.user_mAdd(userData);

    if (result) {
      result = userRepository.user_dAdd(ddata);
    }

    return result;
  }

  public record PendingTaskClass(int nendo, String classId) {
  }

  public record PendingTaskRegistration(
      String tempId,
      List<PendingTaskClass> classes,
      Map<String, String> fileSubjects) {
  }

}
